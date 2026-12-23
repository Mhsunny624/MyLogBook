/*
 * Routes learned from the user's own logbook: typing a flight number fills in its airports.
 * No internet and no built-in schedule: a flight number is known once it has been logged.
 */
package com.example.mylogbook.domain.route

import com.example.mylogbook.data.FlightLog

/** One sector of a routing. */
data class RouteLeg(val departure: String, val arrival: String)

/**
 * Every routing logged under [flightNo], most recent first. A routing is the run of consecutive
 * sectors flown under that number on one logbook day, e.g. BG202 = LHR→ZYL, ZYL→DAC.
 * [departure], when given, keeps only routings that start there (for sector 2 onwards).
 */
fun routingsFor(logs: List<FlightLog>, flightNo: String, departure: String = ""): List<List<RouteLeg>> {
    val number = flightNo.trim().uppercase()
    if (number.isEmpty()) return emptyList()
    val seen = linkedMapOf<List<RouteLeg>, Int>()   // routing -> newest log id
    logs.filter { it.recordType == "Flight" && it.departure.isNotBlank() && it.arrival.isNotBlank() }
        .groupBy { it.flightDate }
        .values
        .forEach { day ->
            var run = mutableListOf<FlightLog>()
            fun close() {
                if (run.isNotEmpty()) {
                    val legs = run.map { RouteLeg(it.departure.uppercase(), it.arrival.uppercase()) }
                    val newest = run.maxOf { it.id }
                    if (newest > (seen[legs] ?: Int.MIN_VALUE)) seen[legs] = newest
                }
                run = mutableListOf()
            }
            day.sortedBy { it.id }.forEach { log ->
                if (log.flightNo.trim().uppercase() == number) run.add(log) else close()
            }
            close()
        }
    return seen.entries
        .filter { departure.isBlank() || it.key.first().departure == departure.trim().uppercase() }
        .sortedByDescending { it.value }
        .map { it.key }
}

/**
 * The usual return flight number: Biman pairs odd outbound with the next even number
 * (BG355 -> BG356, BG356 -> BG355). Null when the number has no digits.
 */
fun returnFlightNo(flightNo: String): String? {
    val match = Regex("^([A-Z]*)(\\d+)$").find(flightNo.trim().uppercase()) ?: return null
    val (prefix, digits) = match.destructured
    val n = digits.toInt()
    val other = if (n % 2 == 1) n + 1 else n - 1
    if (other <= 0) return null
    return prefix + other.toString().padStart(digits.length, '0')
}
