package com.bahoz.voyager

import com.bahoz.voyager.data.remote.RegioJetApiService
import com.bahoz.voyager.data.repository.RegioJetLocationRepository
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class RegioJetLocationTest {

    private lateinit var repository: RegioJetLocationRepository

    @Before
    fun setUp() {
        val okHttpClient = OkHttpClient.Builder().build()
        val retrofit = Retrofit.Builder()
            .baseUrl(RegioJetApiService.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        val api = retrofit.create(RegioJetApiService::class.java)
        repository = RegioJetLocationRepository(api)
    }

    @Test
    fun testRegioJetLocationMatching_resolvesValidCities() = runBlocking {
        val amsterdamId = repository.searchCityIdLocally("Amsterdam")
        assertNotNull("Amsterdam must be resolved in RegioJet", amsterdamId)
        assertEquals(10202030L, amsterdamId)

        val amsterdamCentraal = repository.searchCityIdLocally("Amsterdam Centraal")
        assertEquals(10202030L, amsterdamCentraal)

        val pragueId = repository.searchCityIdLocally("Prague")
        assertNotNull("Prague must be resolved in RegioJet", pragueId)
        assertEquals(10202003L, pragueId)

        val prahaHln = repository.searchCityIdLocally("Praha hl.n.")
        assertEquals(10202003L, prahaHln)

        val berlinId = repository.searchCityIdLocally("Berlin Hbf")
        assertEquals(10202072L, berlinId)
    }

    @Test
    fun testRegioJetLocationMatching_doesNotMatchUnrelatedCitiesToKromerizOrCheb() = runBlocking {
        // Cities containing "an" must NEVER match station "AN" in Kroměříž, Cheb, etc.
        assertNull("Istanbul must not match any RegioJet city", repository.searchCityIdLocally("Istanbul"))
        assertNull("İstanbul must not match any RegioJet city", repository.searchCityIdLocally("İstanbul"))
        assertNull("Istanbul (Halkali) must not match any RegioJet city", repository.searchCityIdLocally("Istanbul (Halkali)"))
        assertNull("İSTANBUL(HALKALI) must not match any RegioJet city", repository.searchCityIdLocally("İSTANBUL(HALKALI)"))

        assertNull("Alicante must not match any RegioJet city", repository.searchCityIdLocally("Alicante"))
        assertNull("Alicante-termino must not match any RegioJet city", repository.searchCityIdLocally("Alicante-termino"))

        assertNull("Madrid must not match any RegioJet city", repository.searchCityIdLocally("Madrid"))
        assertNull("Athens must not match any RegioJet city", repository.searchCityIdLocally("Athens"))
    }
}
