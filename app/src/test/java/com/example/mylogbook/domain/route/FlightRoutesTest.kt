package com.example.mylogbook.domain.route

import com.example.mylogbook.data.FlightLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Route learning checked with made-up logbook entries (year 2030, fictional data). */
class FlightRoutesTest {

    private fun sector(id: Int, date: String, no: String, dep: String, arr: String) = FlightLog(
        id = id, recordType = "Flight", trainingType = "", expiryDate = "", logbookNumber = "",
        flightNo = no, aircraftReg = "", departure = dep, arrival = arr, dutyType = "Operating",
        flightDate = date, dutyOn = "", dutyOff = "", totalDuty = "",
        blockOff = "", blockOn = "", totalBlock = "", crewNames = "", notes = ""
    )

    private val logs = listOf(
        sector(1, "01/02/2030", "BG355", "DAC", "FCO"),
        sector(2, "03/02/2030", "BG356", "FCO", "DAC"),
        // Same number, two sectors on one day.
        sector(3, "05/02/2030", "BG202", "LHR", "ZYL"),
        sector(4, "05/02/2030", "BG202", "ZYL", "DAC"),
        // Turnaround with different numbers on one day.
        sector(5, "07/02/2030", "BG147", "DAC", "CGP"),
        sector(6, "07/02/2030", "BG148", "CGP", "DAC"),
        // BG355 later flew a different routing.
        sector(7, "10/02/2030", "BG355", "DAC", "MAN")
    )

    @Test
    fun singleSector_mostRecentRoutingFirst() {
        val r = routingsFor(logs, "BG355")
        assertEquals(listOf(listOf(RouteLeg("DAC", "MAN")), listOf(RouteLeg("DAC", "FCO"))), r)
    }

    @Test
    fun sameNumberOnSeveralSectors_isOneRouting() {
        assertEquals(listOf(listOf(RouteLeg("LHR", "ZYL"), RouteLeg("ZYL", "DAC"))), routingsFor(logs, "bg202"))
    }

    @Test
    fun departureFilter_andUnknownNumber() {
        assertEquals(listOf(listOf(RouteLeg("CGP", "DAC"))), routingsFor(logs, "BG148", departure = "CGP"))
        assertEquals(emptyList<List<RouteLeg>>(), routingsFor(logs, "BG148", departure = "DAC"))
        assertEquals(emptyList<List<RouteLeg>>(), routingsFor(logs, "BG999"))
    }

    @Test
    fun returnNumber_pairsOddAndEven() {
        assertEquals("BG356", returnFlightNo("BG355"))
        assertEquals("BG355", returnFlightNo("BG356"))
        assertEquals("BG0148", returnFlightNo("BG0147"))
        assertNull(returnFlightNo("CHARTER"))
    }
}
