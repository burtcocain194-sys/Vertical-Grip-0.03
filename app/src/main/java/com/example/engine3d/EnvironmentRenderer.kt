package com.example.engine3d

import android.opengl.GLES30
import com.example.model.EnvironmentTheme
import kotlin.math.sin

/**
 * Pure outdoor nature scenery renderer tailored to each of the 10 climbing crags:
 * - Multi-layered realistic trees with bark trunks, angled branches & lush canopy foliage texture
 * - Animated waterfalls with cascading mist/foam plumes
 * - Reflective shimmering alpine lakes & turquoise coastal seas with surf foam & shoreline boulders
 * - Reeds, wildflowers, trail stones & resting crash pad / coiled rope at the crag base
 */
object EnvironmentRenderer {

    fun clearColorFor(theme: EnvironmentTheme, cragId: String = "suedsektor") {
        val nature = RockPhotoStyles.natureForCragId(cragId)
        GLES30.glClearColor(nature.skyZenith.first, nature.skyZenith.second, nature.skyZenith.third, 1f)
    }

    fun isIndoor(theme: EnvironmentTheme): Boolean = false

    fun renderBackdrop(
        theme: EnvironmentTheme,
        elapsedMs: Long,
        worldWidth: Float,
        worldHeight: Float,
        drawBox: (pos: Vec3, sx: Float, sy: Float, sz: Float, r: Float, g: Float, b: Float, rough: Float) -> Unit,
        drawSphere: (pos: Vec3, radius: Float, r: Float, g: Float, b: Float, rough: Float) -> Unit,
        drawCyl: (a: Vec3, b: Vec3, radius: Float, r: Float, g: Float, blue: Float, rough: Float) -> Unit,
        drawMountains: () -> Unit,
        drawRockCliff: () -> Unit,
        drawPine: (pos: Vec3, scale: Float) -> Unit = { _, _ -> },
        drawCloud: (pos: Vec3, scale: Float) -> Unit = { _, _ -> },
        drawTriangulatedWall: (w: Float, h: Float, isLeadArena: Boolean) -> Unit = { _, _, _ -> },
        drawEllipsoid: (pos: Vec3, rx: Float, ry: Float, rz: Float, r: Float, g: Float, b: Float, rough: Float) -> Unit = { _, _, _, _, _, _, _, _ -> },
        drawCone: (pos: Vec3, rad: Float, height: Float, r: Float, g: Float, b: Float, rough: Float) -> Unit = { _, _, _, _, _, _, _ -> },
        textures: ProceduralTextureSet? = null,
        groundTexId: Int = 0,
        plantsTexId: Int = 0,
        bindWorldTex: (Int, Float, Float) -> Unit = { _, _, _ -> },
        bindNoTex: () -> Unit = {},
        cragId: String = "suedsektor",
        setMaterialMode: (Float) -> Unit = {}
    ) {
        val cx = worldWidth * 0.5f
        val nature = RockPhotoStyles.natureForCragId(cragId)
        val tSec = elapsedMs * 0.001f

        // 1. Multi-layered distant mountain ranges
        drawMountains()

        // 2. Ground meadow / canyon floor / coastal terrace
        val gTex = if (groundTexId != 0) groundTexId else textures?.parkGrass ?: 0
        val pTex = if (plantsTexId != 0) plantsTexId else textures?.parkGrass ?: 0
        val trailTex = if (groundTexId != 0) groundTexId else textures?.outdoorGround ?: 0

        val gr = nature.groundTint.first
        val gg = nature.groundTint.second
        val gb = nature.groundTint.third
        if (gTex != 0) bindWorldTex(gTex, 0.36f, 0.86f)
        drawBox(Vec3(cx, -0.44f, 0.8f), 64f, 0.42f, 42f, gr, gg, gb, 0.96f)
        if (trailTex != 0) bindWorldTex(trailTex, 0.52f, 0.78f)
        drawBox(Vec3(cx, -0.20f, 1.35f), worldWidth + 6.4f, 0.16f, 3.8f, 0.94f, 0.84f, 0.68f, 0.98f)

        // 3. Rolling hills & summit rim turf caps with rich foliage canopy texture
        if (pTex != 0) bindWorldTex(pTex, 0.34f, 0.88f)
        drawEllipsoid(Vec3(-9.5f, -0.45f, -5.2f), 9.6f, 2.65f, 6.2f, gr * 0.92f, gg * 0.98f, gb * 0.90f, 0.96f)
        drawEllipsoid(Vec3(worldWidth + 9.2f, -0.40f, -5.6f), 10.2f, 2.95f, 6.6f, gr * 0.88f, gg * 0.96f, gb * 0.88f, 0.96f)
        val topY = worldHeight + 0.40f
        for (frac in floatArrayOf(0.14f, 0.38f, 0.62f, 0.86f)) {
            drawEllipsoid(Vec3(worldWidth * frac, topY, -0.40f), 2.8f, 0.48f, 1.05f, gr * 0.95f, gg * 1.04f, gb * 0.90f, 0.96f)
        }

        // 4. Photorealistic multi-layered trees (bark trunks, angled boughs & textured crowns!)
        renderRealisticForest(
            worldWidth = worldWidth,
            topY = topY,
            style = nature.treeStyle,
            foliageTex = pTex,
            woodTex = textures?.woodGrain ?: 0,
            bindWorldTex = bindWorldTex,
            bindNoTex = bindNoTex,
            drawCyl = drawCyl,
            drawEllipsoid = drawEllipsoid,
            drawPine = drawPine
        )

        // 5. Lush lakeside bushes, ferns & reeds
        if (pTex != 0) bindWorldTex(pTex, 0.72f, 0.92f)
        val bushSpots = listOf(
            Triple(-1.55f, 0.08f, 1.85f),
            Triple(-3.45f, 0.10f, 0.65f),
            Triple(worldWidth + 1.45f, 0.08f, 1.75f),
            Triple(worldWidth + 3.25f, 0.12f, 0.55f),
            Triple(worldWidth * 0.25f, 0.04f, 2.65f),
            Triple(worldWidth * 0.75f, 0.04f, 2.55f)
        )
        for ((bx, by, bz) in bushSpots) {
            drawEllipsoid(Vec3(bx, by, bz), 0.58f, 0.36f, 0.48f, 0.68f, 0.86f, 0.62f, 0.94f)
            drawEllipsoid(Vec3(bx + 0.30f, by + 0.16f, bz + 0.08f), 0.38f, 0.26f, 0.32f, 0.82f, 0.96f, 0.72f, 0.92f)
        }
        bindNoTex()

        // 6. Water Features: Animated Waterfall + Mist + Reflective Lake / Coastal Sea!
        when (nature.waterFeature) {
            WaterFeature.COASTAL_SEA -> {
                val shimmer = sin(tSec * 2.4f) * 0.04f
                setMaterialMode(4f)
                drawBox(Vec3(cx, -0.14f, 8.8f), 74f, 0.16f, 18f, 0.04f, 0.40f + shimmer, 0.62f + shimmer, 0.08f)
                setMaterialMode(0f)
                // Gentle lapping sea foam ribbon along shoreline
                drawBox(Vec3(cx, -0.05f, 3.05f + sin(tSec * 1.9f) * 0.22f), worldWidth + 18f, 0.04f, 0.68f, 0.90f, 0.96f, 0.99f, 0.62f)
                drawBox(Vec3(cx, -0.04f, 3.95f + sin(tSec * 1.5f + 1.2f) * 0.18f), worldWidth + 12f, 0.03f, 0.38f, 0.82f, 0.94f, 0.98f, 0.56f)
            }
            WaterFeature.MOUNTAIN_LAKE, WaterFeature.WATERFALL_POOL -> {
                val shimmer = sin(tSec * 1.8f) * 0.03f
                setMaterialMode(4f)
                drawEllipsoid(Vec3(-5.8f, -0.16f, 3.8f), 5.6f, 0.10f, 3.8f, 0.08f, 0.44f + shimmer, 0.62f + shimmer, 0.08f)
                drawEllipsoid(Vec3(worldWidth + 5.6f, -0.16f, 3.4f), 6.2f, 0.10f, 4.2f, 0.07f, 0.42f + shimmer, 0.60f + shimmer, 0.08f)
                setMaterialMode(0f)
                // Shoreline reeds
                for (rx in listOf(-3.1f, -3.5f, -4.2f, worldWidth + 2.9f, worldWidth + 3.4f)) {
                    drawCyl(Vec3(rx, -0.14f, 2.3f), Vec3(rx + sin(tSec + rx) * 0.04f, 0.72f, 2.32f), 0.022f, 0.38f, 0.54f, 0.28f, 0.88f)
                }
            }
            WaterFeature.NONE -> Unit
        }

        if (nature.hasWaterfall) {
            renderWaterfall(
                posX = worldWidth + 3.4f,
                topY = worldHeight + 0.55f,
                tSec = tSec,
                drawBox = drawBox,
                drawSphere = drawSphere,
                drawEllipsoid = drawEllipsoid,
                setMaterialMode = setMaterialMode
            )
        }

        // 7. Mossy boulders, crash pad, coiled rope, wildflowers & resting log
        textures?.let { bindWorldTex(it.rockDetail, 0.55f, 0.58f) }
        drawEllipsoid(Vec3(-2.05f, 0.22f, 1.15f), 1.05f, 0.66f, 0.78f, 0.47f, 0.45f, 0.41f, 0.96f)
        drawEllipsoid(Vec3(worldWidth + 1.85f, 0.24f, 0.98f), 1.18f, 0.74f, 0.85f, 0.45f, 0.43f, 0.39f, 0.96f)

        textures?.let { bindWorldTex(it.hallMat, 0.72f, 0.52f) }
        drawBox(Vec3(cx, -0.02f, 1.18f), 2.35f, 0.20f, 1.42f, 0.20f, 0.28f, 0.34f, 0.92f)
        bindNoTex()
        drawBox(Vec3(cx, 0.085f, 1.18f), 0.04f, 0.02f, 1.40f, 0.94f, 0.62f, 0.18f, 0.85f)

        // Small backpack, coiled rope & wildflower clusters
        drawEllipsoid(Vec3(cx + 1.68f, 0.16f, 1.16f), 0.20f, 0.26f, 0.15f, 0.78f, 0.29f, 0.18f, 0.88f)
        drawEllipsoid(Vec3(cx + 1.34f, -0.03f, 1.30f), 0.17f, 0.06f, 0.16f, 0.94f, 0.56f, 0.22f, 0.82f)
        for ((fx, fz, col) in listOf(
            Triple(-1.62f, 2.25f, Triple(0.98f, 0.82f, 0.22f)),
            Triple(-2.45f, 2.55f, Triple(0.97f, 0.96f, 0.92f)),
            Triple(cx + 2.12f, 2.15f, Triple(0.36f, 0.62f, 0.96f)),
            Triple(worldWidth + 1.52f, 2.32f, Triple(0.98f, 0.76f, 0.22f)),
            Triple(cx - 2.30f, 2.40f, Triple(0.96f, 0.54f, 0.62f))
        )) {
            drawSphere(Vec3(fx, 0.10f, fz), 0.056f, col.first, col.second, col.third, 0.82f)
        }

        // 8. Hero cliff wall (rendered with seamless anti-tiled shader!)
        drawRockCliff()
        bindNoTex()
    }

    private fun renderRealisticForest(
        worldWidth: Float,
        topY: Float,
        style: NatureTreeStyle,
        foliageTex: Int,
        woodTex: Int,
        bindWorldTex: (Int, Float, Float) -> Unit,
        bindNoTex: () -> Unit,
        drawCyl: (Vec3, Vec3, Float, Float, Float, Float, Float) -> Unit,
        drawEllipsoid: (Vec3, Float, Float, Float, Float, Float, Float, Float) -> Unit,
        drawPine: (Vec3, Float) -> Unit
    ) {
        val spots = listOf(
            Triple(-2.6f, -0.18f, -1.8f) to 1.68f,
            Triple(-4.8f, -0.16f, -3.2f) to 2.18f,
            Triple(-7.4f, -0.04f, -4.1f) to 2.42f,
            Triple(worldWidth + 2.4f, -0.18f, -1.9f) to 1.76f,
            Triple(worldWidth + 4.7f, -0.16f, -3.1f) to 2.24f,
            Triple(worldWidth + 7.5f, -0.02f, -4.2f) to 2.46f,
            Triple(worldWidth * 0.18f, topY + 0.06f, -0.95f) to 1.08f,
            Triple(worldWidth * 0.82f, topY + 0.06f, -0.95f) to 1.14f
        )

        val trunkCol = when (style) {
            NatureTreeStyle.DECIDUOUS_BIRCH -> Triple(0.84f, 0.82f, 0.78f)
            NatureTreeStyle.CANYON_JUNIPER -> Triple(0.46f, 0.34f, 0.24f)
            else -> Triple(0.36f, 0.25f, 0.18f)
        }
        val leafTint = when (style) {
            NatureTreeStyle.ALPINE_SPRUCE -> Triple(0.46f, 0.68f, 0.44f)
            NatureTreeStyle.MEDITERRANEAN_PINE -> Triple(0.56f, 0.74f, 0.44f)
            NatureTreeStyle.CANYON_JUNIPER -> Triple(0.58f, 0.66f, 0.38f)
            NatureTreeStyle.DECIDUOUS_BIRCH -> Triple(0.70f, 0.86f, 0.46f)
        }

        for ((pos, sc) in spots) {
            val base = Vec3(pos.first, pos.second, pos.third)
            if (woodTex != 0) bindWorldTex(woodTex, 0.90f, 0.72f)
            val trunkTop = base + Vec3(0.06f * sc, 2.35f * sc, -0.04f * sc)
            drawCyl(base, trunkTop, 0.16f * sc, trunkCol.first, trunkCol.second, trunkCol.third, 0.96f)
            // Angled organic limbs branching out from upper trunk
            drawCyl(base + Vec3(0f, 1.35f * sc, 0f), base + Vec3(-0.78f * sc, 2.08f * sc, 0.22f * sc), 0.065f * sc, trunkCol.first * 0.92f, trunkCol.second * 0.92f, trunkCol.third * 0.92f, 0.96f)
            drawCyl(base + Vec3(0f, 1.50f * sc, 0f), base + Vec3( 0.82f * sc, 2.22f * sc, -0.18f * sc), 0.062f * sc, trunkCol.first * 0.92f, trunkCol.second * 0.92f, trunkCol.third * 0.92f, 0.96f)

            // Multi-cluster lush textured foliage crown (never bare cones!)
            if (foliageTex != 0) bindWorldTex(foliageTex, 0.65f, 0.94f)
            val lr = leafTint.first; val lg = leafTint.second; val lb = leafTint.third
            if (style == NatureTreeStyle.ALPINE_SPRUCE) {
                drawEllipsoid(base + Vec3(0f, 1.85f * sc, 0f), 1.28f * sc, 0.62f * sc, 1.22f * sc, lr * 0.78f, lg * 0.82f, lb * 0.78f, 0.94f)
                drawEllipsoid(base + Vec3(-0.22f * sc, 2.48f * sc, 0.12f * sc), 1.02f * sc, 0.64f * sc, 0.96f * sc, lr * 0.92f, lg * 0.96f, lb * 0.90f, 0.92f)
                drawEllipsoid(base + Vec3(0.18f * sc, 3.05f * sc, -0.06f * sc), 0.74f * sc, 0.66f * sc, 0.72f * sc, lr * 1.08f, lg * 1.08f, lb * 1.02f, 0.90f)
                drawEllipsoid(base + Vec3(0.02f * sc, 3.60f * sc, 0.0f), 0.42f * sc, 0.56f * sc, 0.40f * sc, lr * 1.18f, lg * 1.18f, lb * 1.08f, 0.88f)
            } else {
                drawEllipsoid(base + Vec3(-0.68f * sc, 2.28f * sc, 0.22f * sc), 0.92f * sc, 0.72f * sc, 0.88f * sc, lr * 0.86f, lg * 0.90f, lb * 0.84f, 0.94f)
                drawEllipsoid(base + Vec3( 0.74f * sc, 2.38f * sc, -0.14f * sc), 0.96f * sc, 0.76f * sc, 0.90f * sc, lr * 0.94f, lg * 0.98f, lb * 0.88f, 0.92f)
                drawEllipsoid(base + Vec3( 0.04f * sc, 2.86f * sc, 0.06f * sc), 1.16f * sc, 0.88f * sc, 1.08f * sc, lr * 1.08f, lg * 1.10f, lb * 1.00f, 0.90f)
            }
        }
        bindNoTex()
    }

    private fun renderWaterfall(
        posX: Float,
        topY: Float,
        tSec: Float,
        drawBox: (Vec3, Float, Float, Float, Float, Float, Float, Float) -> Unit,
        drawSphere: (Vec3, Float, Float, Float, Float, Float) -> Unit,
        drawEllipsoid: (Vec3, Float, Float, Float, Float, Float, Float, Float) -> Unit,
        setMaterialMode: (Float) -> Unit
    ) {
        // Vertical cascading water ribbon
        setMaterialMode(4f)
        drawBox(Vec3(posX, topY * 0.48f, -0.35f), 1.35f, topY + 0.4f, 0.24f, 0.36f, 0.72f, 0.92f, 0.10f)
        setMaterialMode(0f)
        // Animated falling whitewater streaks
        for (i in 0..4) {
            val frac = ((tSec * 0.85f + i * 0.20f) % 1.0f)
            val y = topY * (1f - frac)
            val xOff = sin(i * 2.1f) * 0.42f
            drawBox(Vec3(posX + xOff, y, -0.18f), 0.24f, 1.25f, 0.12f, 0.88f, 0.95f, 0.99f, 0.40f)
        }
        // Billowing foam & mist pool at the waterfall base
        val pulse = 1.0f + sin(tSec * 3.1f) * 0.12f
        drawEllipsoid(Vec3(posX, 0.16f, 0.20f), 1.55f * pulse, 0.48f, 1.15f, 0.88f, 0.94f, 0.98f, 0.85f)
        drawSphere(Vec3(posX - 0.55f, 0.38f + sin(tSec * 2.7f) * 0.08f, 0.35f), 0.42f, 0.92f, 0.96f, 0.99f, 0.90f)
        drawSphere(Vec3(posX + 0.48f, 0.42f + sin(tSec * 2.2f + 1f) * 0.09f, 0.28f), 0.46f, 0.90f, 0.95f, 0.99f, 0.90f)
    }
}
