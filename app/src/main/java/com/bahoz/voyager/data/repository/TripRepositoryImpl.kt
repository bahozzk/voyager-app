package com.bahoz.voyager.data.repository

import android.util.Log
import com.bahoz.voyager.data.local.converters.LegJsonMapper
import com.bahoz.voyager.data.local.dao.SavedJourneyDao
import com.bahoz.voyager.data.local.dao.TripDao
import com.bahoz.voyager.data.local.entity.SavedJourneyEntity
import com.bahoz.voyager.data.local.entity.TripEntity
import com.bahoz.voyager.data.remote.firestore.FirestoreJourneyDto
import com.bahoz.voyager.data.remote.firestore.FirestoreTripDto
import com.bahoz.voyager.domain.models.Journey
import com.bahoz.voyager.domain.models.TransportType
import com.bahoz.voyager.domain.models.Trip
import com.bahoz.voyager.domain.repository.TripRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "TripRepositoryImpl"

@Singleton
class TripRepositoryImpl @Inject constructor(
    private val tripDao: TripDao,
    private val savedJourneyDao: SavedJourneyDao,
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : TripRepository {

    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var lastSyncedUid: String? = null

    private val activeUid: String?
        get() = firebaseAuth.currentUser?.takeIf { !it.isAnonymous }?.uid

    init {
        // Observe Firebase Auth state changes for real-time sync & privacy cleanup
        firebaseAuth.addAuthStateListener { auth ->
            val user = auth.currentUser
            val currentUid = if (user != null && !user.isAnonymous) user.uid else null

            repositoryScope.launch {
                handleAuthStateTransition(previousUid = lastSyncedUid, newUid = currentUid)
                lastSyncedUid = currentUid
            }
        }
    }

    private suspend fun handleAuthStateTransition(previousUid: String?, newUid: String?) {
        try {
            if (previousUid != null && newUid == null) {
                // User logged out: delete previous user's trips from Room for privacy, keep guest trips
                Log.d(TAG, "User logged out. Cleaning up local trips for userId: $previousUid")
                tripDao.deleteTripsByUserId(previousUid)
            } else if (newUid != null && newUid != previousUid) {
                // User logged in: claim unassigned/guest trips and perform two-way sync with Firestore
                Log.d(TAG, "User logged in with UID: $newUid. Initiating cloud sync & migration.")
                performCloudSync(newUid)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error handling auth state transition in TripRepository", e)
        }
    }

    override fun getTrips(): Flow<List<Trip>> {
        return tripDao.getTripsWithJourneys().map { list ->
            list.map { tripWithJourneys ->
                Trip(
                    id = tripWithJourneys.trip.id,
                    name = tripWithJourneys.trip.name,
                    emoji = tripWithJourneys.trip.emoji,
                    createdAt = tripWithJourneys.trip.createdAt,
                    journeys = tripWithJourneys.journeys
                        .sortedWith(compareBy({ it.savedAt }, { it.id }))
                        .mapIndexed { idx, entity ->
                            Journey(
                                id = entity.id,
                                departureCity = entity.departureCity,
                                arrivalCity = entity.arrivalCity,
                                departureTime = runCatching { LocalTime.parse(entity.departureTime) }.getOrDefault(LocalTime.MIN),
                                arrivalTime = runCatching { LocalTime.parse(entity.arrivalTime) }.getOrDefault(LocalTime.MIN),
                                duration = entity.duration,
                                transportType = runCatching { TransportType.valueOf(entity.transportType) }.getOrDefault(TransportType.TRAIN),
                                date = runCatching { LocalDate.parse(entity.date) }.getOrDefault(LocalDate.now()),
                                emoji = entity.emoji,
                                legs = LegJsonMapper.fromJson(entity.legsJson),
                                transfers = entity.transfers,
                                savedAt = if (entity.savedAt > 0L) entity.savedAt else (idx + 1) * 1000L
                            )
                        }
                )
            }
        }
    }

    override suspend fun createTrip(name: String, emoji: String): Long {
        val uid = activeUid
        val tripId = tripDao.insertTrip(
            TripEntity(
                userId = uid,
                name = name,
                emoji = emoji
            )
        )

        if (uid != null) {
            repositoryScope.launch {
                pushTripToFirestore(uid, tripId)
            }
        }

        return tripId
    }

    override suspend fun deleteTrip(tripId: Long) {
        val uid = activeUid
        tripDao.deleteTripById(tripId)

        if (uid != null) {
            repositoryScope.launch {
                deleteTripFromFirestore(uid, tripId)
            }
        }
    }

    override suspend fun saveJourneyToTrip(tripId: Long, journey: Journey) {
        val entity = SavedJourneyEntity(
            id = journey.id,
            tripId = tripId,
            departureCity = journey.departureCity,
            arrivalCity = journey.arrivalCity,
            departureTime = journey.departureTime.toString(),
            arrivalTime = journey.arrivalTime.toString(),
            duration = journey.duration,
            transportType = journey.transportType.name,
            date = journey.date.toString(),
            transfers = journey.transfers,
            emoji = journey.emoji,
            legsJson = LegJsonMapper.toJson(journey.legs),
            savedAt = if (journey.savedAt > 0L) journey.savedAt else System.currentTimeMillis()
        )
        savedJourneyDao.insertJourney(entity)

        val uid = activeUid
        if (uid != null) {
            repositoryScope.launch {
                pushTripToFirestore(uid, tripId)
            }
        }
    }

    override suspend fun removeJourneyFromTrip(journeyId: String) {
        val existing = savedJourneyDao.getJourneyById(journeyId)
        val tripId = existing?.tripId
        savedJourneyDao.deleteJourneyById(journeyId)

        val uid = activeUid
        if (uid != null && tripId != null) {
            repositoryScope.launch {
                pushTripToFirestore(uid, tripId)
            }
        }
    }

    override suspend fun reorderJourneys(tripId: Long, orderedJourneyIds: List<String>) {
        val byId = tripDao.getTripWithJourneysById(tripId)?.journeys.orEmpty().associateBy { it.id }
        val base = System.currentTimeMillis() - (orderedJourneyIds.size + 1) * 1000L
        val updated = orderedJourneyIds.mapIndexedNotNull { idx, id -> byId[id]?.copy(savedAt = base + idx * 1000L) }
        if (updated.isNotEmpty()) savedJourneyDao.insertJourneys(updated)
        activeUid?.let { uid -> repositoryScope.launch { pushTripToFirestore(uid, tripId) } }
    }

    override suspend fun sync() {
        val uid = activeUid ?: return
        performCloudSync(uid)
    }

    private suspend fun performCloudSync(uid: String) {
        try {
            // 1. Claim any local/guest trips (userId == null or 'guest') and assign them to the new uid
            tripDao.claimUnassignedTrips(uid)

            // 2. Push all local trips owned by this user to Firestore
            val localTrips = tripDao.getTripsWithJourneysByUserId(uid)
            val tripsCollection = firestore.collection("users").document(uid).collection("trips")

            for (item in localTrips) {
                val dto = FirestoreTripDto.fromTripWithJourneys(item, uid)
                tripsCollection.document(item.trip.id.toString()).set(dto, SetOptions.merge()).await()
            }

            // 3. Pull remote trips from Firestore and merge into Room
            val remoteDocs = tripsCollection.get().await()
            for (doc in remoteDocs.documents) {
                val remoteTrip = doc.toObject(FirestoreTripDto::class.java) ?: continue
                val tripEntity = remoteTrip.toTripEntity(uid)

                tripDao.insertTrip(tripEntity)
                if (remoteTrip.journeys.isNotEmpty()) {
                    val journeyEntities = remoteTrip.journeys.map { it.toEntity() }
                    savedJourneyDao.insertJourneys(journeyEntities)
                }
            }

            Log.d(TAG, "Cloud sync completed successfully for user $uid. Pulled ${remoteDocs.size()} remote trips.")
        } catch (e: Exception) {
            Log.e(TAG, "Error performing cloud sync with Firestore", e)
        }
    }

    private suspend fun pushTripToFirestore(uid: String, tripId: Long) {
        try {
            val tripWithJourneys = tripDao.getTripWithJourneysById(tripId)
            if (tripWithJourneys != null) {
                val dto = FirestoreTripDto.fromTripWithJourneys(tripWithJourneys, uid)
                firestore.collection("users")
                    .document(uid)
                    .collection("trips")
                    .document(tripId.toString())
                    .set(dto, SetOptions.merge())
                    .await()
                Log.d(TAG, "Successfully pushed trip $tripId to Firestore for user $uid")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to push trip $tripId to Firestore (offline fallback active)", e)
        }
    }

    private suspend fun deleteTripFromFirestore(uid: String, tripId: Long) {
        try {
            firestore.collection("users")
                .document(uid)
                .collection("trips")
                .document(tripId.toString())
                .delete()
                .await()
            Log.d(TAG, "Successfully deleted trip $tripId from Firestore for user $uid")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to delete trip $tripId from Firestore", e)
        }
    }
}
