package com.example.data

import com.example.model.ClimbingRoute
import com.example.model.CragArea
import com.example.model.HoldType
import com.example.model.QuickdrawBolt
import com.example.model.RockHold
import com.example.model.WallAngle
import com.example.model.WallZone
import kotlin.math.sin

object RouteCatalog {

    private val eightLaneOffsets = listOf(2.6f, 6.0f, 9.4f, 12.8f, 16.2f, 19.6f, 23.0f, 26.4f)

    val crags: List<CragArea> by lazy {
        listOf(
            suedsektorCrag(),
            westwandCrag(),
            mittelpfeilerCrag(),
            ostgrotteCrag(),
            alpengranitCrag(),
            roterCanyonCrag(),
            basaltpfeilerCrag(),
            gezeitenkarstCrag(),
            sonnenbogenCrag(),
            salzgratCrag()
        )
    }

    val allRoutes: List<ClimbingRoute> by lazy {
        crags.flatMap { it.routes }
    }

    fun getRoute(id: String): ClimbingRoute =
        CareerRoutes.get(id) ?: allRoutes.firstOrNull { it.id == id } ?: allRoutes.first()

    private data class RouteSpec(
        val id: String,
        val name: String,
        val grade: String,
        val difficultyLevel: Int,
        val description: String,
        val anchorY: Float,
        val overhangPercent: Int,
        val zones: List<WallZone>,
        val style: LaneHoldStyle
    )

    private fun buildCrag(
        cragId: String,
        cragName: String,
        gradeRange: String,
        description: String,
        width: Float,
        height: Float,
        specs: List<RouteSpec>
    ): CragArea {
        val routes = specs.mapIndexed { idx, spec ->
            val laneX = eightLaneOffsets.getOrElse(idx) {
                2.6f + idx * ((width - 5.2f) / (specs.size - 1).coerceAtLeast(1))
            }
            buildLaneRoute(
                id = spec.id,
                name = spec.name,
                grade = spec.grade,
                difficultyLevel = spec.difficultyLevel,
                cragId = cragId,
                cragName = cragName,
                cragGradeRange = gradeRange,
                description = spec.description,
                width = width,
                height = height,
                laneX = laneX,
                anchorY = spec.anchorY,
                overhangPercent = spec.overhangPercent,
                zones = spec.zones,
                style = spec.style
            )
        }
        return CragArea(
            id = cragId,
            name = cragName,
            gradeRange = gradeRange,
            description = description,
            routes = attachCompanionLines(routes)
        )
    }

    /**
     * Kletterplatz 1: Südsektor · Sonnenplatten (UIAA 3–5+)
     * Wide sunlit sandstone slab wall with 8 side-by-side beginner & cruiser routes.
     */
    private fun suedsektorCrag(): CragArea {
        val height = 11.4f
        val slabZones = listOf(
            WallZone(0f, 6.4f, WallAngle.SLAB, 0f),
            WallZone(6.4f, 9.2f, WallAngle.VERTICAL, 0f),
            WallZone(9.2f, height, WallAngle.SLAB, 0f)
        )
        val verticalExitZones = listOf(
            WallZone(0f, 4.6f, WallAngle.SLAB, 0f),
            WallZone(4.6f, 8.8f, WallAngle.VERTICAL, 0.08f),
            WallZone(8.8f, height, WallAngle.SLAB, 0f)
        )
        val steepFinishZones = listOf(
            WallZone(0f, 4.0f, WallAngle.SLAB, 0f),
            WallZone(4.0f, 8.2f, WallAngle.VERTICAL, 0.10f),
            WallZone(8.2f, height, WallAngle.STEEP, 0.18f)
        )
        return buildCrag(
            cragId = "suedsektor",
            cragName = "Südsektor · Sonnenplatten",
            gradeRange = "3–5+",
            description = "Breite, sonnige Sandsteinwand mit 8 klaren Platten- und Einsteiger-Linien.",
            width = 29.0f,
            height = height,
            specs = listOf(
                RouteSpec("sp_morgenstrahl", "Morgenstrahl", "3", 1, "Sehr flache Einsteiger-Platte mit tiefen Bändern und riesigen Henkeln.", 9.4f, 0, slabZones, LaneHoldStyle.BEGINNER_JUGS),
                RouteSpec("sp_sandband", "Sandband", "3+", 1, "Gemütliche Quer- und Bandkletterei ideal zum Aufwärmen.", 9.5f, 0, slabZones, LaneHoldStyle.BEGINNER_JUGS),
                RouteSpec("sonnenplatte", "Sonnenplatte", "4", 1, "Klassische Genuss-Platte mit breiten Griffen und guten Rastpositionen.", 9.6f, 0, slabZones, LaneHoldStyle.SLAB_CLASSIC),
                RouteSpec("sp_gecko", "Geckoplatte", "4+", 1, "Feine Reibungspassagen mit sonnigen Vorsprüngen im Mittelteil.", 9.7f, 2, slabZones, LaneHoldStyle.SLAB_CLASSIC),
                RouteSpec("sp_eidechse", "Sonnenecke", "4+", 2, "Abwechslungsreiche Kante zwischen zwei flachen Sandsteinbändern.", 9.8f, 4, verticalExitZones, LaneHoldStyle.SLAB_CLASSIC),
                RouteSpec("sp_suedrippe", "Südliche Rippe", "5", 2, "Steilere Abschlusskante im Südsektor mit präzisen Tritten und Zangen.", 9.9f, 6, verticalExitZones, LaneHoldStyle.VERTICAL_CRIMP),
                RouteSpec("sp_adlerblick", "Adlerblick", "5", 2, "Luftige Rippe mit markanten Leisten und tollem Tiefblick.", 10.0f, 8, verticalExitZones, LaneHoldStyle.VERTICAL_CRIMP),
                RouteSpec("sp_abendrot", "Abendrot", "5+", 2, "Spritziger Ausstieg über steile Sandsteinblöcke im Abendlicht.", 10.2f, 12, steepFinishZones, LaneHoldStyle.VERTICAL_CRIMP)
            )
        )
    }

    /**
     * Kletterplatz 2: Westwand · Kalkkanten (UIAA 4–6+)
     */
    private fun westwandCrag(): CragArea {
        val height = 12.4f
        val slabVert = listOf(
            WallZone(0f, 5.2f, WallAngle.SLAB, 0f),
            WallZone(5.2f, height, WallAngle.VERTICAL, 0.05f)
        )
        val vertSteep = listOf(
            WallZone(0f, 4.4f, WallAngle.SLAB, 0f),
            WallZone(4.4f, 7.6f, WallAngle.VERTICAL, 0.10f),
            WallZone(7.6f, height, WallAngle.STEEP, 0.22f)
        )
        val dihedralZones = listOf(
            WallZone(0f, 3.6f, WallAngle.VERTICAL, 0.08f),
            WallZone(3.6f, 8.2f, WallAngle.STEEP, 0.30f),
            WallZone(8.2f, height, WallAngle.VERTICAL, 0.12f)
        )
        val sharpEdgeZones = listOf(
            WallZone(0f, 3.2f, WallAngle.VERTICAL, 0.10f),
            WallZone(3.2f, 8.8f, WallAngle.STEEP, 0.34f),
            WallZone(8.8f, height, WallAngle.STEEP, 0.22f)
        )
        return buildCrag(
            cragId = "westwand",
            cragName = "Westwand · Kalkkanten",
            gradeRange = "4–6+",
            description = "Ausgedehnte Kalkwand mit 8 abwechslungsreichen Kanten-, Loch- und Verschneidungslinien.",
            width = 29.2f,
            height = height,
            specs = listOf(
                RouteSpec("kk_band", "Kalkband", "4", 1, "Gutmütige Kalkplatten mit ausgeprägten Querbändern und sicheren Rastpunkten.", 10.2f, 4, slabVert, LaneHoldStyle.SLAB_CLASSIC),
                RouteSpec("kk_stufen", "Kalkstufen", "4+", 2, "Gestufter Einstieg über helle Lochfelsen und klare Trittbänder.", 10.4f, 6, slabVert, LaneHoldStyle.SLAB_CLASSIC),
                RouteSpec("kalkkante", "Kalkkante", "5", 2, "Abwechslungsreiche Kante mit Zangen, Leisten und kleinen Kristalltritten.", 10.6f, 12, vertSteep, LaneHoldStyle.VERTICAL_CRIMP),
                RouteSpec("kk_pfeiler", "Grauer Pfeiler", "5", 2, "Geradlinige Pfeilerkante mit athletischer Fußarbeit im Mittelbereich.", 10.7f, 14, vertSteep, LaneHoldStyle.VERTICAL_CRIMP),
                RouteSpec("kk_loecher", "Löcherwand", "5+", 2, "Typische Karstlöcher in steilem Kalk mit flüssigen Bewegungen.", 10.8f, 18, vertSteep, LaneHoldStyle.VERTICAL_CRIMP),
                RouteSpec("kk_verschneidung", "Westverschneidung", "6", 3, "Technische Verschneidung mit runden Auflegern und steilem Ausstieg.", 10.9f, 22, dihedralZones, LaneHoldStyle.STEEP_TECHNICAL),
                RouteSpec("kk_sinter", "Sinterspur", "6", 3, "Schmale Sintersäule mit dynamischen Seitengriffen und guter Balance.", 11.0f, 24, dihedralZones, LaneHoldStyle.STEEP_TECHNICAL),
                RouteSpec("kk_schneide", "Kalkschneide", "6+", 3, "Ausgesetzte, scharfe Westkante mit anhaltender Körperspannung.", 11.2f, 28, sharpEdgeZones, LaneHoldStyle.STEEP_TECHNICAL)
            )
        )
    }

    /**
     * Kletterplatz 3: Mittelpfeiler · Risse (UIAA 5–7+)
     */
    private fun mittelpfeilerCrag(): CragArea {
        val height = 13.2f
        val steepCrack = listOf(
            WallZone(0f, 5.0f, WallAngle.VERTICAL, 0.10f),
            WallZone(5.0f, 9.2f, WallAngle.STEEP, 0.28f),
            WallZone(9.2f, height, WallAngle.VERTICAL, 0.08f)
        )
        val bulgeZones = listOf(
            WallZone(0f, 4.1f, WallAngle.VERTICAL, 0.10f),
            WallZone(4.1f, 7.0f, WallAngle.OVERHANG, 0.62f),
            WallZone(7.0f, 9.8f, WallAngle.STEEP, 0.34f),
            WallZone(9.8f, height, WallAngle.VERTICAL, 0.10f)
        )
        val towerZones = listOf(
            WallZone(0f, 3.4f, WallAngle.STEEP, 0.26f),
            WallZone(3.4f, 8.0f, WallAngle.OVERHANG, 0.74f),
            WallZone(8.0f, 10.6f, WallAngle.STEEP, 0.36f),
            WallZone(10.6f, height, WallAngle.VERTICAL, 0.12f)
        )
        val crownZones = listOf(
            WallZone(0f, 3.0f, WallAngle.STEEP, 0.30f),
            WallZone(3.0f, 8.8f, WallAngle.OVERHANG, 0.78f),
            WallZone(8.8f, 11.4f, WallAngle.STEEP, 0.38f),
            WallZone(11.4f, height, WallAngle.VERTICAL, 0.14f)
        )
        return buildCrag(
            cragId = "mittelpfeiler",
            cragName = "Mittelpfeiler · Risse",
            gradeRange = "5–7+",
            description = "Markanter Felspfeiler mit 8 geschwungenen Rissen, Wulsten und steilen Ausdauerlinien.",
            width = 29.4f,
            height = height,
            specs = listOf(
                RouteSpec("er_risskante", "Risskante", "5", 2, "Strukturierte Risslinie mit solider Fußtechnik und bequemen Bändern.", 11.1f, 16, steepCrack, LaneHoldStyle.VERTICAL_CRIMP),
                RouteSpec("er_spalte", "Sonnenspalt", "5+", 2, "Offener Riss mit griffigen Kanten auf beiden Seiten.", 11.2f, 20, steepCrack, LaneHoldStyle.VERTICAL_CRIMP),
                RouteSpec("eidechsenriss", "Eidechsenriss", "6", 3, "Technische Risskletterei mit Auflegern und knackigem Mittelüberhang.", 11.4f, 34, bulgeZones, LaneHoldStyle.STEEP_TECHNICAL),
                RouteSpec("er_kamin", "Pfeilerkamin", "6", 3, "Rhythmische Kamin- und Verschneidungszüge entlang der Pfeilermitte.", 11.5f, 32, bulgeZones, LaneHoldStyle.STEEP_TECHNICAL),
                RouteSpec("er_wulst", "Mittelwulst", "6+", 3, "Athletische Züge über den runden Felswulst mit knappen Tritten.", 11.5f, 40, bulgeZones, LaneHoldStyle.STEEP_TECHNICAL),
                RouteSpec("er_turm", "Pfeilerturm", "7", 4, "Steile Ausdauerkante über den Hauptwulst. Verlangt Ausschütteln.", 11.6f, 48, towerZones, LaneHoldStyle.OVERHANG_POWER),
                RouteSpec("er_haengend", "Hängepfeiler", "7", 4, "Anhaltend überhängende Risslinie mit weiten Schulterzügen.", 11.8f, 52, towerZones, LaneHoldStyle.OVERHANG_POWER),
                RouteSpec("er_krone", "Pfeilerkrone", "7+", 4, "Königslinie des Mittelpfeilers über den steilsten Überhang bis zur Krone.", 12.0f, 56, crownZones, LaneHoldStyle.OVERHANG_POWER)
            )
        )
    }

    /**
     * Kletterplatz 4: Ostgrotte · Dächer (UIAA 5–8+)
     */
    private fun ostgrotteCrag(): CragArea {
        val height = 14.4f
        val archZones = listOf(
            WallZone(0f, 4.4f, WallAngle.VERTICAL, 0.10f),
            WallZone(4.4f, 8.6f, WallAngle.STEEP, 0.36f),
            WallZone(8.6f, height, WallAngle.VERTICAL, 0.10f)
        )
        val grottoMid = listOf(
            WallZone(0f, 3.6f, WallAngle.STEEP, 0.24f),
            WallZone(3.6f, 8.6f, WallAngle.OVERHANG, 0.64f),
            WallZone(8.6f, height, WallAngle.STEEP, 0.28f)
        )
        val roofZones = listOf(
            WallZone(0f, 2.8f, WallAngle.STEEP, 0.30f),
            WallZone(2.8f, 5.6f, WallAngle.OVERHANG, 0.72f),
            WallZone(5.6f, 8.8f, WallAngle.ROOF, 0.92f),
            WallZone(8.8f, 11.8f, WallAngle.STEEP, 0.35f),
            WallZone(11.8f, height, WallAngle.VERTICAL, 0.10f)
        )
        val extremeRoof = listOf(
            WallZone(0f, 3.0f, WallAngle.STEEP, 0.34f),
            WallZone(3.0f, 6.4f, WallAngle.OVERHANG, 0.78f),
            WallZone(6.4f, 10.2f, WallAngle.ROOF, 0.98f),
            WallZone(10.2f, 12.4f, WallAngle.OVERHANG, 0.68f),
            WallZone(12.4f, height, WallAngle.STEEP, 0.25f)
        )
        return buildCrag(
            cragId = "ostgrotte",
            cragName = "Ostgrotte · Dächer",
            gradeRange = "5–8+",
            description = "Beeindruckende Überhang-Grotte mit tiefem Dach und 8 anspruchsvollen Linien.",
            width = 29.6f,
            height = height,
            specs = listOf(
                RouteSpec("ad_bogen", "Grottenbogen", "5", 2, "Athletischer Einstieg in die Grotte mit großzügigen Henkeln unter dem ersten Bogen.", 12.1f, 24, archZones, LaneHoldStyle.VERTICAL_CRIMP),
                RouteSpec("ad_tor", "Felsentor", "5+", 2, "Schwungvolle Linie entlang des hellen Grottenrandes.", 12.2f, 30, archZones, LaneHoldStyle.VERTICAL_CRIMP),
                RouteSpec("ad_kante", "Grottenkante", "6", 3, "Markante Außenkante mit guten Knieklemmern und steiler Mitte.", 12.4f, 40, grottoMid, LaneHoldStyle.STEEP_TECHNICAL),
                RouteSpec("adlerdach", "Adlerdach", "6+", 4, "Kräftiger Überhang mit Dachkante. Regelmäßiges Ausschütteln spart Kraft.", 12.6f, 56, roofZones, LaneHoldStyle.OVERHANG_POWER),
                RouteSpec("ad_nische", "Schattennische", "7", 4, "Kühle Dachkletterei mit technischen Auflegern und kniffligen Tritten.", 12.8f, 58, roofZones, LaneHoldStyle.OVERHANG_POWER),
                RouteSpec("ad_ueberhang", "Tiefer Überhang", "7+", 4, "Lange Ausdauer-Linie durch die dunkle Hauptwand der Grotte.", 13.0f, 62, roofZones, LaneHoldStyle.OVERHANG_POWER),
                RouteSpec("bergkoenig", "Bergkönig", "8", 5, "Lange Extrem-Linie durch Überhang und tiefes Dach.", 13.2f, 66, extremeRoof, LaneHoldStyle.ROOF_EXTREME),
                RouteSpec("ad_titan", "Grottendach", "8+", 5, "Maximale Kraftausdauer über das gesamte Dach mit weiten dynamischen Zügen.", 13.3f, 70, extremeRoof, LaneHoldStyle.ROOF_EXTREME)
            )
        )
    }

    /**
     * Kletterplatz 5: Alpengranit · Nordwand (UIAA 5–8)
     */
    private fun alpengranitCrag(): CragArea {
        val height = 13.6f
        val slabGranite = listOf(
            WallZone(0f, 5.4f, WallAngle.SLAB, 0f),
            WallZone(5.4f, 9.8f, WallAngle.VERTICAL, 0.08f),
            WallZone(9.8f, height, WallAngle.SLAB, 0f)
        )
        val crackGranite = listOf(
            WallZone(0f, 4.4f, WallAngle.VERTICAL, 0.08f),
            WallZone(4.4f, 9.2f, WallAngle.STEEP, 0.30f),
            WallZone(9.2f, height, WallAngle.VERTICAL, 0.10f)
        )
        val steepGranite = listOf(
            WallZone(0f, 3.8f, WallAngle.VERTICAL, 0.12f),
            WallZone(3.8f, 8.6f, WallAngle.OVERHANG, 0.62f),
            WallZone(8.6f, height, WallAngle.STEEP, 0.26f)
        )
        val northFaceRoof = listOf(
            WallZone(0f, 3.2f, WallAngle.STEEP, 0.26f),
            WallZone(3.2f, 8.8f, WallAngle.OVERHANG, 0.72f),
            WallZone(8.8f, 11.8f, WallAngle.STEEP, 0.34f),
            WallZone(11.8f, height, WallAngle.VERTICAL, 0.12f)
        )
        return buildCrag(
            cragId = "alpengranit",
            cragName = "Alpengranit · Nordwand",
            gradeRange = "5–8",
            description = "Hochalpiner, hell gesprenkelter Granitfels mit 8 scharfen Riss-, Block- und Wandlinien.",
            width = 29.4f,
            height = height,
            specs = listOf(
                RouteSpec("ag_platte", "Granitplatte", "5", 2, "Feinkörnige Reibungsplatte im hellen Alpengranit mit klaren Quarzkristallen.", 11.4f, 6, slabGranite, LaneHoldStyle.SLAB_CLASSIC),
                RouteSpec("ag_flechte", "Flechtenband", "5+", 2, "Alpines Querband entlang gelber Flechten mit weiten Trittwechseln.", 11.6f, 10, slabGranite, LaneHoldStyle.VERTICAL_CRIMP),
                RouteSpec("ag_riss", "Quarzriss", "6", 3, "Geradliniger Granitriss mit scharfen Seitengriffen und ausgesetztem Ausstieg.", 11.8f, 18, crackGranite, LaneHoldStyle.VERTICAL_CRIMP),
                RouteSpec("ag_block", "Blockkante", "6", 3, "Kraftvolle Blockkletterei an eckigem Nordwandgranit.", 11.9f, 22, crackGranite, LaneHoldStyle.STEEP_TECHNICAL),
                RouteSpec("ag_gletscher", "Gletscherblick", "6+", 3, "Luftige Wandmitte mit feinen Leisten und kühler Alpenbrise.", 12.0f, 28, crackGranite, LaneHoldStyle.STEEP_TECHNICAL),
                RouteSpec("ag_kante", "Nordpfeiler", "7+", 4, "Steile Nordwandkante an hellem Blockgranit mit athletischen Leistenpassagen.", 12.2f, 36, steepGranite, LaneHoldStyle.OVERHANG_POWER),
                RouteSpec("ag_scharte", "Eisenscharte", "7+", 4, "Scharfkantige Verschneidung hoch über dem Kar mit anspruchsvollem Finale.", 12.3f, 44, steepGranite, LaneHoldStyle.OVERHANG_POWER),
                RouteSpec("ag_gipfel", "Nordwandtraum", "8", 5, "Direkte Linie durch den steilsten Block der Nordwand bis auf den Grat.", 12.5f, 54, northFaceRoof, LaneHoldStyle.ROOF_EXTREME)
            )
        )
    }

    /**
     * Kletterplatz 6: Roter Canyon · Sandsteinturm (UIAA 4–7+)
     */
    private fun roterCanyonCrag(): CragArea {
        val height = 13.8f
        val terraceZones = listOf(
            WallZone(0f, 5.2f, WallAngle.SLAB, 0f),
            WallZone(5.2f, 9.6f, WallAngle.VERTICAL, 0.08f),
            WallZone(9.6f, height, WallAngle.SLAB, 0f)
        )
        val cleftZones = listOf(
            WallZone(0f, 4.0f, WallAngle.VERTICAL, 0.08f),
            WallZone(4.0f, 8.8f, WallAngle.STEEP, 0.38f),
            WallZone(8.8f, height, WallAngle.VERTICAL, 0.10f)
        )
        val spireZones = listOf(
            WallZone(0f, 3.6f, WallAngle.STEEP, 0.24f),
            WallZone(3.6f, 8.4f, WallAngle.OVERHANG, 0.68f),
            WallZone(8.4f, 11.4f, WallAngle.STEEP, 0.32f),
            WallZone(11.4f, height, WallAngle.VERTICAL, 0.10f)
        )
        return buildCrag(
            cragId = "rotercanyon",
            cragName = "Roter Canyon · Sandsteinturm",
            gradeRange = "4–7+",
            description = "Warmer, geschichteter Terrakotta-Sandstein mit 8 lochreichen Canyon-Linien.",
            width = 29.4f,
            height = height,
            specs = listOf(
                RouteSpec("rc_terrasse", "Canyonband", "4", 1, "Sonnige Schichtlinie im roten Sandstein mit tiefen Querbändern.", 11.2f, 4, terraceZones, LaneHoldStyle.BEGINNER_JUGS),
                RouteSpec("rc_stufe", "Rote Stufe", "4+", 1, "Großgriffige Sandsteinstufen perfekt für flüssiges Klettern.", 11.4f, 8, terraceZones, LaneHoldStyle.SLAB_CLASSIC),
                RouteSpec("rc_bucht", "Terrakotta-Riss", "5", 2, "Markante Schichtfuge mit bequemen Taschen und sonnigem Stand.", 11.6f, 14, terraceZones, LaneHoldStyle.VERTICAL_CRIMP),
                RouteSpec("rc_spalt", "Wüstenspalt", "6-", 3, "Ausgewaschene Taschen und vertikale Risse in tiefrotem Canyon-Sandstein.", 11.8f, 24, cleftZones, LaneHoldStyle.STEEP_TECHNICAL),
                RouteSpec("rc_pfeiler", "Sandsteinbogen", "6", 3, "Geschwungene Linie unter einem rötlichen Bogen mit runden Auflegern.", 12.0f, 28, cleftZones, LaneHoldStyle.STEEP_TECHNICAL),
                RouteSpec("rc_kante", "Wüstenkante", "6+", 3, "Exponierte Außenkante mit weiten Zügen zwischen ausgewaschenen Löchern.", 12.2f, 34, cleftZones, LaneHoldStyle.STEEP_TECHNICAL),
                RouteSpec("rc_turm", "Rote Nadel", "7", 4, "Luftige Turmlinie über markante Terrakotta-Überhänge mit Schulterzügen.", 12.4f, 42, spireZones, LaneHoldStyle.OVERHANG_POWER),
                RouteSpec("rc_falke", "Falkenturm", "7+", 4, "Steile Schlusswand über den Hauptüberhang bis auf die schmale Nadel.", 12.6f, 48, spireZones, LaneHoldStyle.OVERHANG_POWER)
            )
        )
    }

    /**
     * Kletterplatz 7: Basaltpfeiler · Vulkanwand (UIAA 6–9-)
     */
    private fun basaltpfeilerCrag(): CragArea {
        val height = 14.6f
        val columnZones = listOf(
            WallZone(0f, 4.2f, WallAngle.VERTICAL, 0.10f),
            WallZone(4.2f, 9.2f, WallAngle.STEEP, 0.32f),
            WallZone(9.2f, height, WallAngle.VERTICAL, 0.10f)
        )
        val prismOverhang = listOf(
            WallZone(0f, 3.2f, WallAngle.STEEP, 0.28f),
            WallZone(3.2f, 8.8f, WallAngle.OVERHANG, 0.74f),
            WallZone(8.8f, 11.8f, WallAngle.STEEP, 0.34f),
            WallZone(11.8f, height, WallAngle.VERTICAL, 0.12f)
        )
        val craterRoof = listOf(
            WallZone(0f, 2.8f, WallAngle.STEEP, 0.34f),
            WallZone(2.8f, 6.2f, WallAngle.OVERHANG, 0.80f),
            WallZone(6.2f, 10.4f, WallAngle.ROOF, 0.98f),
            WallZone(10.4f, 12.8f, WallAngle.OVERHANG, 0.66f),
            WallZone(12.8f, height, WallAngle.STEEP, 0.24f)
        )
        return buildCrag(
            cragId = "basaltpfeiler",
            cragName = "Basaltpfeiler · Vulkanwand",
            gradeRange = "6–9-",
            description = "Dunkle, sechseckige Basaltsäulen mit Bronze-Oxidation und 8 steilen Dach- und Pfeilerlinien.",
            width = 29.6f,
            height = height,
            specs = listOf(
                RouteSpec("bp_saeule", "Säulenkante", "6", 3, "Präzise Kletterei entlang kantiger Basaltsäulen mit festen Seitengriffen.", 12.0f, 20, columnZones, LaneHoldStyle.VERTICAL_CRIMP),
                RouteSpec("bp_prisma", "Prismenriss", "6", 3, "Rhythmische Kletterei zwischen dunklen sechseckigen Basaltfugen.", 12.2f, 26, columnZones, LaneHoldStyle.STEEP_TECHNICAL),
                RouteSpec("bp_orgel", "Basaltorgel", "6+", 3, "Steile Säulenreihe mit dynamischen Wechseln zwischen Kante und Riss.", 12.4f, 34, columnZones, LaneHoldStyle.STEEP_TECHNICAL),
                RouteSpec("bp_lava", "Lavawand", "7", 4, "Scharfe Basaltleisten im steilen Überhang mit knappen Ruhepunkten.", 12.6f, 42, prismOverhang, LaneHoldStyle.OVERHANG_POWER),
                RouteSpec("bp_pfeiler", "Vulkanpfeiler", "7+", 4, "Kraftvolle Linie über gestufte dunkle Basaltprismen mit Ausdauer-Mitte.", 12.8f, 48, prismOverhang, LaneHoldStyle.OVERHANG_POWER),
                RouteSpec("bp_kralle", "Glutkralle", "8", 5, "Ausgesetzte Dachkante an schwarzem Vulkanfels mit harten Zangen.", 13.1f, 58, craterRoof, LaneHoldStyle.ROOF_EXTREME),
                RouteSpec("bp_dach", "Schwarzes Dach", "8+", 5, "Dramatisches Überhang-Dach aus Säulenbasalt. Fordert volle Körperspannung.", 13.4f, 68, craterRoof, LaneHoldStyle.ROOF_EXTREME),
                RouteSpec("bp_krater", "Kraterdach", "9-", 5, "Ultimative Vulkanwand-Linie durch die tiefste Dachpassage des Sektors.", 13.6f, 74, craterRoof, LaneHoldStyle.ROOF_EXTREME)
            )
        )
    }

    /**
     * Kletterplatz 8: Gezeitenkarst · Küstenwand (UIAA 3–7+) — Foto 145057
     */
    private fun gezeitenkarstCrag(): CragArea {
        val height = 13.0f
        val tideSlab = listOf(
            WallZone(0f, 5.0f, WallAngle.SLAB, 0f),
            WallZone(5.0f, 9.5f, WallAngle.VERTICAL, 0.06f),
            WallZone(9.5f, height, WallAngle.SLAB, 0f)
        )
        val pocketWall = listOf(
            WallZone(0f, 3.8f, WallAngle.VERTICAL, 0.10f),
            WallZone(3.8f, 8.8f, WallAngle.STEEP, 0.34f),
            WallZone(8.8f, height, WallAngle.VERTICAL, 0.10f)
        )
        val cavePinnacle = listOf(
            WallZone(0f, 3.2f, WallAngle.STEEP, 0.24f),
            WallZone(3.2f, 8.2f, WallAngle.OVERHANG, 0.68f),
            WallZone(8.2f, 10.8f, WallAngle.STEEP, 0.32f),
            WallZone(10.8f, height, WallAngle.VERTICAL, 0.10f)
        )
        return buildCrag(
            cragId = "gezeitenkarst",
            cragName = "Gezeitenkarst · Küstenwand",
            gradeRange = "3–7+",
            description = "Scharfer, poröser Küstenkarst mit tiefer Höhlentasche, nasser Basis und 8 griffigen Linien.",
            width = 29.4f,
            height = height,
            specs = listOf(
                RouteSpec("gk_einstieg", "Flutsaum", "3", 1, "Leichter Einstieg direkt über den Gezeitensteinen mit tiefen Taschen.", 9.2f, 0, tideSlab, LaneHoldStyle.BEGINNER_JUGS),
                RouteSpec("gk_muschel", "Muschelband", "3+", 1, "Griffige Querband-Linie am sonnigen Küstenpfeiler — perfekt für Anfänger.", 9.4f, 0, tideSlab, LaneHoldStyle.BEGINNER_JUGS),
                RouteSpec("gk_schaum", "Gischtplatte", "4+", 1, "Raue Karstplatte mit satten Kristallen und klaren Tritten.", 10.0f, 4, tideSlab, LaneHoldStyle.SLAB_CLASSIC),
                RouteSpec("gk_loch", "Karstloch", "5", 2, "Markante Lochpassage entlang der tiefen Auswaschung.", 10.6f, 14, pocketWall, LaneHoldStyle.VERTICAL_CRIMP),
                RouteSpec("gk_riff", "Riffkante", "5+", 2, "Scharfe Außenkante über dem flachen Küstenbecken.", 10.9f, 20, pocketWall, LaneHoldStyle.VERTICAL_CRIMP),
                RouteSpec("gk_flut", "Hochwasser", "6+", 3, "Athletische Züge zwischen scharfen Zacken und runden Leisten.", 11.4f, 34, pocketWall, LaneHoldStyle.STEEP_TECHNICAL),
                RouteSpec("gk_grotte", "Karsthöhle", "7", 4, "Steile Höhlentasche mit knackigem Dachausstieg und weiter Reichweite.", 11.8f, 48, cavePinnacle, LaneHoldStyle.OVERHANG_POWER),
                RouteSpec("gk_zacke", "Gezeitenzacke", "7+", 4, "Luftige Spitze über porösen Überhangfels mit feinen Tritten.", 12.1f, 54, cavePinnacle, LaneHoldStyle.OVERHANG_POWER)
            )
        )
    }

    /**
     * Kletterplatz 9: Sonnenbogen · Goldsandstein (UIAA 3–8) — Foto 145140
     */
    private fun sonnenbogenCrag(): CragArea {
        val height = 13.6f
        val warmSlab = listOf(
            WallZone(0f, 5.4f, WallAngle.SLAB, 0f),
            WallZone(5.4f, 9.8f, WallAngle.VERTICAL, 0.08f),
            WallZone(9.8f, height, WallAngle.SLAB, 0f)
        )
        val archLine = listOf(
            WallZone(0f, 3.8f, WallAngle.VERTICAL, 0.12f),
            WallZone(3.8f, 8.6f, WallAngle.STEEP, 0.36f),
            WallZone(8.6f, height, WallAngle.VERTICAL, 0.10f)
        )
        val goldenOverhang = listOf(
            WallZone(0f, 3.0f, WallAngle.STEEP, 0.28f),
            WallZone(3.0f, 8.2f, WallAngle.OVERHANG, 0.72f),
            WallZone(8.2f, 11.2f, WallAngle.STEEP, 0.34f),
            WallZone(11.2f, height, WallAngle.VERTICAL, 0.10f)
        )
        return buildCrag(
            cragId = "sonnenbogen",
            cragName = "Sonnenbogen · Goldsandstein",
            gradeRange = "3–8",
            description = "Goldgelber, poröser Waben-Sandstein mit tiefen Schattenbögen und 8 abwechslungsreichen Routen.",
            width = 29.4f,
            height = height,
            specs = listOf(
                RouteSpec("sb_duene", "Sanddüne", "3", 1, "Sehr gutmütige Aufwärmroute über breite goldene Sandsteinstufen.", 9.3f, 0, warmSlab, LaneHoldStyle.BEGINNER_JUGS),
                RouteSpec("sb_wabe", "Wabenband", "4", 1, "Rauer Wabenfels mit riesigem Reibungshalt und vielen Raststellen.", 9.8f, 2, warmSlab, LaneHoldStyle.SLAB_CLASSIC),
                RouteSpec("sb_sonne", "Sonnenrippe", "4+", 2, "Flüssige Linie entlang der warm beleuchteten Rippe.", 10.4f, 8, warmSlab, LaneHoldStyle.SLAB_CLASSIC),
                RouteSpec("sb_fenster", "Sandfenster", "5+", 2, "Kletterei um eine markante Schattenhöhlung mit Zangen und Kanten.", 11.0f, 18, archLine, LaneHoldStyle.VERTICAL_CRIMP),
                RouteSpec("sb_bogen", "Goldbogen", "6", 3, "Klassische Bogenlinie unter dem Schattenüberhang hindurch.", 11.4f, 28, archLine, LaneHoldStyle.STEEP_TECHNICAL),
                RouteSpec("sb_kante", "Bernsteinkante", "6+", 3, "Technische Kante mit dynamischen Griffwechseln und hoher Fußarbeit.", 11.8f, 36, archLine, LaneHoldStyle.STEEP_TECHNICAL),
                RouteSpec("sb_schatten", "Tiefschatten", "7+", 4, "Kräftiger Überhang mit tiefen Henkeln im Dach und kleinem Ausstieg.", 12.2f, 52, goldenOverhang, LaneHoldStyle.OVERHANG_POWER),
                RouteSpec("sb_krone", "Sonnenkrone", "8", 5, "Königslinie über das gesamte goldene Sandsteindach — fordert Kraft & Mut.", 12.6f, 64, goldenOverhang, LaneHoldStyle.ROOF_EXTREME)
            )
        )
    }

    /**
     * Kletterplatz 10: Salzgrat · Klippenwand (UIAA 4–9+) — Kombination aus Foto 145140 & 145057
     */
    private fun salzgratCrag(): CragArea {
        val height = 14.8f
        val coastCruise = listOf(
            WallZone(0f, 4.8f, WallAngle.SLAB, 0f),
            WallZone(4.8f, 9.6f, WallAngle.VERTICAL, 0.10f),
            WallZone(9.6f, height, WallAngle.SLAB, 0f)
        )
        val dualSteep = listOf(
            WallZone(0f, 3.6f, WallAngle.VERTICAL, 0.12f),
            WallZone(3.6f, 8.8f, WallAngle.STEEP, 0.36f),
            WallZone(8.8f, height, WallAngle.OVERHANG, 0.56f)
        )
        val cliffRoof = listOf(
            WallZone(0f, 2.8f, WallAngle.STEEP, 0.32f),
            WallZone(2.8f, 6.2f, WallAngle.OVERHANG, 0.80f),
            WallZone(6.2f, 10.6f, WallAngle.ROOF, 0.99f),
            WallZone(10.6f, 13.0f, WallAngle.OVERHANG, 0.68f),
            WallZone(13.0f, height, WallAngle.STEEP, 0.24f)
        )
        return buildCrag(
            cragId = "salzgrat",
            cragName = "Salzgrat · Klippenwand",
            gradeRange = "4–9+",
            description = "Kombination aus grauem Gezeitenkarst unten und goldenem Sandstein-Dach oben — 8 Linien bis UIAA 9+.",
            width = 29.6f,
            height = height,
            specs = listOf(
                RouteSpec("sg_ufer", "Uferweg", "4", 1, "Bequemer Einstieg vom dunklen Karst in warme goldene Griffe.", 10.2f, 4, coastCruise, LaneHoldStyle.BEGINNER_JUGS),
                RouteSpec("sg_salz", "Salzband", "5", 2, "Luftige Querlinie über beide Gesteinsarten mit gutem Halt.", 10.8f, 10, coastCruise, LaneHoldStyle.SLAB_CLASSIC),
                RouteSpec("sg_brise", "Meeresbrise", "6", 3, "Athletische Übergangswand vom Karst ins goldene Überhangband.", 11.6f, 26, dualSteep, LaneHoldStyle.VERTICAL_CRIMP),
                RouteSpec("sg_gischt", "Gischtdach", "7", 4, "Steiler Start im nassen Fels, dynamisches Dachfinale oben.", 12.2f, 42, dualSteep, LaneHoldStyle.STEEP_TECHNICAL),
                RouteSpec("sg_sturm", "Sturmgrat", "7+", 4, "Ausdauernde Wand mit weiten Runouts und schmalen Leisten.", 12.8f, 52, dualSteep, LaneHoldStyle.OVERHANG_POWER),
                RouteSpec("sg_klippe", "Klippenkante", "8+", 5, "Kompromisslose Kante über tiefen Überhang — braucht starke Griffkraft.", 13.3f, 66, cliffRoof, LaneHoldStyle.ROOF_EXTREME),
                RouteSpec("sg_orakel", "Meeresorakel", "9", 5, "Elite-Testpiece durch das volle Dach mit winzigen Tritten und Dynamozügen.", 13.6f, 74, cliffRoof, LaneHoldStyle.ROOF_EXTREME),
                RouteSpec("sg_legende", "Salzlegende", "9+", 5, "Schwerste Route des Gebiets: Nur mit Top-Kraft, Mut, Flexibilität & Ausdauer machbar.", 13.8f, 78, cliffRoof, LaneHoldStyle.ROOF_EXTREME)
            )
        )
    }

    private fun attachCompanionLines(routes: List<ClimbingRoute>): List<ClimbingRoute> =
        routes.map { route ->
            val others = routes.filter { it.id != route.id }
            route.copy(
                companionHolds = others.flatMap { it.holds },
                companionBolts = others.flatMap { it.bolts }
            )
        }

    private enum class LaneHoldStyle {
        BEGINNER_JUGS,
        SLAB_CLASSIC,
        VERTICAL_CRIMP,
        STEEP_TECHNICAL,
        OVERHANG_POWER,
        ROOF_EXTREME
    }

    private fun buildLaneRoute(
        id: String,
        name: String,
        grade: String,
        difficultyLevel: Int,
        cragId: String,
        cragName: String,
        cragGradeRange: String,
        description: String,
        width: Float,
        height: Float,
        laneX: Float,
        anchorY: Float,
        overhangPercent: Int,
        zones: List<WallZone>,
        style: LaneHoldStyle
    ): ClimbingRoute {
        val prefix = id
        val holds = mutableListOf<RockHold>()
        var idx = 0
        fun addHold(
            dx: Float,
            y: Float,
            type: HoldType,
            w: Float,
            hgt: Float,
            rot: Float = 0f,
            start: Boolean = false
        ) {
            idx++
            holds += RockHold(
                id = "${prefix}_$idx",
                x = (laneX + dx).coerceIn(0.95f, width - 0.95f),
                y = y,
                width = w,
                height = hgt,
                type = type,
                rotationDeg = rot,
                chalkLevel = if (type == HoldType.FOOTHOLD) 0.36f else 0.72f,
                isStart = start
            )
        }

        val startW = when (style) {
            LaneHoldStyle.BEGINNER_JUGS -> 0.68f
            LaneHoldStyle.SLAB_CLASSIC -> 0.62f
            LaneHoldStyle.VERTICAL_CRIMP -> 0.56f
            else -> 0.52f
        }
        addHold(-0.38f, 0.58f, HoldType.LEDGE, startW, 0.25f, -3f, start = true) // LF
        addHold(0.38f, 0.62f, HoldType.LEDGE, startW, 0.25f, 3f, start = true)   // RF
        addHold(-0.48f, 1.54f, HoldType.JUG, startW, 0.29f, -5f, start = true)   // LH
        addHold(0.48f, 1.62f, HoldType.JUG, startW, 0.29f, 5f, start = true)     // RH

        val stepPattern = when (style) {
            LaneHoldStyle.BEGINNER_JUGS -> listOf(
                HoldType.JUG, HoldType.LEDGE, HoldType.JUG, HoldType.LEDGE, HoldType.JUG, HoldType.PINCH
            )
            LaneHoldStyle.SLAB_CLASSIC -> listOf(
                HoldType.JUG, HoldType.LEDGE, HoldType.PINCH, HoldType.JUG, HoldType.LEDGE, HoldType.CRIMP
            )
            LaneHoldStyle.VERTICAL_CRIMP -> listOf(
                HoldType.JUG, HoldType.PINCH, HoldType.CRIMP, HoldType.LEDGE, HoldType.SLOPER, HoldType.CRIMP
            )
            LaneHoldStyle.STEEP_TECHNICAL -> listOf(
                HoldType.PINCH, HoldType.OVERHANG_HOLD, HoldType.SLOPER, HoldType.JUG, HoldType.CRIMP, HoldType.OVERHANG_HOLD
            )
            LaneHoldStyle.OVERHANG_POWER -> listOf(
                HoldType.OVERHANG_HOLD, HoldType.CRIMP, HoldType.JUG, HoldType.SLOPER, HoldType.OVERHANG_HOLD, HoldType.PINCH
            )
            LaneHoldStyle.ROOF_EXTREME -> listOf(
                HoldType.OVERHANG_HOLD, HoldType.CRIMP, HoldType.SLOPER, HoldType.OVERHANG_HOLD, HoldType.JUG, HoldType.CRIMP
            )
        }

        val laneSeed = id.hashCode().toFloat() * 0.13f
        var y = 1.08f
        var step = 0
        while (y < anchorY - 0.35f) {
            val wave = sin(step * 1.15f + laneSeed) * (if (style == LaneHoldStyle.BEGINNER_JUGS) 0.36f else 0.56f)
            val side = if (step % 2 == 0) -1f else 1f
            val type = stepPattern[step % stepPattern.size]
            val baseW = when (type) {
                HoldType.JUG -> if (style == LaneHoldStyle.BEGINNER_JUGS) 0.72f else if (style == LaneHoldStyle.ROOF_EXTREME) 0.44f else 0.56f
                HoldType.LEDGE -> if (style == LaneHoldStyle.BEGINNER_JUGS) 0.76f else 0.64f
                HoldType.SLOPER -> if (style == LaneHoldStyle.ROOF_EXTREME) 0.44f else 0.54f
                HoldType.CRIMP -> if (style == LaneHoldStyle.ROOF_EXTREME) 0.34f else 0.43f
                HoldType.PINCH -> if (style == LaneHoldStyle.ROOF_EXTREME) 0.40f else 0.48f
                HoldType.OVERHANG_HOLD -> if (style == LaneHoldStyle.ROOF_EXTREME) 0.38f else 0.46f
                HoldType.FOOTHOLD -> if (style == LaneHoldStyle.ROOF_EXTREME) 0.30f else 0.40f
            }
            val baseH = when (type) {
                HoldType.JUG, HoldType.SLOPER -> if (style == LaneHoldStyle.BEGINNER_JUGS) 0.32f else 0.27f
                HoldType.LEDGE -> 0.27f
                HoldType.PINCH -> 0.34f
                HoldType.CRIMP -> if (style == LaneHoldStyle.ROOF_EXTREME) 0.15f else 0.19f
                HoldType.OVERHANG_HOLD -> if (style == LaneHoldStyle.ROOF_EXTREME) 0.19f else 0.24f
                HoldType.FOOTHOLD -> if (style == LaneHoldStyle.ROOF_EXTREME) 0.16f else 0.20f
            }
            val rot = side * (3f + (step % 4) * 2.5f)
            addHold(wave * 0.65f + side * 0.34f, y + 0.32f, type, baseW, baseH, rot)

            addHold(
                -side * 0.36f + wave * 0.35f,
                y,
                HoldType.FOOTHOLD,
                when {
                    style == LaneHoldStyle.BEGINNER_JUGS -> 0.52f
                    difficultyLevel <= 2 -> 0.45f
                    style == LaneHoldStyle.ROOF_EXTREME -> 0.28f
                    else -> 0.38f
                },
                if (style == LaneHoldStyle.ROOF_EXTREME) 0.16f else 0.21f,
                -side * 3f
            )

            if ((style == LaneHoldStyle.BEGINNER_JUGS && step % 2 == 0) || (difficultyLevel <= 2 && step % 3 == 1)) {
                addHold(0.05f * side, y + 0.16f, HoldType.LEDGE, 0.72f, 0.28f, 0f)
            }

            y += when {
                style == LaneHoldStyle.BEGINNER_JUGS -> 0.56f
                difficultyLevel <= 2 -> 0.62f
                style == LaneHoldStyle.ROOF_EXTREME -> 0.78f
                else -> 0.67f
            }
            step++
        }

        addHold(-0.36f, anchorY - 0.38f, HoldType.JUG, 0.64f, 0.30f, -3f)
        addHold(0.36f, anchorY - 0.34f, HoldType.JUG, 0.64f, 0.30f, 3f)

        val bolts = mutableListOf<QuickdrawBolt>()
        var by = if (style == LaneHoldStyle.BEGINNER_JUGS) 2.55f else 2.95f
        val boltStep = when {
            style == LaneHoldStyle.BEGINNER_JUGS -> 2.0f
            style == LaneHoldStyle.ROOF_EXTREME -> 2.85f
            else -> 2.35f
        }
        var bIdx = 1
        while (by < anchorY - 1.1f) {
            val swayX = sin(bIdx * 1.4f + laneSeed) * 0.16f
            bolts += QuickdrawBolt("${prefix}_b$bIdx", laneX + swayX, by)
            by += boltStep
            bIdx++
        }
        bolts += QuickdrawBolt("${prefix}_top", laneX, anchorY, isAnchor = true)

        val recommendedSkill = when {
            grade.startsWith("9+") -> 86
            grade.startsWith("9") -> 78
            grade.startsWith("8+") -> 70
            grade.startsWith("8") -> 62
            grade.startsWith("7+") -> 54
            grade.startsWith("7") -> 46
            grade.startsWith("6+") -> 38
            grade.startsWith("6") -> 30
            grade.startsWith("5+") -> 24
            grade.startsWith("5") -> 18
            grade.startsWith("4+") -> 12
            grade.startsWith("4") -> 8
            else -> 4
        }

        return ClimbingRoute(
            id = id,
            name = name,
            grade = grade,
            difficultyLevel = difficultyLevel,
            cragArea = "$cragName · UIAA $grade",
            description = description,
            heightMeters = height,
            overhangPercent = overhangPercent,
            widthMeters = width,
            zones = zones,
            holds = holds,
            bolts = bolts,
            startLeftHand = "${prefix}_3",
            startRightHand = "${prefix}_4",
            startLeftFoot = "${prefix}_1",
            startRightFoot = "${prefix}_2",
            cragId = cragId,
            cragName = cragName,
            cragGradeRange = cragGradeRange,
            laneCenterX = laneX,
            recommendedSkill = recommendedSkill
        )
    }
}
