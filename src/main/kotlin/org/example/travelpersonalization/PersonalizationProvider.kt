package org.example.travelpersonalization

import org.example.travelpersonalization.PersonalizationResource.PersonalizationRequest
import org.springframework.stereotype.Component
import java.time.DayOfWeek
import java.time.temporal.ChronoUnit

@Component
class PersonalizationProvider(private val perplexityClient: PerplexityClient) { // inject client
    fun provide(personalizationRequest: PersonalizationRequest): String {
        if (personalizationRequest.destination.cities.contains(139497)) {
            val isFamily = personalizationRequest.travellerGroups.any { it.childrenAges.isNotEmpty() }
            val isShortStay = ChronoUnit.DAYS.between(
                personalizationRequest.interval.start.date,
                personalizationRequest.interval.end.date
            ) <= 3
            val allWeekdays = generateSequence(personalizationRequest.interval.start.date) { current ->
                val next = current.plusDays(1)
                if (next.isBefore(personalizationRequest.interval.end.date)) next else null
            }.all { it.dayOfWeek != DayOfWeek.SATURDAY && it.dayOfWeek != DayOfWeek.SUNDAY }
            val isBusiness = isShortStay && allWeekdays && !isFamily
            val isACouple = personalizationRequest.travellerGroups.size == 1 &&
                personalizationRequest.travellerGroups[0].adults == 2 &&
                personalizationRequest.travellerGroups[0].childrenAges.isEmpty() && !isShortStay
            val isGroupTrip = personalizationRequest.travellerGroups.sumOf { it.adults } > 4 && !isFamily

            val ancillaries = listOfNotNull(
                if (isFamily) Ancillary("DISNEY", "FAMILY_TICKET", "Disney World Park") else null,
                if (isBusiness) Ancillary("RENTAL_CAR", "CAR_RENTAL", "Rent a car") else null,
                if (isACouple) Ancillary("EIFEL_TOWER", "TICKET", "Eifel tower") else null,
                if (isACouple) Ancillary("HOTEL", "LUXURY", "Luxury Hotel") else null,
                if (isGroupTrip) Ancillary("CITY_TOUR", "GROUP_TOUR", "City Tour") else null,
                if (isBusiness) Ancillary("HOTEL", "NEAR_AIRPORT", "Hotel near airport") else null,
            )

            val lengthDays = ChronoUnit.DAYS.between(
                personalizationRequest.interval.start.date,
                personalizationRequest.interval.end.date
            )

            val prompt = buildString {
                appendLine("Create a short enticing travel proposal for destination cityId=139497 (treat as Paris). The output should be a small html banner")
                appendLine("Trip length: $lengthDays days. Weekdays only: $allWeekdays. Short stay: $isShortStay. Family: $isFamily. Business: $isBusiness. Couple: $isACouple. GroupTrip: $isGroupTrip.")
                if (ancillaries.isNotEmpty()) {
                    appendLine("Relevant optional ancillaries (do not list more than 2 inline naturally): ${ancillaries.take(3).joinToString { it.description }}")
                }
                append("""Tone: inspiring, concise, specific activities, include a subtle call to action.""")
            }

            val generated = perplexityClient.generateProposal(prompt)
            return generated ?: "Enjoy a tropical getaway in Hawaii with our exclusive travel package! Relax on pristine beaches, explore vibrant coral reefs, and immerse yourself in the rich local culture. Book now for an unforgettable experience!"
        }
        return ""

    }

    data class Ancillary(
        val code: String,
        val type: String,
        val description: String
    )
}