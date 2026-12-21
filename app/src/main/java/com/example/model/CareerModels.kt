package com.example.model

enum class MuscleGroup(
    val displayName: String,
    val shortName: String,
    val description: String
) {
    UNTERARM("Unterarm", "UA", "Greifen & Halten an Griffen"),
    OBERARM("Oberarm", "OA", "Hochziehen & Wegdrücken"),
    OBERSCHENKEL("Oberschenkel", "OS", "Aufstehen aus der Hocke"),
    WADEN("Waden", "WD", "Stehen auf kleinen Tritten"),
    RUMPF("Rumpf", "RU", "Körperspannung im Überhang")
}

enum class SkillType(
    val displayName: String,
    val shortName: String,
    val description: String
) {
    AUSDAUER("Ausdauer", "AUS", "Puls-Steuerung & Durchhaltevermögen"),
    KRAFT("Kraft", "KRF", "Gesamtwert aus 5 Muskelgruppen"),
    GELENKIGKEIT("Flexibilität", "FLX", "Bewegungsumfang & hohe Tritte"),
    MUT("Mut", "MUT", "Ruhe an Kanten, Runouts & kleinen Tritten"),
    BALANCE("Balance", "BAL", "Gewichtsverlagerung & Füße entlasten Arme"),
    GRIFFKRAFT("Griffkraft", "GRF", "Macht kleinere & rutschigere Griffe greifbar"),
    KONZENTRATION("Konzentration", "KON", "Sauberes, schnelles Greifen & Seilzug"),
    GEWICHT("Gewicht", "KG", "Masse aus Skelett, Muskeln & Fettpolster")
}

data class CharacterSkills(
    val ausdauer: Float = 18f,
    val kraft: Float = 18f,
    val gelenkigkeit: Float = 18f,
    val mut: Float = 18f,
    val balance: Float = 18f,
    val griffkraft: Float = 18f,
    val konzentration: Float = 18f,
    val gewicht: Float = 72f, // cached kg display value for legacy callers
    val muskelUnterarm: Float = kraft,
    val muskelOberarm: Float = kraft,
    val muskelOberschenkel: Float = kraft,
    val muskelWaden: Float = kraft,
    val muskelRumpf: Float = kraft,
    val fatKg: Float = 8.5f
) {
    operator fun get(skill: SkillType): Float = when (skill) {
        SkillType.AUSDAUER -> ausdauer
        SkillType.KRAFT -> muscleAverage
        SkillType.GELENKIGKEIT -> gelenkigkeit
        SkillType.MUT -> mut
        SkillType.BALANCE -> balance
        SkillType.GRIFFKRAFT -> griffkraft
        SkillType.KONZENTRATION -> konzentration
        SkillType.GEWICHT -> bodyWeightKg()
    }

    fun getMuscle(group: MuscleGroup): Float = when (group) {
        MuscleGroup.UNTERARM -> muskelUnterarm
        MuscleGroup.OBERARM -> muskelOberarm
        MuscleGroup.OBERSCHENKEL -> muskelOberschenkel
        MuscleGroup.WADEN -> muskelWaden
        MuscleGroup.RUMPF -> muskelRumpf
    }

    val muscleAverage: Float
        get() = (muskelUnterarm + muskelOberarm + muskelOberschenkel + muskelWaden + muskelRumpf) / 5f

    fun addMuscle(group: MuscleGroup, delta: Float): CharacterSkills {
        val updated = when (group) {
            MuscleGroup.UNTERARM -> copy(muskelUnterarm = (muskelUnterarm + delta).coerceIn(5f, 100f))
            MuscleGroup.OBERARM -> copy(muskelOberarm = (muskelOberarm + delta).coerceIn(5f, 100f))
            MuscleGroup.OBERSCHENKEL -> copy(muskelOberschenkel = (muskelOberschenkel + delta).coerceIn(5f, 100f))
            MuscleGroup.WADEN -> copy(muskelWaden = (muskelWaden + delta).coerceIn(5f, 100f))
            MuscleGroup.RUMPF -> copy(muskelRumpf = (muskelRumpf + delta).coerceIn(5f, 100f))
        }
        val avg = updated.muscleAverage
        return updated.copy(kraft = avg, gewicht = updated.bodyWeightKg())
    }

    fun add(skill: SkillType, delta: Float): CharacterSkills = when (skill) {
        SkillType.AUSDAUER -> copy(ausdauer = (ausdauer + delta).coerceIn(5f, 100f))
        SkillType.KRAFT -> copy(
            muskelUnterarm = (muskelUnterarm + delta).coerceIn(5f, 100f),
            muskelOberarm = (muskelOberarm + delta).coerceIn(5f, 100f),
            muskelOberschenkel = (muskelOberschenkel + delta).coerceIn(5f, 100f),
            muskelWaden = (muskelWaden + delta).coerceIn(5f, 100f),
            muskelRumpf = (muskelRumpf + delta).coerceIn(5f, 100f)
        ).let { it.copy(kraft = it.muscleAverage, gewicht = it.bodyWeightKg()) }
        SkillType.GELENKIGKEIT -> copy(gelenkigkeit = (gelenkigkeit + delta).coerceIn(5f, 100f))
        SkillType.MUT -> copy(mut = (mut + delta).coerceIn(5f, 100f))
        SkillType.BALANCE -> copy(balance = (balance + delta).coerceIn(5f, 100f))
        SkillType.GRIFFKRAFT -> copy(griffkraft = (griffkraft + delta).coerceIn(5f, 100f))
        SkillType.KONZENTRATION -> copy(konzentration = (konzentration + delta).coerceIn(5f, 100f))
        SkillType.GEWICHT -> copy(fatKg = (fatKg + delta).coerceIn(1.5f, 22f)).let { it.copy(gewicht = it.bodyWeightKg()) }
    }

    fun addAll(delta: Float): CharacterSkills = copy(
        ausdauer = (ausdauer + delta).coerceIn(5f, 100f),
        muskelUnterarm = (muskelUnterarm + delta).coerceIn(5f, 100f),
        muskelOberarm = (muskelOberarm + delta).coerceIn(5f, 100f),
        muskelOberschenkel = (muskelOberschenkel + delta).coerceIn(5f, 100f),
        muskelWaden = (muskelWaden + delta).coerceIn(5f, 100f),
        muskelRumpf = (muskelRumpf + delta).coerceIn(5f, 100f),
        gelenkigkeit = (gelenkigkeit + delta).coerceIn(5f, 100f),
        mut = (mut + delta).coerceIn(5f, 100f),
        balance = (balance + delta).coerceIn(5f, 100f),
        griffkraft = (griffkraft + delta).coerceIn(5f, 100f),
        konzentration = (konzentration + delta).coerceIn(5f, 100f)
    ).let { it.copy(kraft = it.muscleAverage, gewicht = it.bodyWeightKg()) }

    fun adjustFat(deltaKg: Float): CharacterSkills =
        copy(fatKg = (fatKg + deltaKg).coerceIn(1.5f, 22f)).let { it.copy(gewicht = it.bodyWeightKg()) }

    /**
     * Realistic body weight in kg derived from skeletal size + earned muscle mass + unused fat reserve.
     * For an adult (heightScale = 1.0): ~57 kg base skeleton/organs + up to ~9.5 kg muscle + fatKg.
     */
    fun bodyWeightKg(heightScale: Float = 1.0f): Float {
        val hNorm = heightScale.coerceIn(0.58f, 1.14f)
        val sizeMult = hNorm * hNorm * (0.45f + 0.55f * hNorm)
        val skeletonKg = 57.0f * sizeMult
        val muscleMassKg = (muscleAverage / 100f) * 9.5f * sizeMult
        val scaledFatKg = fatKg * sizeMult
        return (skeletonKg + muscleMassKg + scaledFatKg).coerceIn(18f, 115f)
    }

    /** Muscle mass contribution in kg for transparent UI breakdown. */
    fun muscleMassKg(heightScale: Float = 1.0f): Float {
        val hNorm = heightScale.coerceIn(0.58f, 1.14f)
        val sizeMult = hNorm * hNorm * (0.45f + 0.55f * hNorm)
        return (muscleAverage / 100f) * 9.5f * sizeMult
    }

    /**
     * Mild detraining if the player hasn't climbed for more than 7 days.
     * Physical stats fade slightly faster than mental/technical skills, with a soft floor at 5.
     */
    fun applyDetraining(daysSinceLastClimb: Float): CharacterSkills {
        if (daysSinceLastClimb <= 7f) return this
        val extraWeeks = ((daysSinceLastClimb - 7f) / 7f).coerceAtMost(12f)
        val physDrop = extraWeeks * 1.4f
        val techDrop = extraWeeks * 0.7f
        val fatGain = extraWeeks * 0.35f
        return copy(
            ausdauer = (ausdauer - physDrop * 1.15f).coerceAtLeast(5f),
            muskelUnterarm = (muskelUnterarm - physDrop).coerceAtLeast(5f),
            muskelOberarm = (muskelOberarm - physDrop).coerceAtLeast(5f),
            muskelOberschenkel = (muskelOberschenkel - physDrop * 0.85f).coerceAtLeast(5f),
            muskelWaden = (muskelWaden - physDrop * 0.85f).coerceAtLeast(5f),
            muskelRumpf = (muskelRumpf - physDrop * 0.9f).coerceAtLeast(5f),
            griffkraft = (griffkraft - physDrop * 1.05f).coerceAtLeast(5f),
            gelenkigkeit = (gelenkigkeit - techDrop * 0.95f).coerceAtLeast(5f),
            balance = (balance - techDrop * 0.65f).coerceAtLeast(5f),
            konzentration = (konzentration - techDrop * 0.65f).coerceAtLeast(5f),
            mut = (mut - techDrop * 0.55f).coerceAtLeast(5f),
            fatKg = (fatKg + fatGain).coerceAtMost(20f)
        ).let { it.copy(kraft = it.muscleAverage, gewicht = it.bodyWeightKg()) }
    }

    val average: Float
        get() = (ausdauer + muscleAverage + gelenkigkeit + mut + balance + griffkraft + konzentration) / 7f

    val muscleFactor: Float
        get() = 0.78f + ((muscleAverage + griffkraft) / 200f) * 0.72f

    /**
     * Load factor comparing body weight (skeleton + muscles + unused fat) relative to skeletal frame.
     * Lean athletic climber ≈ 0.92x, heavy/untrained climber with extra fat ≈ 1.18–1.35x.
     */
    fun weightLoadFactorForHeight(heightScale: Float = 1.0f): Float {
        val hNorm = heightScale.coerceIn(0.58f, 1.14f)
        val idealRefKg = 68.0f * (hNorm * hNorm * (0.45f + 0.55f * hNorm))
        return (bodyWeightKg(hNorm) / idealRefKg.coerceAtLeast(16f)).coerceIn(0.76f, 1.44f)
    }

    val weightLoadFactor: Float
        get() = weightLoadFactorForHeight(1.0f)
}

data class TrainingCategoryScore(
    val id: String,
    val label: String,
    val scorePct: Int,
    val detailText: String,
    val skillGainLabel: String
)

data class ClimbTrainingReport(
    val routeName: String,
    val grade: String,
    val isSummit: Boolean,
    val movementScore: Int,
    val effortScore: Int,
    val courageScore: Int,
    val enduranceScore: Int,
    val stretchScore: Int,
    val totalMoves: Int,
    val dynamicMoves: Int,
    val maxRunoutMeters: Float,
    val shakeOuts: Int,
    val activeClimbSeconds: Float,
    val skillGains: Map<SkillType, Float>,
    val categories: List<TrainingCategoryScore>,
    val muscleGains: Map<MuscleGroup, Float> = emptyMap(),
    val fatDeltaKg: Float = 0f,
    val avgHeartRateBpm: Int = 110,
    val optimalHrSeconds: Float = 0f,
    val highHrSeconds: Float = 0f
) {
    val totalGain: Float get() = skillGains.values.sum() + muscleGains.values.sum()
    val overallScore: Int get() = ((movementScore + effortScore + courageScore + enduranceScore + stretchScore) / 5f).toInt()
    val hasEarnedProgress: Boolean get() = totalGain >= 0.05f || fatDeltaKg <= -0.02f
}

data class CharacterAppearance(
    val skinR: Float,
    val skinG: Float,
    val skinB: Float,
    val hairR: Float,
    val hairG: Float,
    val hairB: Float,
    val shirtR: Float,
    val shirtG: Float,
    val shirtB: Float,
    val pantsR: Float,
    val pantsG: Float,
    val pantsB: Float,
    val shoeR: Float,
    val shoeG: Float,
    val shoeB: Float,
    val baseHeightFactor: Float = 1.0f,
    val accentHex: Long = 0xFFE86A33
)

enum class LifeStage(
    val ageYears: Int,
    val label: String,
    val heightScale: Float,
    val headScale: Float,
    val stageMuscleMult: Float,
    val wearsHelmet: Boolean,
    val wearsHarness: Boolean,
    val isSwimwear: Boolean
) {
    CHILD_6(6, "Kind · 6 Jahre", 0.64f, 1.32f, 0.72f, false, false, false),
    CHILD_10(10, "Kind · 10 Jahre", 0.78f, 1.16f, 0.82f, false, false, false),
    TEEN_16(16, "Jugendlich · 16 Jahre", 0.93f, 1.03f, 0.96f, false, true, false),
    ADULT_PRO(24, "Erwachsen / Profi", 1.06f, 0.92f, 1.22f, true, true, false)
}

data class CareerCharacter(
    val id: String,
    val name: String,
    val archetype: String,
    val bio: String,
    val baseSkills: CharacterSkills,
    val appearance: CharacterAppearance
)

enum class EnvironmentTheme {
    PLAYGROUND_PYRAMID,
    MEDITERRANEAN_COVE,
    INDOOR_GYM,
    INDOOR_LEAD_ARENA,
    OUTDOOR_CRAG
}

enum class LevelGoalMode {
    PLAYGROUND_TOP,
    COVE_WATER_JUMP,
    INDOOR_TOPROPE,
    LEAD_CLIPPING_TUTORIAL,
    LEAD_OUTDOOR_PRO,
    FREE_BOULDER
}

data class CareerLevelDef(
    val levelNumber: Int,
    val routeId: String,
    val title: String,
    val subtitle: String,
    val locationLabel: String,
    val lifeStage: LifeStage,
    val environment: EnvironmentTheme,
    val goalMode: LevelGoalMode,
    val hasRope: Boolean,
    val hasClippingUI: Boolean,
    val showClipTutorialOverlay: Boolean = false,
    val maxWaterFallHeight: Float? = null,
    val completionTitle: String,
    val completionMessage: String
)

data class CharacterVisualProfile(
    val characterId: String,
    val lifeStage: LifeStage,
    val appearance: CharacterAppearance,
    val muscleScale: Float,
    val heightScale: Float,
    val forearmScale: Float = muscleScale,
    val upperArmScale: Float = muscleScale,
    val thighScale: Float = muscleScale,
    val calfScale: Float = muscleScale,
    val coreScale: Float = muscleScale,
    val fatScale: Float = 1.0f
) {
    companion object {
        private fun segScale(stageMult: Float, muscleVal: Float, gripBonus: Float = 0f): Float {
            val m = 0.76f + ((muscleVal + gripBonus) / 100f) * 0.56f
            return (stageMult * m).coerceIn(0.62f, 1.56f)
        }

        fun from(character: CareerCharacter, stage: LifeStage, skills: CharacterSkills): CharacterVisualProfile {
            val combinedMuscle = (stage.stageMuscleMult * skills.muscleFactor).coerceIn(0.62f, 1.48f)
            val finalHeight = (stage.heightScale * character.appearance.baseHeightFactor).coerceIn(0.58f, 1.14f)
            val fatScale = (0.94f + (skills.fatKg / 14f) * 0.24f).coerceIn(0.94f, 1.24f)
            return CharacterVisualProfile(
                characterId = character.id,
                lifeStage = stage,
                appearance = character.appearance,
                muscleScale = combinedMuscle,
                heightScale = finalHeight,
                forearmScale = segScale(stage.stageMuscleMult, skills.muskelUnterarm, skills.griffkraft * 0.18f),
                upperArmScale = segScale(stage.stageMuscleMult, skills.muskelOberarm),
                thighScale = segScale(stage.stageMuscleMult, skills.muskelOberschenkel),
                calfScale = segScale(stage.stageMuscleMult, skills.muskelWaden),
                coreScale = (segScale(stage.stageMuscleMult, skills.muskelRumpf) * fatScale).coerceIn(0.64f, 1.55f),
                fatScale = fatScale
            )
        }
    }
}

object CareerCatalog {
    val characters: List<CareerCharacter> = listOf(
        CareerCharacter(
            id = "anfaenger",
            name = "Anfänger",
            archetype = "Einsteiger",
            bio = "Untrainiert mit kleinem Fettpolster — ideal für den Aufbau.",
            baseSkills = CharacterSkills(
                ausdauer = 6f, kraft = 5.6f, gelenkigkeit = 7f, mut = 6f, balance = 5f,
                griffkraft = 4f, konzentration = 6f, gewicht = 69f,
                muskelUnterarm = 5f, muskelOberarm = 5f, muskelOberschenkel = 7f, muskelWaden = 6f, muskelRumpf = 5f,
                fatKg = 11.5f
            ),
            appearance = CharacterAppearance(0.86f, 0.68f, 0.56f, 0.45f, 0.28f, 0.14f, 0.18f, 0.58f, 0.62f, 0.18f, 0.22f, 0.27f, 0.90f, 0.36f, 0.20f, 0.96f, 0xFF5B8FA8)
        ),
        CareerCharacter(
            id = "profi",
            name = "Profi",
            archetype = "Weltklasse",
            bio = "Austrainierte Muskeln, minimaler Fettanteil — bereit für UIAA 9+.",
            baseSkills = CharacterSkills(
                ausdauer = 95f, kraft = 96f, gelenkigkeit = 94f, mut = 97f, balance = 95f,
                griffkraft = 98f, konzentration = 94f, gewicht = 68f,
                muskelUnterarm = 97f, muskelOberarm = 96f, muskelOberschenkel = 94f, muskelWaden = 95f, muskelRumpf = 98f,
                fatKg = 2.0f
            ),
            appearance = CharacterAppearance(0.80f, 0.60f, 0.47f, 0.14f, 0.11f, 0.09f, 0.88f, 0.64f, 0.18f, 0.18f, 0.20f, 0.26f, 0.20f, 0.68f, 0.82f, 1.05f, 0xFFE0A32E)
        ),
        CareerCharacter(
            id = "mut_typ",
            name = "Mutig",
            archetype = "Mut-Spezialist",
            bio = "Durchschnittlich, aber extrem nervenstark über jeder Exe.",
            baseSkills = CharacterSkills(
                ausdauer = 48f, kraft = 49f, gelenkigkeit = 50f, mut = 94f, balance = 50f,
                griffkraft = 48f, konzentration = 52f, gewicht = 68f,
                muskelUnterarm = 48f, muskelOberarm = 49f, muskelOberschenkel = 50f, muskelWaden = 49f, muskelRumpf = 49f,
                fatKg = 6.5f
            ),
            appearance = CharacterAppearance(0.68f, 0.48f, 0.36f, 0.12f, 0.09f, 0.08f, 0.80f, 0.30f, 0.18f, 0.20f, 0.24f, 0.22f, 0.88f, 0.72f, 0.20f, 1.01f, 0xFFCC4D2E)
        ),
        CareerCharacter(
            id = "kraft_typ",
            name = "Kraftpaket",
            archetype = "Kraft-Spezialist",
            bio = "Breite Oberarme & starker Rumpf — etwas schwerer durch Muskelmasse.",
            baseSkills = CharacterSkills(
                ausdauer = 50f, kraft = 92f, gelenkigkeit = 48f, mut = 50f, balance = 49f,
                griffkraft = 54f, konzentration = 48f, gewicht = 71f,
                muskelUnterarm = 90f, muskelOberarm = 96f, muskelOberschenkel = 88f, muskelWaden = 88f, muskelRumpf = 96f,
                fatKg = 5.0f
            ),
            appearance = CharacterAppearance(0.82f, 0.63f, 0.50f, 0.26f, 0.18f, 0.12f, 0.20f, 0.38f, 0.66f, 0.20f, 0.20f, 0.22f, 0.90f, 0.36f, 0.18f, 1.04f, 0xFF3361A8)
        ),
        CareerCharacter(
            id = "flex_typ",
            name = "Gelenkig",
            archetype = "Flexibilitäts-Spezialist",
            bio = "Leicht & extrem beweglich — glänzt bei hohen Tritten.",
            baseSkills = CharacterSkills(
                ausdauer = 50f, kraft = 48f, gelenkigkeit = 94f, mut = 49f, balance = 52f,
                griffkraft = 49f, konzentration = 50f, gewicht = 65f,
                muskelUnterarm = 47f, muskelOberarm = 46f, muskelOberschenkel = 51f, muskelWaden = 49f, muskelRumpf = 47f,
                fatKg = 4.0f
            ),
            appearance = CharacterAppearance(0.88f, 0.72f, 0.60f, 0.66f, 0.48f, 0.22f, 0.26f, 0.52f, 0.32f, 0.17f, 0.19f, 0.24f, 0.84f, 0.34f, 0.42f, 0.98f, 0xFF428552)
        )
    )

    fun characterById(id: String): CareerCharacter =
        characters.firstOrNull { it.id == id } ?: characters.first()

    val levels: List<CareerLevelDef> = listOf(
        CareerLevelDef(
            levelNumber = 1,
            routeId = "karriere_l1_spielplatz",
            title = "Spielplatz-Pyramide",
            subtitle = "Lerne Hände & Füße im Klettergerüst",
            locationLabel = "Spielplatz · 6 Jahre",
            lifeStage = LifeStage.CHILD_6,
            environment = EnvironmentTheme.PLAYGROUND_PYRAMID,
            goalMode = LevelGoalMode.PLAYGROUND_TOP,
            hasRope = false,
            hasClippingUI = false,
            completionTitle = "Eltern-Lob!",
            completionMessage = "„Super geklettert! Du hast das ganze Gerüst ganz allein geschafft — Mama und Papa sind riesig stolz auf dich!“"
        ),
        CareerLevelDef(
            levelNumber = 2,
            routeId = "karriere_l2_bucht",
            title = "Griechische Bucht",
            subtitle = "Lange Querung über dem Meer · hoch bis aufs Felsplateau",
            locationLabel = "Mittelmeer · 10 Jahre",
            lifeStage = LifeStage.CHILD_10,
            environment = EnvironmentTheme.MEDITERRANEAN_COVE,
            goalMode = LevelGoalMode.COVE_WATER_JUMP,
            hasRope = false,
            hasClippingUI = false,
            maxWaterFallHeight = 2.4f,
            completionTitle = "Platsch! Perfekter Sprung!",
            completionMessage = "Du stehst stolz ganz oben auf dem Felsplateau, jubelst und springst glücklich ins türkise Meer!"
        ),
        CareerLevelDef(
            levelNumber = 3,
            routeId = "karriere_l3_halle_top",
            title = "Kletterhalle Top-Rope",
            subtitle = "Aufsteigende Schwierigkeit ohne Klippen",
            locationLabel = "Indoor-Halle · 16 Jahre",
            lifeStage = LifeStage.TEEN_16,
            environment = EnvironmentTheme.INDOOR_GYM,
            goalMode = LevelGoalMode.INDOOR_TOPROPE,
            hasRope = true,
            hasClippingUI = false,
            completionTitle = "Top-Rope gemeistert!",
            completionMessage = "Starke Leistung in der Halle! Du bist bereit für dein erstes Vorstieg-Training."
        ),
        CareerLevelDef(
            levelNumber = 4,
            routeId = "karriere_l4_halle_vorstieg",
            title = "Halle Vorstieg",
            subtitle = "Einführung ins Seil-Klippen per Bogenbewegung",
            locationLabel = "Vorstieg Arena · 16 Jahre",
            lifeStage = LifeStage.TEEN_16,
            environment = EnvironmentTheme.INDOOR_LEAD_ARENA,
            goalMode = LevelGoalMode.LEAD_CLIPPING_TUTORIAL,
            hasRope = true,
            hasClippingUI = true,
            showClipTutorialOverlay = true,
            completionTitle = "Vorstieg-Schein geschafft!",
            completionMessage = "Du hast jede Exe sauber im Bogen geklippt. Jetzt wartet der echte Kletterfels draußen!"
        ),
        CareerLevelDef(
            levelNumber = 5,
            routeId = "karriere_l5_fels_pro",
            title = "Outdoor Kletterfels",
            subtitle = "Echter Vorstieg am Fels als Profi",
            locationLabel = "Kalkstein-Wand · Profi",
            lifeStage = LifeStage.ADULT_PRO,
            environment = EnvironmentTheme.OUTDOOR_CRAG,
            goalMode = LevelGoalMode.LEAD_OUTDOOR_PRO,
            hasRope = true,
            hasClippingUI = true,
            completionTitle = "Fels-Gipfel bezwungen!",
            completionMessage = "Großartige Begehung am echten Fels! Deine Karriere als Sportkletter-Profi ist auf dem Höhepunkt."
        )
    )

    fun levelByNumber(num: Int): CareerLevelDef =
        levels.firstOrNull { it.levelNumber == num } ?: levels.first()

    fun levelByRouteId(routeId: String): CareerLevelDef? =
        levels.firstOrNull { it.routeId == routeId }
}
