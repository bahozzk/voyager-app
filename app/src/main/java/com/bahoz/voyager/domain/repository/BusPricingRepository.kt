package com.bahoz.voyager.domain.repository

import java.time.LocalDate

interface BusPricingRepository {
    suspend fun getBusPrice(fromCity: String, toCity: String, date: LocalDate): Result<Double>
}
