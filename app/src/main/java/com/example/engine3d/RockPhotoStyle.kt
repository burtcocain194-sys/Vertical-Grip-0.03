package com.example.engine3d

import com.example.R

enum class NatureTreeStyle {
    ALPINE_SPRUCE,
    MEDITERRANEAN_PINE,
    CANYON_JUNIPER,
    DECIDUOUS_BIRCH
}

enum class WaterFeature {
    NONE,
    MOUNTAIN_LAKE,
    WATERFALL_POOL,
    COASTAL_SEA
}

data class CragNatureProfile(
    val highlightBadge: String,
    val treeStyle: NatureTreeStyle,
    val waterFeature: WaterFeature,
    val hasWaterfall: Boolean,
    val skyZenith: Triple<Float, Float, Float>,
    val skyHorizon: Triple<Float, Float, Float>,
    val fogColor: Triple<Float, Float, Float>,
    val groundTint: Triple<Float, Float, Float>
)

data class RockPhotoStyle(
    val primaryResId: Int,
    val secondaryResId: Int,
    val tileScale: Float,
    val bumpStrength: Float,
    val wetBaseHeight: Float,
    val wetness: Float,
    val tintR: Float = 1.0f,
    val tintG: Float = 1.0f,
    val tintB: Float = 1.0f
)

object RockPhotoStyles {

    fun natureForCragId(cragId: String): CragNatureProfile = when (cragId) {
        "suedsektor" -> CragNatureProfile(
            highlightBadge = "Kiefern & Wiese",
            treeStyle = NatureTreeStyle.MEDITERRANEAN_PINE,
            waterFeature = WaterFeature.MOUNTAIN_LAKE,
            hasWaterfall = false,
            skyZenith = Triple(0.14f, 0.44f, 0.84f),
            skyHorizon = Triple(0.86f, 0.92f, 0.97f),
            fogColor = Triple(0.68f, 0.81f, 0.92f),
            groundTint = Triple(0.76f, 0.88f, 0.62f)
        )
        "westwand" -> CragNatureProfile(
            highlightBadge = "Bergsee & Fichten",
            treeStyle = NatureTreeStyle.ALPINE_SPRUCE,
            waterFeature = WaterFeature.MOUNTAIN_LAKE,
            hasWaterfall = false,
            skyZenith = Triple(0.10f, 0.36f, 0.76f),
            skyHorizon = Triple(0.82f, 0.90f, 0.97f),
            fogColor = Triple(0.62f, 0.78f, 0.92f),
            groundTint = Triple(0.68f, 0.84f, 0.60f)
        )
        "mittelpfeiler" -> CragNatureProfile(
            highlightBadge = "Wasserfall & Moos",
            treeStyle = NatureTreeStyle.DECIDUOUS_BIRCH,
            waterFeature = WaterFeature.WATERFALL_POOL,
            hasWaterfall = true,
            skyZenith = Triple(0.13f, 0.42f, 0.80f),
            skyHorizon = Triple(0.84f, 0.91f, 0.95f),
            fogColor = Triple(0.66f, 0.80f, 0.89f),
            groundTint = Triple(0.66f, 0.84f, 0.58f)
        )
        "ostgrotte" -> CragNatureProfile(
            highlightBadge = "Grotte & Wasserfall",
            treeStyle = NatureTreeStyle.ALPINE_SPRUCE,
            waterFeature = WaterFeature.WATERFALL_POOL,
            hasWaterfall = true,
            skyZenith = Triple(0.12f, 0.30f, 0.58f),
            skyHorizon = Triple(0.70f, 0.79f, 0.86f),
            fogColor = Triple(0.55f, 0.67f, 0.78f),
            groundTint = Triple(0.54f, 0.68f, 0.50f)
        )
        "alpengranit" -> CragNatureProfile(
            highlightBadge = "Gletschersee & Wald",
            treeStyle = NatureTreeStyle.ALPINE_SPRUCE,
            waterFeature = WaterFeature.MOUNTAIN_LAKE,
            hasWaterfall = true,
            skyZenith = Triple(0.08f, 0.32f, 0.74f),
            skyHorizon = Triple(0.78f, 0.88f, 0.98f),
            fogColor = Triple(0.62f, 0.78f, 0.94f),
            groundTint = Triple(0.62f, 0.78f, 0.58f)
        )
        "roter_canyon" -> CragNatureProfile(
            highlightBadge = "Canyon & Oase",
            treeStyle = NatureTreeStyle.CANYON_JUNIPER,
            waterFeature = WaterFeature.MOUNTAIN_LAKE,
            hasWaterfall = false,
            skyZenith = Triple(0.16f, 0.44f, 0.84f),
            skyHorizon = Triple(0.94f, 0.84f, 0.72f),
            fogColor = Triple(0.84f, 0.74f, 0.64f),
            groundTint = Triple(0.88f, 0.64f, 0.42f)
        )
        "basaltpfeiler" -> CragNatureProfile(
            highlightBadge = "Hochland-Wasserfall",
            treeStyle = NatureTreeStyle.ALPINE_SPRUCE,
            waterFeature = WaterFeature.WATERFALL_POOL,
            hasWaterfall = true,
            skyZenith = Triple(0.14f, 0.30f, 0.52f),
            skyHorizon = Triple(0.72f, 0.80f, 0.84f),
            fogColor = Triple(0.58f, 0.68f, 0.74f),
            groundTint = Triple(0.56f, 0.72f, 0.48f)
        )
        "gezeitenkarst" -> CragNatureProfile(
            highlightBadge = "Türkise Küste",
            treeStyle = NatureTreeStyle.MEDITERRANEAN_PINE,
            waterFeature = WaterFeature.COASTAL_SEA,
            hasWaterfall = false,
            skyZenith = Triple(0.10f, 0.46f, 0.88f),
            skyHorizon = Triple(0.78f, 0.92f, 0.98f),
            fogColor = Triple(0.62f, 0.82f, 0.94f),
            groundTint = Triple(0.74f, 0.80f, 0.62f)
        )
        "sonnenbogen" -> CragNatureProfile(
            highlightBadge = "Goldbucht & Meer",
            treeStyle = NatureTreeStyle.MEDITERRANEAN_PINE,
            waterFeature = WaterFeature.COASTAL_SEA,
            hasWaterfall = false,
            skyZenith = Triple(0.14f, 0.48f, 0.90f),
            skyHorizon = Triple(0.92f, 0.90f, 0.82f),
            fogColor = Triple(0.76f, 0.84f, 0.90f),
            groundTint = Triple(0.84f, 0.78f, 0.58f)
        )
        "salzgrat" -> CragNatureProfile(
            highlightBadge = "Klippen & Brandung",
            treeStyle = NatureTreeStyle.MEDITERRANEAN_PINE,
            waterFeature = WaterFeature.COASTAL_SEA,
            hasWaterfall = true,
            skyZenith = Triple(0.09f, 0.42f, 0.86f),
            skyHorizon = Triple(0.82f, 0.92f, 0.98f),
            fogColor = Triple(0.64f, 0.82f, 0.94f),
            groundTint = Triple(0.76f, 0.82f, 0.64f)
        )
        else -> CragNatureProfile(
            highlightBadge = "Alpenwald & See",
            treeStyle = NatureTreeStyle.ALPINE_SPRUCE,
            waterFeature = WaterFeature.MOUNTAIN_LAKE,
            hasWaterfall = true,
            skyZenith = Triple(0.11f, 0.38f, 0.78f),
            skyHorizon = Triple(0.84f, 0.92f, 0.98f),
            fogColor = Triple(0.62f, 0.79f, 0.94f),
            groundTint = Triple(0.72f, 0.86f, 0.60f)
        )
    }

    fun forCragId(cragId: String): RockPhotoStyle = when (cragId) {
        "suedsektor" -> RockPhotoStyle(
            primaryResId = R.drawable.rock_photo_sandstone,
            secondaryResId = R.drawable.rock_photo_layered,
            tileScale = 0.24f,
            bumpStrength = 3.8f,
            wetBaseHeight = 0f,
            wetness = 0.03f,
            tintR = 1.04f, tintG = 1.01f, tintB = 0.95f
        )
        "westwand" -> RockPhotoStyle(
            primaryResId = R.drawable.rock_photo_karst_arch,
            secondaryResId = R.drawable.rock_photo_kreta_cream,
            tileScale = 0.22f,
            bumpStrength = 4.2f,
            wetBaseHeight = 0f,
            wetness = 0.05f,
            tintR = 1.03f, tintG = 1.02f, tintB = 1.00f
        )
        "mittelpfeiler" -> RockPhotoStyle(
            primaryResId = R.drawable.rock_photo_layered,
            secondaryResId = R.drawable.rock_photo_sandstone,
            tileScale = 0.23f,
            bumpStrength = 3.9f,
            wetBaseHeight = 0.9f,
            wetness = 0.06f,
            tintR = 1.02f, tintG = 0.98f, tintB = 0.92f
        )
        "ostgrotte" -> RockPhotoStyle(
            primaryResId = R.drawable.rock_photo_coastal_wet,
            secondaryResId = R.drawable.rock_photo_karst_arch,
            tileScale = 0.25f,
            bumpStrength = 4.4f,
            wetBaseHeight = 1.8f,
            wetness = 0.24f,
            tintR = 1.06f, tintG = 1.05f, tintB = 1.02f
        )
        "alpengranit" -> RockPhotoStyle(
            primaryResId = R.drawable.rock_photo_alpine_granite,
            secondaryResId = R.drawable.rock_photo_karst_arch,
            tileScale = 0.24f,
            bumpStrength = 4.3f,
            wetBaseHeight = 0.8f,
            wetness = 0.06f,
            tintR = 1.02f, tintG = 1.03f, tintB = 1.06f
        )
        "roter_canyon" -> RockPhotoStyle(
            primaryResId = R.drawable.rock_photo_red_canyon,
            secondaryResId = R.drawable.rock_photo_sandstone,
            tileScale = 0.22f,
            bumpStrength = 4.2f,
            wetBaseHeight = 0f,
            wetness = 0.02f,
            tintR = 1.06f, tintG = 0.99f, tintB = 0.94f
        )
        "basaltpfeiler" -> RockPhotoStyle(
            primaryResId = R.drawable.rock_photo_basalt_columns,
            secondaryResId = R.drawable.rock_photo_coastal_wet,
            tileScale = 0.24f,
            bumpStrength = 4.5f,
            wetBaseHeight = 1.1f,
            wetness = 0.14f,
            tintR = 1.06f, tintG = 1.07f, tintB = 1.10f
        )
        "gezeitenkarst" -> RockPhotoStyle(
            primaryResId = R.drawable.rock_photo_tidepool_karst,
            secondaryResId = R.drawable.rock_photo_coastal_wet,
            tileScale = 0.22f,
            bumpStrength = 4.4f,
            wetBaseHeight = 2.0f,
            wetness = 0.26f,
            tintR = 1.03f, tintG = 1.03f, tintB = 1.04f
        )
        "sonnenbogen" -> RockPhotoStyle(
            primaryResId = R.drawable.rock_photo_golden_arch,
            secondaryResId = R.drawable.rock_photo_sandstone,
            tileScale = 0.21f,
            bumpStrength = 4.3f,
            wetBaseHeight = 0f,
            wetness = 0.03f,
            tintR = 1.05f, tintG = 1.01f, tintB = 0.94f
        )
        "salzgrat" -> RockPhotoStyle(
            primaryResId = R.drawable.rock_photo_golden_arch,
            secondaryResId = R.drawable.rock_photo_tidepool_karst,
            tileScale = 0.22f,
            bumpStrength = 4.6f,
            wetBaseHeight = 1.6f,
            wetness = 0.16f,
            tintR = 1.04f, tintG = 1.01f, tintB = 0.98f
        )
        else -> RockPhotoStyle(
            primaryResId = R.drawable.rock_photo_sandstone,
            secondaryResId = R.drawable.rock_photo_kreta_cream,
            tileScale = 0.23f,
            bumpStrength = 4.0f,
            wetBaseHeight = 0f,
            wetness = 0.04f
        )
    }

    fun forRouteId(routeId: String): RockPhotoStyle = when {
        routeId.startsWith("sp_") -> forCragId("suedsektor")
        routeId.startsWith("kk_") -> forCragId("westwand")
        routeId.startsWith("er_") -> forCragId("mittelpfeiler")
        routeId.startsWith("ad_") -> forCragId("ostgrotte")
        routeId.startsWith("ag_") -> forCragId("alpengranit")
        routeId.startsWith("rc_") -> forCragId("roter_canyon")
        routeId.startsWith("bp_") -> forCragId("basaltpfeiler")
        routeId.startsWith("gk_") -> forCragId("gezeitenkarst")
        routeId.startsWith("sb_") -> forCragId("sonnenbogen")
        routeId.startsWith("sg_") -> forCragId("salzgrat")
        else -> forCragId("suedsektor")
    }

    val allResIds: List<Int> = listOf(
        R.drawable.rock_photo_sandstone,
        R.drawable.rock_photo_layered,
        R.drawable.rock_photo_coastal_wet,
        R.drawable.rock_photo_kreta_cream,
        R.drawable.rock_photo_karst_arch,
        R.drawable.rock_photo_alpine_granite,
        R.drawable.rock_photo_red_canyon,
        R.drawable.rock_photo_basalt_columns,
        R.drawable.rock_photo_tidepool_karst,
        R.drawable.rock_photo_golden_arch
    )
}
