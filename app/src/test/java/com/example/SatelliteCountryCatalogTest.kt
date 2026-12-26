package com.example

import com.example.orbital.SatelliteCountryCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SatelliteCountryCatalogTest {

    @Test
    fun mapsOfficialSatcatOwnerCodesToCountryAndFlags() {
        val india = SatelliteCountryCatalog.fromOwnerCode("IND")
        assertEquals("India", india.countryName)
        assertEquals("🇮🇳", india.flagEmoji)

        val us = SatelliteCountryCatalog.fromOwnerCode("US")
        assertEquals("United States", us.countryName)
        assertEquals("🇺🇸", us.flagEmoji)

        val china = SatelliteCountryCatalog.fromOwnerCode("prc")
        assertEquals("China", china.countryName)
        assertEquals("🇨🇳", china.flagEmoji)

        val russia = SatelliteCountryCatalog.fromOwnerCode("CIS")
        assertEquals("Russia / CIS", russia.countryName)
        assertEquals("🇷🇺", russia.flagEmoji)

        val esa = SatelliteCountryCatalog.fromOwnerCode("ESA")
        assertEquals("European Space Agency", esa.countryName)
        assertEquals("🇪🇺", esa.flagEmoji)

        val iss = SatelliteCountryCatalog.fromOwnerCode("ISS")
        assertEquals("International", iss.countryName)
        assertEquals("🌐", iss.flagEmoji)
    }

    @Test
    fun distinguishesIndianGsatFromEuropeanGalileoGsat() {
        val indianGsat = SatelliteCountryCatalog.inferFromName("GSAT-30")
        assertNotNull(indianGsat)
        assertEquals("IND", indianGsat?.ownerCode)
        assertEquals("🇮🇳", indianGsat?.flagEmoji)

        val galileoGsat = SatelliteCountryCatalog.inferFromName("GSAT0201 (GALILEO 7)")
        assertNotNull(galileoGsat)
        assertEquals("ESA", galileoGsat?.ownerCode)
        assertEquals("🇪🇺", galileoGsat?.flagEmoji)
    }

    @Test
    fun infersCommonConstellationsAndLeavesAmbiguousNamesNull() {
        assertEquals("🇺🇸", SatelliteCountryCatalog.inferFromName("STARLINK-31234")?.flagEmoji)
        assertEquals("🇨🇳", SatelliteCountryCatalog.inferFromName("CSS (TIANHE)")?.flagEmoji)
        assertEquals("🇯🇵", SatelliteCountryCatalog.inferFromName("HIMAWARI-9")?.flagEmoji)
        assertEquals("🇮🇳", SatelliteCountryCatalog.inferFromName("CARTOSAT-3")?.flagEmoji)
        assertNull(SatelliteCountryCatalog.inferFromName("UNKNOWN-CUBESAT-99"))
    }

    @Test
    fun mapsSatnogsIso2CodesToFlags() {
        assertEquals("🇮🇳", SatelliteCountryCatalog.fromOwnerCode("IN").flagEmoji)
        assertEquals("🇩🇪", SatelliteCountryCatalog.fromOwnerCode("DE").flagEmoji)
        assertEquals("🇬🇧", SatelliteCountryCatalog.fromOwnerCode("GB").flagEmoji)
        assertEquals("🇯🇵", SatelliteCountryCatalog.fromOwnerCode("JP").flagEmoji)
        assertEquals("🇨🇳", SatelliteCountryCatalog.fromOwnerCode("CN").flagEmoji)
        assertEquals("🇷🇺", SatelliteCountryCatalog.fromOwnerCode("RU").flagEmoji)
    }
}
