package org.example.travelpersonalization

import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import org.springframework.http.MediaType
import java.time.LocalDate

@RestController
class PersonalizationResource(val personalizationProvider: PersonalizationProvider) {

    @PostMapping("/travel-personalization", produces = [MediaType.TEXT_HTML_VALUE])
    fun getPersonalization(
        @RequestBody request: PersonalizationRequest
    ): String { // changed return type
        val proposal = personalizationProvider.provide(request)
        return proposal
    }

    private fun buildHtml(proposal: String): String = """
        <!DOCTYPE html>
        <html lang=\"en\">
          <head>
            <meta charset=\"UTF-8\" />
            <title>Travel Personalization</title>
            <style>
              body { font-family: Arial, sans-serif; margin: 2rem; line-height:1.4; }
              .proposal { background:#f7f9fc; padding:1rem 1.25rem; border-radius:8px; border:1px solid #d5dde5; }
              .empty { color:#777; font-style:italic; }
            </style>
          </head>
          <body>
            <h1>Your Personalized Trip Idea</h1>
            <div class=\"proposal\">${
        if (proposal.isBlank()) "<p class='empty'>No personalized proposal available.</p>" else "<p>${
            proposal.replace(
                "&",
                "&amp;"
            ).replace("<", "&lt;").replace(">", "&gt;")
        }</p>"
    }</div>
          </body>
        </html>
    """.trimIndent()

    data class PersonalizationRequest(
        val businessProfileId: String? = null,
        val departure: Departure,
        val destination: Destination,
        val interval: Intervals,
        val travellerGroups: List<TravellerGroup>,
        val currency: String? = null,
    )

    data class Departure(
        val airports: List<String> = emptyList()
    )

    data class Destination(
        val cities: List<Int> = emptyList()
    )

    data class Intervals(
        val end: Interval,
        val start: Interval,
    )

    data class Interval(
        val date: LocalDate,
    )

    data class TravellerGroup(
        val adults: Int,
        val childrenAges: List<Int>,
    )

}