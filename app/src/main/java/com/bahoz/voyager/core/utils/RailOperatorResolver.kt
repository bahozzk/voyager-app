package com.bahoz.voyager.core.utils

import androidx.compose.ui.graphics.Color
import java.util.Locale

data class RailOperatorBrand(
    val id: String,
    val badgeText: String,
    val assetFile: String?,
    val bgColor: Color,
    val fgColor: Color
)

object RailOperatorResolver {
    private val SNCF = RailOperatorBrand("sncf", "SNCF", "logo_sncf.svg", Color(0xFFC6005F), Color.White)
    private val OUIGO = RailOperatorBrand("ouigo", "OUIGO", "logo_ouigo.svg", Color(0xFF0095D9), Color.White)
    private val LYRIA = RailOperatorBrand("lyria", "LYRIA", "logo_lyria.svg", Color(0xFF002B5C), Color.White)
    private val TRANSDEV = RailOperatorBrand("transdev", "TD", "logo_transdev.svg", Color(0xFFE30613), Color.White)
    private val DB = RailOperatorBrand("db", "DB", "logo_db.svg", Color(0xFFEC0016), Color.White)
    private val FLIX = RailOperatorBrand("flix", "FLIX", "logo_flix.svg", Color(0xFF73D700), Color(0xFF0E2912))
    private val ODEG = RailOperatorBrand("odeg", "ODEG", "logo_odeg.svg", Color(0xFF006F44), Color.White)
    private val BTE = RailOperatorBrand("bte", "BTE", "logo_bte.svg", Color(0xFF003B70), Color.White)
    private val BRB = RailOperatorBrand("brb", "BRB", "logo_brb.svg", Color(0xFF005CA9), Color.White)
    private val METRONOM = RailOperatorBrand("metronom", "ME", "logo_metronom.svg", Color(0xFF004F9F), Color.White)
    private val ARVERIO = RailOperatorBrand("arverio", "ARV", "logo_arverio.svg", Color(0xFF005092), Color.White)
    private val AVG = RailOperatorBrand("avg", "AVG", "logo_avg.svg", Color(0xFFD5001C), Color.White)
    private val NATIONAL_EXPRESS = RailOperatorBrand("national_express", "NX", "logo_national_express.svg", Color(0xFF00205B), Color.White)
    private val ARRIVA = RailOperatorBrand("arriva", "Arriva", "logo_arriva.svg", Color(0xFF00A3E0), Color.White)
    private val SBAHN = RailOperatorBrand("sbahn", "S", "logo_sbahn.svg", Color(0xFF008D4F), Color.White)
    private val RENFE = RailOperatorBrand("renfe", "renfe", "logo_renfe.svg", Color(0xFF7B0051), Color.White)
    private val IRYO = RailOperatorBrand("iryo", "iryo", "logo_iryo.svg", Color(0xFFD91E2A), Color.White)
    private val EUSKOTREN = RailOperatorBrand("euskotren", "ET", "logo_euskotren.svg", Color(0xFF004987), Color.White)
    private val CERCANIAS = RailOperatorBrand("cercanias", "C", "logo_cercanias.svg", Color(0xFFE30613), Color.White)
    private val CP = RailOperatorBrand("cp", "CP", "logo_cp.svg", Color(0xFF006341), Color.White)
    private val TRENITALIA = RailOperatorBrand("trenitalia", "TI", "logo_trenitalia.svg", Color(0xFF006341), Color.White)
    private val ITALO = RailOperatorBrand("italo", "italo", "logo_italo.svg", Color(0xFF9E1B32), Color.White)
    private val TRENORD = RailOperatorBrand("trenord", "TN", "logo_trenord.svg", Color(0xFF00843D), Color.White)
    private val SBB = RailOperatorBrand("sbb", "SBB", "logo_sbb.svg", Color(0xFFEB0000), Color.White)
    private val OBB = RailOperatorBrand("obb", "ÖBB", "logo_obb.svg", Color(0xFFD5001C), Color.White)
    private val WESTBAHN = RailOperatorBrand("westbahn", "WB", "logo_westbahn.svg", Color(0xFF004F9F), Color.White)
    private val EUROSTAR = RailOperatorBrand("eurostar", "★", "logo_eurostar.svg", Color(0xFF0B1F3A), Color(0xFFFFD100))
    private val EUROPEAN_SLEEPER = RailOperatorBrand("european_sleeper", "ES", "logo_european_sleeper.svg", Color(0xFF1F2B5A), Color.White)
    private val NS = RailOperatorBrand("ns", "NS", "logo_ns.svg", Color(0xFFFFC917), Color(0xFF003082))
    private val SNCB = RailOperatorBrand("sncb", "SNCB", "logo_sncb.svg", Color(0xFF0056A4), Color.White)
    private val CFL = RailOperatorBrand("cfl", "CFL", "logo_cfl.svg", Color(0xFF8C1D40), Color.White)
    private val LNER = RailOperatorBrand("lner", "LNER", "logo_lner.svg", Color(0xFFCE0E2D), Color.White)
    private val CROSSCOUNTRY = RailOperatorBrand("crosscountry", "XC", "logo_crosscountry.svg", Color(0xFF660F21), Color.White)
    private val TPE = RailOperatorBrand("tpe", "TPE", "logo_tpe.svg", Color(0xFF00AEEF), Color.White)
    private val AVANTI = RailOperatorBrand("avanti", "AWC", "logo_avanti.svg", Color(0xFF004354), Color.White)
    private val GWR = RailOperatorBrand("gwr", "GWR", "logo_gwr.svg", Color(0xFF0A493E), Color.White)
    private val EMR = RailOperatorBrand("emr", "EMR", "logo_emr.svg", Color(0xFF4B286D), Color.White)
    private val NORTHERN = RailOperatorBrand("northern", "NT", "logo_northern.svg", Color(0xFF262262), Color.White)
    private val THAMESLINK = RailOperatorBrand("thameslink", "TL", "logo_thameslink.svg", Color(0xFFE94E8A), Color.White)
    private val LONDON_OVERGROUND = RailOperatorBrand("london_overground", "LO", "logo_london_overground.svg", Color(0xFFEF7B10), Color.White)
    private val HEATHROW_EXPRESS = RailOperatorBrand("heathrow_express", "HEX", "logo_heathrow_express.svg", Color(0xFF4E2A84), Color.White)
    private val CALEDONIAN_SLEEPER = RailOperatorBrand("caledonian_sleeper", "CS", "logo_caledonian_sleeper.svg", Color(0xFF005E5D), Color.White)
    private val TFW = RailOperatorBrand("tfw", "TfW", "logo_tfw.svg", Color(0xFFE4251B), Color.White)
    private val IRISH_RAIL = RailOperatorBrand("irish_rail", "IÉ", "logo_irish_rail.svg", Color(0xFF009A44), Color.White)
    private val CD = RailOperatorBrand("cd", "ČD", "logo_cd.svg", Color(0xFF005CA9), Color.White)
    private val REGIOJET = RailOperatorBrand("regiojet", "RJ", "logo_regiojet.svg", Color(0xFFF6C200), Color(0xFF1A1A1A))
    private val LEO = RailOperatorBrand("leo", "LEO", "logo_leo_express.svg", Color(0xFF1A1A1A), Color(0xFFFFB800))
    private val ZSSK = RailOperatorBrand("zssk", "ZSSK", "logo_zssk.svg", Color(0xFFE30613), Color.White)
    private val PKP = RailOperatorBrand("pkp", "PKP", "logo_pkp.svg", Color(0xFF0054A6), Color.White)
    private val POLREGIO = RailOperatorBrand("polregio", "PR", "logo_polregio.svg", Color(0xFF004F9F), Color.White)
    private val KOLEJE_SLASKIE = RailOperatorBrand("koleje_slaskie", "KŚ", "logo_koleje_slaskie.svg", Color(0xFF005CA9), Color.White)
    private val KOLEJE_DOLNOSLASKIE = RailOperatorBrand("kd", "KD", "logo_kd.svg", Color(0xFFF3C300), Color(0xFF1A1A1A))
    private val TRILEX = RailOperatorBrand("trilex", "TLX", "logo_trilex.svg", Color(0xFF009640), Color.White)
    private val ELIZABETH_LINE = RailOperatorBrand("elizabeth_line", "EL", "logo_elizabeth_line.svg", Color(0xFF6950A1), Color.White)
    private val LKA = RailOperatorBrand("lka", "ŁKA", "logo_lka.svg", Color(0xFFFFD100), Color(0xFF1A1A1A))
    private val KM = RailOperatorBrand("km", "KM", "logo_km.svg", Color(0xFF009B3A), Color.White)
    private val SKM_WARSZAWA = RailOperatorBrand("skm_warszawa", "SKM", "logo_skm_warszawa.svg", Color(0xFFD9261C), Color.White)
    private val WTP = RailOperatorBrand("wtp", "WTP", "logo_wtp.svg", Color(0xFFD9261C), Color.White)
    private val MAV = RailOperatorBrand("mav", "MÁV", "logo_mav.svg", Color(0xFF005AA9), Color.White)
    private val GYSEV = RailOperatorBrand("gysev", "GYSEV", "logo_gysev.svg", Color(0xFF007A33), Color(0xFFFFD100))
    private val CFR = RailOperatorBrand("cfr", "CFR", "logo_cfr.svg", Color(0xFF0052A5), Color.White)
    private val IRC = RailOperatorBrand("irc", "IRC", "logo_irc.svg", Color(0xFFD62828), Color.White)
    private val TFC = RailOperatorBrand("tfc", "TFC", "logo_tfc.svg", Color(0xFF0054A6), Color.White)
    private val FEROTRAFIC = RailOperatorBrand("ferotrafic", "FT", "logo_ferotrafic.svg", Color(0xFF1D4E89), Color.White)
    private val HZ = RailOperatorBrand("hz", "HŽ", "logo_hz.svg", Color(0xFF003D82), Color.White)
    private val SZ = RailOperatorBrand("sz", "SŽ", "logo_sz.svg", Color(0xFF005CA9), Color.White)
    private val ZFBIH = RailOperatorBrand("zfbih", "ŽFBH", "logo_zfbih.svg", Color(0xFF0038A8), Color.White)
    private val HELLENIC = RailOperatorBrand("hellenic", "HT", "logo_hellenic.svg", Color(0xFF0D2C54), Color.White)
    private val BDZ = RailOperatorBrand("bdz", "BDŽ", "logo_bdz.svg", Color(0xFF0057B7), Color.White)
    private val TCDD = RailOperatorBrand("tcdd", "TCDD", "logo_tcdd.svg", Color(0xFF005596), Color.White)
    private val SJ = RailOperatorBrand("sj", "SJ", "logo_sj.svg", Color(0xFF007A33), Color.White)
    private val MALARTAG = RailOperatorBrand("malartag", "MÄL", "logo_malartag.svg", Color(0xFF003B71), Color.White)
    private val SNALLTAGET = RailOperatorBrand("snalltaget", "SNT", "logo_snalltaget.svg", Color(0xFFDA291C), Color.White)
    private val ORESUNDSTAG = RailOperatorBrand("oresundstag", "ØT", "logo_oresundstag.svg", Color(0xFF4F545B), Color.White)
    private val SKANETRAFIKEN = RailOperatorBrand("skanetrafiken", "SKT", "logo_skanetrafiken.svg", Color(0xFF009639), Color.White)
    private val VASTTRAFIK = RailOperatorBrand("vasttrafik", "VT", "logo_vasttrafik.svg", Color(0xFF009FDA), Color.White)
    private val VY = RailOperatorBrand("vy", "Vy", "logo_vy.svg", Color(0xFF008450), Color.White)
    private val FLYTOGET = RailOperatorBrand("flytoget", "FLY", "logo_flytoget.svg", Color(0xFFEC6608), Color.White)
    private val DSB = RailOperatorBrand("dsb", "DSB", "logo_dsb.svg", Color(0xFFC8102E), Color.White)
    private val VR = RailOperatorBrand("vr", "VR", "logo_vr.svg", Color(0xFF009B48), Color.White)
    private val SRBIJA_VOZ = RailOperatorBrand("srbija_voz", "SV", "logo_srbija_voz.svg", Color(0xFFD62828), Color.White)
    private val ZPCG = RailOperatorBrand("zpcg", "ŽPCG", "logo_zpcg.svg", Color(0xFF004B87), Color.White)
    private val MZ_TRANSPORT = RailOperatorBrand("mz_transport", "MŽ", "logo_mz_transport.svg", Color(0xFF1D4ED8), Color.White)
    private val LTG_LINK = RailOperatorBrand("ltg_link", "LTG", "logo_ltg_link.svg", Color(0xFFE30613), Color.White)
    private val VIVI = RailOperatorBrand("vivi", "VIVI", "logo_vivi.svg", Color(0xFF009A44), Color.White)
    private val ELRON = RailOperatorBrand("elron", "ELR", "logo_elron.svg", Color(0xFFF36F21), Color.White)
    private val BLABLACAR = RailOperatorBrand("blablacar", "BBC", "logo_blablacar_bus.svg", Color(0xFF00AFF5), Color.White)
    private val ITABUS = RailOperatorBrand("itabus", "ITA", null, Color(0xFF0055B8), Color.White)
    private val RER = RailOperatorBrand("rer", "RER", null, Color(0xFF003CA6), Color.White)
    private val RER_A = RailOperatorBrand("rer_a", "RER A", "logo_rer_a.svg", Color(0xFFE3051C), Color.White)
    private val RER_B = RailOperatorBrand("rer_b", "RER B", "logo_rer_b.svg", Color(0xFF5291CE), Color.White)
    private val RER_C = RailOperatorBrand("rer_c", "RER C", "logo_rer_c.svg", Color(0xFFFFCE00), Color(0xFF1A1A1A))
    private val RER_D = RailOperatorBrand("rer_d", "RER D", "logo_rer_d.svg", Color(0xFF00814F), Color.White)
    private val RER_E = RailOperatorBrand("rer_e", "RER E", "logo_rer_e.svg", Color(0xFFC04191), Color.White)
    private val RATP = RailOperatorBrand("ratp", "RATP", "logo_ratp.svg", Color(0xFF14C5B4), Color.White)

    private val RER_LINE_REGEX = Regex("""^(?:RER\s*)?([A-E])(?:\s|\d|$)""")
    private val RER_PREFIX_REGEX = Regex("""^RER\s*[A-E](?:\s|\d|$)""")
    private val RER_AGENCY_REGEX = Regex("""(?<![\p{L}\p{N}])rer(?![\p{L}\p{N}])""")
    private val SBAHN_REGEX = Regex("""(?<![\p{L}\p{N}])s-?bahn(?![\p{L}\p{N}])""")
    private val NS_REGEX = Regex("""(?<![\p{L}\p{N}])ns(?![\p{L}\p{N}])""")
    private val DB_REGEX = Regex("""(?<![\p{L}\p{N}])db(?![\p{L}\p{N}])""")
    private val MAV_REGEX = Regex("""(?<![\p{L}\p{N}])m[aá]v(?![\p{L}\p{N}])""")
    private val SBB_REGEX = Regex("""(?<![\p{L}\p{N}])(sbb|cff|ffs|bls|sob|rhb)(?![\p{L}\p{N}])""")
    private val DSB_REGEX = Regex("""(?<![\p{L}\p{N}])dsb(?![\p{L}\p{N}])""")
    private val SJ_REGEX = Regex("""(?<![\p{L}\p{N}])sj(?![\p{L}\p{N}])""")
    private val VR_REGEX = Regex("""(?<![\p{L}\p{N}])vr(?![\p{L}\p{N}])""")
    private val VY_REGEX = Regex("""(?<![\p{L}\p{N}])vy(?![\p{L}\p{N}])""")
    private val CP_REGEX = Regex("""(?<![\p{L}\p{N}])cp(?![\p{L}\p{N}])""")
    private val CFL_REGEX = Regex("""(?<![\p{L}\p{N}])cfl(?![\p{L}\p{N}])""")
    private val BRB_REGEX = Regex("""(?<![\p{L}\p{N}])brb(?![\p{L}\p{N}])""")
    private val BTE_REGEX = Regex("""(?<![\p{L}\p{N}])bte(?![\p{L}\p{N}])""")
    private val TPE_REGEX = Regex("""(?<![\p{L}\p{N}])tpe(?![\p{L}\p{N}])""")
    private val GWR_REGEX = Regex("""(?<![\p{L}\p{N}])gwr(?![\p{L}\p{N}])""")
    private val EMR_REGEX = Regex("""(?<![\p{L}\p{N}])emr(?![\p{L}\p{N}])""")
    private val TFW_REGEX = Regex("""(?<![\p{L}\p{N}])tfw(?![\p{L}\p{N}])""")
    private val LNER_REGEX = Regex("""(?<![\p{L}\p{N}])lner(?![\p{L}\p{N}])""")
    private val OBB_REGEX = Regex("""(?<![\p{L}\p{N}])(obb|oebb)(?![\p{L}\p{N}])""")
    private val AVG_REGEX = Regex("""(?<![\p{L}\p{N}])avg(?![\p{L}\p{N}])""")
    private val ARRIVA_REGEX = Regex("""(?<![\p{L}\p{N}])arriva(?![\p{L}\p{N}])""")

    private fun resolveRer(l: String): RailOperatorBrand = when (RER_LINE_REGEX.find(l)?.groupValues?.get(1)) {
        "A" -> RER_A; "B" -> RER_B; "C" -> RER_C; "D" -> RER_D; "E" -> RER_E
        else -> RER
    }

    fun resolve(agencyName: String?, lineName: String?): RailOperatorBrand? {
        val a = agencyName?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val l = lineName?.trim()?.uppercase(Locale.ROOT).orEmpty()

        if (l.isNotEmpty()) when {
            "LYRIA" in l -> return LYRIA
            "OUIGO" in l -> return OUIGO
            "EUROSTAR" in l || "THALYS" in l || l.startsWith("EST ") -> return EUROSTAR
            l.startsWith("FLIXBUS") || l.startsWith("FLIXTRAIN") || l.startsWith("FLX") -> return FLIX
            "IRYO" in l -> return IRYO
            "ITALO" in l -> return ITALO
            "TRENORD" in l -> return TRENORD
            l.startsWith("WB ") || "WESTBAHN" in l -> return WESTBAHN
            "REGIOJET" in l -> return REGIOJET
            "BLABLACAR" in l || "BLABLABUS" in l -> return BLABLACAR
            "ITABUS" in l -> return ITABUS
            l.startsWith("RJX") || l.startsWith("RAILJET") || l.startsWith("NJ ") || l.startsWith("NIGHTJET") -> return OBB
            RER_PREFIX_REGEX.containsMatchIn(l) -> return resolveRer(l)
        }

        if (a.isNotEmpty()) when {
            "lyria" in a -> return LYRIA
            "ouigo" in a -> return OUIGO
            "eurostar" in a || "thalys" in a -> return EUROSTAR
            "european sleeper" in a -> return EUROPEAN_SLEEPER
            "flix" in a -> return FLIX
            "iryo" in a -> return IRYO
            "trenord" in a -> return TRENORD
            "italo" in a || a == "ntv" -> return ITALO
            "westbahn" in a -> return WESTBAHN
            "regiojet" in a || "student agency" in a -> return REGIOJET
            "blablacar" in a || "blablabus" in a -> return BLABLACAR
            "itabus" in a -> return ITABUS
            RER_AGENCY_REGEX.containsMatchIn(a) -> return resolveRer(l)
            "ratp" in a && RER_LINE_REGEX.containsMatchIn(l) -> return resolveRer(l)
            "ratp" in a -> return RATP
            SBAHN_REGEX.containsMatchIn(a) -> return SBAHN
            "cercanias" in a || "cercanías" in a || "rodalies" in a -> return CERCANIAS
            "london overground" in a -> return LONDON_OVERGROUND
            "elizabeth line" in a -> return ELIZABETH_LINE
            "thameslink" in a -> return THAMESLINK
            "heathrow express" in a -> return HEATHROW_EXPRESS
            "flytoget" in a -> return FLYTOGET
            "caledonian sleeper" in a -> return CALEDONIAN_SLEEPER
            "avanti west coast" in a || a == "avanti" -> return AVANTI
            "great western railway" in a || GWR_REGEX.containsMatchIn(a) -> return GWR
            "east midlands railway" in a || EMR_REGEX.containsMatchIn(a) -> return EMR
            a == "northern" || "northern trains" in a || "northern rail" in a -> return NORTHERN
            "transport for wales" in a || TFW_REGEX.containsMatchIn(a) -> return TFW
            "transpennine" in a || TPE_REGEX.containsMatchIn(a) -> return TPE
            LNER_REGEX.containsMatchIn(a) || "london north eastern" in a -> return LNER
            "crosscountry" in a || "cross country" in a -> return CROSSCOUNTRY
            "national express" in a -> return NATIONAL_EXPRESS
            ARRIVA_REGEX.containsMatchIn(a) -> return ARRIVA
            "bayerische regiobahn" in a || BRB_REGEX.containsMatchIn(a) -> return BRB
            "metronom" in a -> return METRONOM
            "arverio" in a -> return ARVERIO
            "albtal-verkehrs-gesellschaft" in a || AVG_REGEX.containsMatchIn(a) -> return AVG
            "odeg" in a || "ostdeutsche eisenbahn" in a -> return ODEG
            "bahntouristik" in a || BTE_REGEX.containsMatchIn(a) -> return BTE
            "interregional" in a -> return IRC
            "transferoviar" in a -> return TFC
            "ferotrafic" in a -> return FEROTRAFIC
            "transdev" in a -> return TRANSDEV
            a.startsWith("zou") -> return SNCF
            "leo express" in a -> return LEO
            "polregio" in a -> return POLREGIO
            "koleje śląskie" in a || "koleje slaskie" in a -> return KOLEJE_SLASKIE
            "koleje dolnośląskie" in a || "koleje dolnoslaskie" in a -> return KOLEJE_DOLNOSLASKIE
            "trilex" in a || "länderbahn" in a || "laenderbahn" in a -> return TRILEX
            "łódzka kolej aglomeracyjna" in a || "lodzka kolej aglomeracyjna" in a -> return LKA
            "koleje mazowieckie" in a -> return KM
            "skm warszawa" in a -> return SKM_WARSZAWA
            "warszawski transport publiczny" in a -> return WTP
            "euskotren" in a -> return EUSKOTREN
            "gysev" in a || "raaberbahn" in a -> return GYSEV
            "snälltåget" in a || "snalltaget" in a || "snälltåg" in a -> return SNALLTAGET
            "mälartåg" in a || "malartag" in a -> return MALARTAG
            "öresundståg" in a || "oresundstag" in a -> return ORESUNDSTAG
            "skånetrafiken" in a || "skanetrafiken" in a -> return SKANETRAFIKEN
            "västtrafik" in a || "vasttrafik" in a -> return VASTTRAFIK
            "elron" in a || "eesti liinirongid" in a -> return ELRON
            "sncf" in a || "inoui" in a || "voyageurs" in a || "intercités" in a || "intercites" in a -> return SNCF
            "deutsche bahn" in a || DB_REGEX.containsMatchIn(a) -> return DB
            "renfe" in a -> return RENFE
            "comboios de portugal" in a || CP_REGEX.containsMatchIn(a) -> return CP
            "trenitalia" in a -> return TRENITALIA
            "schweizerische bundesbahnen" in a || SBB_REGEX.containsMatchIn(a) -> return SBB
            "österreichische bundesbahnen" in a || "öbb" in a || OBB_REGEX.containsMatchIn(a) -> return OBB
            "nederlandse spoorwegen" in a || NS_REGEX.containsMatchIn(a) -> return NS
            "sncb" in a || "nmbs" in a -> return SNCB
            "chemins de fer luxembourgeois" in a || CFL_REGEX.containsMatchIn(a) -> return CFL
            "irish rail" in a || "iarnród éireann" in a || "iarnrod eireann" in a -> return IRISH_RAIL
            "čd" in a || "ceske drahy" in a || "české dráhy" in a -> return CD
            "zssk" in a || "železničná spoločnosť" in a || "zeleznicna spolocnost" in a -> return ZSSK
            "pkp" in a -> return PKP
            MAV_REGEX.containsMatchIn(a) -> return MAV
            "cfr" in a || "căile ferate" in a -> return CFR
            "hž" in a || "hzpp" in a -> return HZ
            "sž" in a || "slovenske železnice" in a || "potniški promet" in a -> return SZ
            "željeznice fbih" in a || "zeljeznice fbih" in a || "žfbih" in a -> return ZFBIH
            "hellenic train" in a -> return HELLENIC
            "bdz" in a || "bdž" in a || "бдж" in a || "български" in a || "bulgarian" in a -> return BDZ
            "tcdd" in a -> return TCDD
            "dänische staatsbahnen" in a || DSB_REGEX.containsMatchIn(a) -> return DSB
            SJ_REGEX.containsMatchIn(a) -> return SJ
            VY_REGEX.containsMatchIn(a) || "entur" in a -> return VY
            VR_REGEX.containsMatchIn(a) -> return VR
            "srbija voz" in a || "србија воз" in a -> return SRBIJA_VOZ
            "žpcg" in a || "zpcg" in a || "željeznički prevoz crne gore" in a -> return ZPCG
            "македонски железници" in a || "macedonian railways" in a || "mz transport" in a -> return MZ_TRANSPORT
            "norrtåg" in a || "norrtag" in a -> return VR
            "ltg link" in a || "ltg-link" in a || "lietuvos geležinkeliai" in a -> return LTG_LINK
            "vivi" in a || "pasažieru vilciens" in a || "pasazieru vilciens" in a -> return VIVI
        }

        if (l.isNotEmpty()) when {
            l.startsWith("TGV") || l.startsWith("INOUI") || l.startsWith("TER ") || l == "TER" || l.startsWith("INTERCITÉ") || l.startsWith("INTERCITE") || l.startsWith("ICN ") || l == "ICN" -> return SNCF
            l.startsWith("AVE") || l.startsWith("AVLO") || l.startsWith("ALVIA") || l.startsWith("EUROMED") || l.startsWith("AVANT") -> return RENFE
            l.startsWith("FRECCIA") || l.startsWith("FR ") || l.startsWith("FA ") || l.startsWith("FB ") -> return TRENITALIA
            l.startsWith("ICE") -> return DB
            l.startsWith("YHT") || l.startsWith("TCDD") -> return TCDD
            l.startsWith("BDZ") || l.startsWith("BDŽ") || l.startsWith("МБВ") || l.startsWith("MBV") -> return BDZ
            l.startsWith("LEO ") || l == "LEO" -> return LEO
            l.startsWith("LNER") -> return LNER
            l.startsWith("XC") && l.length > 2 && l[2].isDigit() -> return CROSSCOUNTRY
            l == "TPE" || l.startsWith("TPE ") -> return TPE
            l.startsWith("ODEG") -> return ODEG
            l.startsWith("SBB") -> return SBB
        }
        return null
    }
}