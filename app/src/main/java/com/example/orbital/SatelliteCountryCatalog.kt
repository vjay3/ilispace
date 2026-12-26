package com.example.orbital

/**
 * Maps official CelesTrak / USSF SATCAT owner codes to human-readable country/agency names
 * and Unicode flag emojis. Also provides unambiguous name-prefix fallback before SATCAT
 * finishes loading.
 */
data class CountryOwnerInfo(
    val ownerCode: String,
    val countryName: String,
    val flagEmoji: String
)

object SatelliteCountryCatalog {

    private val ownerMap: Map<String, CountryOwnerInfo> = mapOf(
        "US" to CountryOwnerInfo("US", "United States", "🇺🇸"),
        "PRC" to CountryOwnerInfo("PRC", "China", "🇨🇳"),
        "CIS" to CountryOwnerInfo("CIS", "Russia / CIS", "🇷🇺"),
        "IND" to CountryOwnerInfo("IND", "India", "🇮🇳"),
        "JPN" to CountryOwnerInfo("JPN", "Japan", "🇯🇵"),
        "FR" to CountryOwnerInfo("FR", "France", "🇫🇷"),
        "GER" to CountryOwnerInfo("GER", "Germany", "🇩🇪"),
        "UK" to CountryOwnerInfo("UK", "United Kingdom", "🇬🇧"),
        "IT" to CountryOwnerInfo("IT", "Italy", "🇮🇹"),
        "CA" to CountryOwnerInfo("CA", "Canada", "🇨🇦"),
        "AUS" to CountryOwnerInfo("AUS", "Australia", "🇦🇺"),
        "SKOR" to CountryOwnerInfo("SKOR", "South Korea", "🇰🇷"),
        "KOR" to CountryOwnerInfo("KOR", "South Korea", "🇰🇷"),
        "NKOR" to CountryOwnerInfo("NKOR", "North Korea", "🇰🇵"),
        "BRAZ" to CountryOwnerInfo("BRAZ", "Brazil", "🇧🇷"),
        "ISRA" to CountryOwnerInfo("ISRA", "Israel", "🇮🇱"),
        "IRAN" to CountryOwnerInfo("IRAN", "Iran", "🇮🇷"),
        "TURK" to CountryOwnerInfo("TURK", "Türkiye", "🇹🇷"),
        "SAUD" to CountryOwnerInfo("SAUD", "Saudi Arabia", "🇸🇦"),
        "UAE" to CountryOwnerInfo("UAE", "United Arab Emirates", "🇦🇪"),
        "SPN" to CountryOwnerInfo("SPN", "Spain", "🇪🇸"),
        "NETH" to CountryOwnerInfo("NETH", "Netherlands", "🇳🇱"),
        "SWED" to CountryOwnerInfo("SWED", "Sweden", "🇸🇪"),
        "NOR" to CountryOwnerInfo("NOR", "Norway", "🇳🇴"),
        "SWTZ" to CountryOwnerInfo("SWTZ", "Switzerland", "🇨🇭"),
        "FIN" to CountryOwnerInfo("FIN", "Finland", "🇫🇮"),
        "DEN" to CountryOwnerInfo("DEN", "Denmark", "🇩🇰"),
        "BEL" to CountryOwnerInfo("BEL", "Belgium", "🇧🇪"),
        "AUT" to CountryOwnerInfo("AUT", "Austria", "🇦🇹"),
        "POL" to CountryOwnerInfo("POL", "Poland", "🇵🇱"),
        "POR" to CountryOwnerInfo("POR", "Portugal", "🇵🇹"),
        "GREC" to CountryOwnerInfo("GREC", "Greece", "🇬🇷"),
        "CZCH" to CountryOwnerInfo("CZCH", "Czechia", "🇨🇿"),
        "CZE" to CountryOwnerInfo("CZE", "Czechia", "🇨🇿"),
        "HUN" to CountryOwnerInfo("HUN", "Hungary", "🇭🇺"),
        "ROM" to CountryOwnerInfo("ROM", "Romania", "🇷🇴"),
        "BUL" to CountryOwnerInfo("BUL", "Bulgaria", "🇧🇬"),
        "EST" to CountryOwnerInfo("EST", "Estonia", "🇪🇪"),
        "LTU" to CountryOwnerInfo("LTU", "Lithuania", "🇱🇹"),
        "LVA" to CountryOwnerInfo("LVA", "Latvia", "🇱🇻"),
        "LUXE" to CountryOwnerInfo("LUXE", "Luxembourg", "🇱🇺"),
        "IRL" to CountryOwnerInfo("IRL", "Ireland", "🇮🇪"),
        "SVK" to CountryOwnerInfo("SVK", "Slovakia", "🇸🇰"),
        "SVN" to CountryOwnerInfo("SVN", "Slovenia", "🇸🇮"),
        "UKR" to CountryOwnerInfo("UKR", "Ukraine", "🇺🇦"),
        "BLR" to CountryOwnerInfo("BLR", "Belarus", "🇧🇾"),
        "KAZ" to CountryOwnerInfo("KAZ", "Kazakhstan", "🇰🇿"),
        "AZER" to CountryOwnerInfo("AZER", "Azerbaijan", "🇦🇿"),
        "ARM" to CountryOwnerInfo("ARM", "Armenia", "🇦🇲"),
        "ARGN" to CountryOwnerInfo("ARGN", "Argentina", "🇦🇷"),
        "CHLE" to CountryOwnerInfo("CHLE", "Chile", "🇨🇱"),
        "MEX" to CountryOwnerInfo("MEX", "Mexico", "🇲🇽"),
        "COL" to CountryOwnerInfo("COL", "Colombia", "🇨🇴"),
        "PER" to CountryOwnerInfo("PER", "Peru", "🇵🇪"),
        "VENZ" to CountryOwnerInfo("VENZ", "Venezuela", "🇻🇪"),
        "URY" to CountryOwnerInfo("URY", "Uruguay", "🇺🇾"),
        "BOL" to CountryOwnerInfo("BOL", "Bolivia", "🇧🇴"),
        "ECU" to CountryOwnerInfo("ECU", "Ecuador", "🇪🇨"),
        "NZ" to CountryOwnerInfo("NZ", "New Zealand", "🇳🇿"),
        "SING" to CountryOwnerInfo("SING", "Singapore", "🇸🇬"),
        "THAI" to CountryOwnerInfo("THAI", "Thailand", "🇹🇭"),
        "INDO" to CountryOwnerInfo("INDO", "Indonesia", "🇮🇩"),
        "MALA" to CountryOwnerInfo("MALA", "Malaysia", "🇲🇾"),
        "RP" to CountryOwnerInfo("RP", "Philippines", "🇵🇭"),
        "VTNM" to CountryOwnerInfo("VTNM", "Vietnam", "🇻🇳"),
        "PAKI" to CountryOwnerInfo("PAKI", "Pakistan", "🇵🇰"),
        "BGD" to CountryOwnerInfo("BGD", "Bangladesh", "🇧🇩"),
        "LKA" to CountryOwnerInfo("LKA", "Sri Lanka", "🇱🇰"),
        "NPL" to CountryOwnerInfo("NPL", "Nepal", "🇳🇵"),
        "TWN" to CountryOwnerInfo("TWN", "Taiwan", "🇹🇼"),
        "ROC" to CountryOwnerInfo("ROC", "Taiwan", "🇹🇼"),
        "MNG" to CountryOwnerInfo("MNG", "Mongolia", "🇲🇳"),
        "EGYP" to CountryOwnerInfo("EGYP", "Egypt", "🇪🇬"),
        "SAFR" to CountryOwnerInfo("SAFR", "South Africa", "🇿🇦"),
        "NIG" to CountryOwnerInfo("NIG", "Nigeria", "🇳🇬"),
        "ALG" to CountryOwnerInfo("ALG", "Algeria", "🇩🇿"),
        "MOR" to CountryOwnerInfo("MOR", "Morocco", "🇲🇦"),
        "TUN" to CountryOwnerInfo("TUN", "Tunisia", "🇹🇳"),
        "KEN" to CountryOwnerInfo("KEN", "Kenya", "🇰🇪"),
        "GHA" to CountryOwnerInfo("GHA", "Ghana", "🇬🇭"),
        "RWA" to CountryOwnerInfo("RWA", "Rwanda", "🇷🇼"),
        "AGO" to CountryOwnerInfo("AGO", "Angola", "🇦🇴"),
        "ETH" to CountryOwnerInfo("ETH", "Ethiopia", "🇪🇹"),
        "MUS" to CountryOwnerInfo("MUS", "Mauritius", "🇲🇺"),
        "IRQ" to CountryOwnerInfo("IRQ", "Iraq", "🇮🇶"),
        "JOR" to CountryOwnerInfo("JOR", "Jordan", "🇯🇴"),
        "KWT" to CountryOwnerInfo("KWT", "Kuwait", "🇰🇼"),
        "OMN" to CountryOwnerInfo("OMN", "Oman", "🇴🇲"),
        "QAT" to CountryOwnerInfo("QAT", "Qatar", "🇶🇦"),
        "BHR" to CountryOwnerInfo("BHR", "Bahrain", "🇧🇭"),
        "ESA" to CountryOwnerInfo("ESA", "European Space Agency", "🇪🇺"),
        "ESRO" to CountryOwnerInfo("ESRO", "European Space Agency", "🇪🇺"),
        "EUME" to CountryOwnerInfo("EUME", "EUMETSAT (Europe)", "🇪🇺"),
        "EUTE" to CountryOwnerInfo("EUTE", "Eutelsat (Europe)", "🇪🇺"),
        "FRIT" to CountryOwnerInfo("FRIT", "France / Italy", "🇫🇷"),
        "FGER" to CountryOwnerInfo("FGER", "France / Germany", "🇫🇷"),
        "GRSA" to CountryOwnerInfo("GRSA", "Greece / Saudi Arabia", "🇬🇷"),
        "CHBZ" to CountryOwnerInfo("CHBZ", "China / Brazil", "🇨🇳"),
        "CAUS" to CountryOwnerInfo("CAUS", "Canada / US", "🇨🇦"),
        "ISS" to CountryOwnerInfo("ISS", "International", "🌐"),
        "INTL" to CountryOwnerInfo("INTL", "International", "🌐"),
        "NATO" to CountryOwnerInfo("NATO", "NATO", "🌐"),
        "SES" to CountryOwnerInfo("SES", "SES (Luxembourg)", "🇱🇺"),
        "GLOB" to CountryOwnerInfo("GLOB", "Globalstar (US)", "🇺🇸"),
        "ORB" to CountryOwnerInfo("ORB", "Orbcomm (US)", "🇺🇸"),
        "IM" to CountryOwnerInfo("IM", "Inmarsat (UK)", "🇬🇧"),
        "ITSO" to CountryOwnerInfo("ITSO", "Intelsat", "🌐"),
        "STCT" to CountryOwnerInfo("STCT", "Singapore / Taiwan", "🇸🇬"),
        "AB" to CountryOwnerInfo("AB", "Arabsat", "🌐"),
        "AC" to CountryOwnerInfo("AC", "AsiaSat", "🇭🇰"),
        "O3B" to CountryOwnerInfo("O3B", "O3b / SES", "🇱🇺"),
        "RASC" to CountryOwnerInfo("RASC", "RASCOM (Africa)", "🌐"),
        "SEAL" to CountryOwnerInfo("SEAL", "Sea Launch", "🌐"),
        "UNK" to CountryOwnerInfo("UNK", "Unknown", "🛰️")
    )

    val unknown = CountryOwnerInfo("UNK", "Unknown", "🛰️")

    fun fromOwnerCode(rawCode: String?): CountryOwnerInfo {
        val code = rawCode?.trim()?.uppercase().orEmpty()
        if (code.isEmpty()) return unknown
        return ownerMap[code] ?: if (code.length == 2 && code.all { it in 'A'..'Z' }) {
            fromIso2Code(code)
        } else {
            CountryOwnerInfo(code, code, "🌐")
        }
    }

    /** Converts an ISO 3166-1 alpha-2 country code (e.g. "IN", "US", "JP") to a flag & name. */
    fun fromIso2Code(rawIso2: String?): CountryOwnerInfo {
        val iso = rawIso2?.trim()?.uppercase().orEmpty()
        if (iso.length != 2 || !iso.all { it in 'A'..'Z' }) return fromOwnerCode(iso)
        val flag = buildString {
            appendCodePoint(0x1F1E6 + (iso[0] - 'A'))
            appendCodePoint(0x1F1E6 + (iso[1] - 'A'))
        }
        val displayName = runCatching {
            java.util.Locale("", iso).displayCountry.ifBlank { iso }
        }.getOrDefault(iso)
        return CountryOwnerInfo(iso, displayName, flag)
    }

    /**
     * Quick lookup from unambiguous well-known satellite naming conventions while CelesTrak
     * SATCAT owner metadata is downloading or offline.
     */
    fun inferFromName(name: String): CountryOwnerInfo? {
        val n = name.trim().uppercase()
        return when {
            n.startsWith("ISS ") || n == "ISS" || n.contains("ZARYA") -> fromOwnerCode("ISS")
            n.startsWith("CSS ") || n.contains("TIANGONG") || n.startsWith("TIANZHOU") ||
                n.startsWith("SHENZHOU") || n.startsWith("BEIDOU") || n.startsWith("CZ-") ||
                n.startsWith("FENGYUN") || n.startsWith("FY-") || n.startsWith("GAOFEN") ||
                n.startsWith("YAOGAN") || n.startsWith("JILIN") || n.startsWith("QIANFAN") -> fromOwnerCode("PRC")
            n.startsWith("STARLINK") || n.startsWith("GPS ") || n.startsWith("NAVSTAR") ||
                n.startsWith("NOAA ") || n.startsWith("GOES ") || n.startsWith("IRIDIUM") ||
                n.startsWith("HST") || n.contains("HUBBLE") || n.startsWith("LANDSAT") ||
                n.startsWith("TDRS") || n.startsWith("CYGNSS") || n.startsWith("PLANET") ||
                n.startsWith("FLOCK") || n.startsWith("KUIPER") -> fromOwnerCode("US")
            n.startsWith("GSAT-") || n.startsWith("GSAT ") || n.startsWith("INSAT") || n.startsWith("CARTOSAT") ||
                n.startsWith("RESOURCESAT") || n.startsWith("OCEANSAT") || n.startsWith("IRNSS") ||
                n.startsWith("NVS-") || n.startsWith("RISAT") || n.startsWith("ADITYA") ||
                n.startsWith("ASTROSAT") || n.startsWith("EOS-") || n.startsWith("PSLV") ||
                n.startsWith("ISRO") || n.startsWith("SCATSAT") || n.startsWith("MEGHA-TROPIQUES") -> fromOwnerCode("IND")
            n.startsWith("ONEWEB") || n.startsWith("SKYNET") -> fromOwnerCode("UK")
            n.startsWith("GALILEO") || n.startsWith("SENTINEL") || n.startsWith("GSAT0") -> fromOwnerCode("ESA")
            n.startsWith("METEOSAT") || n.startsWith("METOP") || n.startsWith("MTG-") -> fromOwnerCode("EUME")
            n.startsWith("EUTELSAT") -> fromOwnerCode("EUTE")
            n.startsWith("COSMOS") || n.startsWith("GLONASS") || n.startsWith("PROGRESS") ||
                n.startsWith("SOYUZ") || n.startsWith("METEOR-") || n.startsWith("ELECTRO-") ||
                n.startsWith("KANOPUS") || n.startsWith("RESURS") || n.startsWith("MOLNIYA") -> fromOwnerCode("CIS")
            n.startsWith("HIMAWARI") || n.startsWith("QZS-") || n.startsWith("ALOS") ||
                n.startsWith("GCOM") || n.startsWith("GOSAT") || n.startsWith("GPM") ||
                n.startsWith("MICHIBIKI") || n.startsWith("KIZUNA") -> fromOwnerCode("JPN")
            n.startsWith("SPOT ") || n.startsWith("PLEIADES") || n.startsWith("JASON") ||
                n.startsWith("CNES") || n.startsWith("CSO-") -> fromOwnerCode("FR")
            n.startsWith("TERRASAR") || n.startsWith("TANDEM-X") || n.startsWith("SAR-LUPE") ||
                n.startsWith("ENMAP") -> fromOwnerCode("GER")
            n.startsWith("RADARSAT") || n.startsWith("RCM-") || n.startsWith("ANIK") ||
                n.startsWith("SAPPHIRE") -> fromOwnerCode("CA")
            n.startsWith("COSMO-SKYMED") || n.startsWith("PRISMA") -> fromOwnerCode("IT")
            n.startsWith("KOMPSAT") || n.startsWith("ARIRANG") || n.startsWith("GEO-KOMPSAT") -> fromOwnerCode("KOR")
            n.startsWith("CBERS") || n.startsWith("AMAZONIA") || n.startsWith("STAR ONE") -> fromOwnerCode("BRAZ")
            n.startsWith("TURKSAT") || n.startsWith("GOKTURK") || n.startsWith("IMECE") -> fromOwnerCode("TURK")
            n.startsWith("OFEQ") || n.startsWith("AMOS-") || n.startsWith("EROS") -> fromOwnerCode("ISRA")
            n.startsWith("PAKSAT") || n.startsWith("PRSS") -> fromOwnerCode("PAKI")
            n.startsWith("ARABSAT") || n.startsWith("SAUDISAT") -> fromOwnerCode("SAUD")
            n.startsWith("KHALIFASAT") || n.startsWith("MBZ-SAT") -> fromOwnerCode("UAE")
            n.startsWith("LAPAN") || n.startsWith("BRISAT") -> fromOwnerCode("INDO")
            n.startsWith("THAIPOL") || n.startsWith("THAICOM") || n.startsWith("THEOS") -> fromOwnerCode("THAI")
            n.startsWith("OPTUS") -> fromOwnerCode("AUS")
            else -> null
        }
    }
}
