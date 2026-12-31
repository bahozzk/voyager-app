package com.bahoz.voyager.core.alerts

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.routeAlertsDataStore: DataStore<Preferences> by preferencesDataStore(name = "voyager_route_alerts")

@Singleton
class RouteAlertRepository @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val keyAlerts = stringPreferencesKey("alerts_json")
    private val _pendingOpenAlert = MutableStateFlow<RouteAlert?>(null)
    val pendingOpenAlert: StateFlow<RouteAlert?> = _pendingOpenAlert.asStateFlow()

    val alerts: Flow<List<RouteAlert>> = context.routeAlertsDataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { prefs -> decode(prefs[keyAlerts].orEmpty()).filterNot { it.isExpired() } }

    suspend fun getAllAlerts(): List<RouteAlert> = alerts.first()

    suspend fun addAlert(alert: RouteAlert): List<RouteAlert> {
        var updated = emptyList<RouteAlert>()
        context.routeAlertsDataStore.edit { p ->
            val current = decode(p[keyAlerts].orEmpty()).filterNot { it.isExpired() || it.routeKey == alert.routeKey || it.id == alert.id }
            updated = current + alert
            p[keyAlerts] = encode(updated)
        }
        return updated
    }

    suspend fun removeAlert(alertId: String): List<RouteAlert> {
        var updated = emptyList<RouteAlert>()
        context.routeAlertsDataStore.edit { p ->
            updated = decode(p[keyAlerts].orEmpty()).filterNot { it.isExpired() || it.id == alertId || it.routeKey == alertId }
            p[keyAlerts] = encode(updated)
        }
        return updated
    }

    suspend fun replaceAll(items: List<RouteAlert>) {
        context.routeAlertsDataStore.edit { it[keyAlerts] = encode(items) }
    }

    fun emitOpenAlert(alert: RouteAlert) { _pendingOpenAlert.value = alert }
    fun consumePendingOpenAlert() { _pendingOpenAlert.value = null }

    private fun encode(list: List<RouteAlert>): String = JSONArray().apply {
        list.forEach { a ->
            put(JSONObject().apply {
                put("id", a.id)
                put("fromStationId", a.fromStationId); put("fromStationName", a.fromStationName)
                put("fromLat", a.fromLat); put("fromLon", a.fromLon)
                put("toStationId", a.toStationId); put("toStationName", a.toStationName)
                put("toLat", a.toLat); put("toLon", a.toLon)
                put("targetDateIso", a.targetDateIso); put("targetTimeIso", a.targetTimeIso)
                a.openTimeOverrideIso?.let { put("openTimeOverrideIso", it) }
                a.availableAtMillis?.let { put("availableAtMillis", it) }
                put("createdAtMillis", a.createdAtMillis)
            })
        }
    }.toString()

    private fun decode(raw: String): List<RouteAlert> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                RouteAlert(
                    id = o.getString("id"),
                    fromStationId = o.getString("fromStationId"), fromStationName = o.getString("fromStationName"),
                    fromLat = o.optDouble("fromLat", 0.0), fromLon = o.optDouble("fromLon", 0.0),
                    toStationId = o.getString("toStationId"), toStationName = o.getString("toStationName"),
                    toLat = o.optDouble("toLat", 0.0), toLon = o.optDouble("toLon", 0.0),
                    targetDateIso = o.getString("targetDateIso"), targetTimeIso = o.getString("targetTimeIso"),
                    openTimeOverrideIso = o.optString("openTimeOverrideIso", "").ifBlank { null },
                    availableAtMillis = o.optLong("availableAtMillis", 0L).takeIf { it > 0L },
                    createdAtMillis = o.optLong("createdAtMillis", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }
}
