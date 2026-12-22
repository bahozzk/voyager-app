package com.bahoz.voyager.data.repository

import com.bahoz.voyager.domain.repository.BusPricingRepository
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

@Singleton
class DummyBusPricingRepository @Inject constructor() : BusPricingRepository {
    override suspend fun getBusPrice(
        fromCity: String,
        toCity: String,
        date: LocalDate
    ): Result<Double> {
        val hash = abs(fromCity.hashCode() xor toCity.hashCode() xor date.hashCode())
        val basePrice = 14.99 + (hash % 2500) / 100.0
        val roundedPrice = Math.round(basePrice * 100.0) / 100.0
        return Result.success(roundedPrice)
    }
}
