package com.example.engine3d

import com.example.model.CharacterAppearance
import com.example.model.GlassesStyle
import com.example.model.HairStyle
import com.example.model.LifeStage
import com.example.model.PantsStyle
import com.example.model.TopStyle
import kotlin.math.sin

/**
 * Shared GL mesh bundle holding the cohesive sculpted character kit for any renderer.
 * Built once per GL context and reused across every frame with zero per-frame allocations.
 */
internal class CharacterMeshSet {
    var head: GlMesh? = null; private set
    var hair: GlMesh? = null; private set
    var beard: GlMesh? = null; private set
    var helmet: GlMesh? = null; private set
    var torso: GlMesh? = null; private set
    var pelvisGlutes: GlMesh? = null; private set
    var shoulderGirdle: GlMesh? = null; private set
    var upperArm: GlMesh? = null; private set
    var forearm: GlMesh? = null; private set
    var thigh: GlMesh? = null; private set
    var calf: GlMesh? = null; private set
    var hand: GlMesh? = null; private set
    var handLeft: GlMesh? = null; private set
    var handRight: GlMesh? = null; private set
    var clipHandLeft: GlMesh? = null; private set
    var clipHandRight: GlMesh? = null; private set
    var jointCap: GlMesh? = null; private set
    var bootUpper: GlMesh? = null; private set
    var bootSole: GlMesh? = null; private set
    var gearLoopL: GlMesh? = null; private set
    var gearLoopR: GlMesh? = null; private set

    fun init() {
        release()
        head = GlMesh(CharacterMeshBuilders.buildSculptedHeadMesh())
        hair = GlMesh(CharacterMeshBuilders.buildHairMesh())
        beard = GlMesh(CharacterMeshBuilders.buildBeardMesh())
        helmet = GlMesh(CharacterMeshBuilders.buildHelmetMesh())
        torso = GlMesh(CharacterMeshBuilders.buildTorsoMesh())
        pelvisGlutes = GlMesh(CharacterMeshBuilders.buildPelvisGlutesMesh())
        shoulderGirdle = GlMesh(CharacterMeshBuilders.buildShoulderGirdleMesh())
        upperArm = GlMesh(CharacterMeshBuilders.buildSculptedLimb(0.062f, 0.056f, 0.050f, midT = 0.42f))
        forearm = GlMesh(CharacterMeshBuilders.buildSculptedLimb(0.052f, 0.046f, 0.036f, midT = 0.34f))
        thigh = GlMesh(CharacterMeshBuilders.buildSculptedLimb(0.092f, 0.084f, 0.068f, midT = 0.44f))
        calf = GlMesh(CharacterMeshBuilders.buildSculptedLimb(0.068f, 0.064f, 0.046f, midT = 0.36f))
        handLeft = GlMesh(CharacterMeshBuilders.buildHandMesh(isLeft = true))
        handRight = GlMesh(CharacterMeshBuilders.buildHandMesh(isLeft = false))
        hand = handRight
        clipHandLeft = GlMesh(CharacterMeshBuilders.buildClipHandMesh(isLeft = true))
        clipHandRight = GlMesh(CharacterMeshBuilders.buildClipHandMesh(isLeft = false))
        jointCap = GlMesh(CharacterMeshBuilders.buildJointCapMesh())
        bootUpper = GlMesh(CharacterMeshBuilders.buildBootUpperMesh())
        bootSole = GlMesh(CharacterMeshBuilders.buildBootSoleMesh())
        gearLoopL = GlMesh(CharacterMeshBuilders.buildGearLoopMesh(-1f))
        gearLoopR = GlMesh(CharacterMeshBuilders.buildGearLoopMesh(1f))
    }

    fun release() {
        head?.release(); head = null
        hair?.release(); hair = null
        beard?.release(); beard = null
        helmet?.release(); helmet = null
        torso?.release(); torso = null
        pelvisGlutes?.release(); pelvisGlutes = null
        shoulderGirdle?.release(); shoulderGirdle = null
        upperArm?.release(); upperArm = null
        forearm?.release(); forearm = null
        thigh?.release(); thigh = null
        calf?.release(); calf = null
        handLeft?.release(); handLeft = null
        handRight?.release(); handRight = null
        hand = null
        clipHandLeft?.release(); clipHandLeft = null
        clipHandRight?.release(); clipHandRight = null
        jointCap?.release(); jointCap = null
        bootUpper?.release(); bootUpper = null
        bootSole?.release(); bootSole = null
        gearLoopL?.release(); gearLoopL = null
        gearLoopR?.release(); gearLoopR = null
    }
}

/**
 * Lifelike character renderer for Julia, Sunny, Johnny & Gary:
 * - Sculpted human faces with sclera, colored iris, pupil, eyelid line, shaped nose, lips & warm cheeks
 * - Character-specific traits: Sunny's freckles & large thin glasses; Johnny's sunglasses & tan skin;
 *   Gary's subtle Neanderthal-like brow ridge, dark-blonde goatee, thin glasses & broad shoulders
 * - Spring-damper dynamic hair physics for Julia's curly brown locks, Sunny's long blonde chain,
 *   and Gary's man bun + loose nape/temple strands
 * - Exact outfits, harnesses, and Gary's blue shoes with white emblem, black sole & neon-orange heel loop
 */
internal object LowPolyCharacterRenderer {

    data class OutfitPalette(
        val skinR: Float, val skinG: Float, val skinB: Float,
        val hairR: Float, val hairG: Float, val hairB: Float,
        val shirtR: Float, val shirtG: Float, val shirtB: Float,
        val sleeveR: Float, val sleeveG: Float, val sleeveB: Float,
        val pantR: Float, val pantG: Float, val pantB: Float,
        val shoeR: Float, val shoeG: Float, val shoeB: Float,
        val harnessR: Float, val harnessG: Float, val harnessB: Float,
        val harnessAccentR: Float, val harnessAccentG: Float, val harnessAccentB: Float,
        val irisR: Float, val irisG: Float, val irisB: Float,
        val isProStage: Boolean,
        val isChildStage: Boolean,
        val hasLongPants: Boolean,
        val hasWaistBelt: Boolean,
        val isSwimwear: Boolean,
        val wearsHarness: Boolean,
        val wearsHelmet: Boolean,
        val hasBeard: Boolean,
        val hasFreckles: Boolean,
        val hasBrowRidge: Boolean,
        val hairStyle: HairStyle,
        val glassesStyle: GlassesStyle,
        val topStyle: TopStyle,
        val pantsStyle: PantsStyle,
        val shoeHasWhiteEmblem: Boolean,
        val shoeHasNeonOrangeLoop: Boolean,
        val shoulderWidthFactor: Float,
        val hipWidthFactor: Float
    )

    fun resolvePalette(
        characterId: String?,
        appearance: CharacterAppearance?,
        stage: LifeStage?,
        fallbackHasHarness: Boolean = true
    ): OutfitPalette {
        val a = appearance
        val skinR = a?.skinR ?: 0.85f
        val skinG = a?.skinG ?: 0.68f
        val skinB = a?.skinB ?: 0.54f
        val hairR = a?.hairR ?: 0.25f
        val hairG = a?.hairG ?: 0.17f
        val hairB = a?.hairB ?: 0.11f
        val shirtR = a?.shirtR ?: 0.48f
        val shirtG = a?.shirtG ?: 0.11f
        val shirtB = a?.shirtB ?: 0.18f
        val pantR = a?.pantsR ?: 0.22f
        val pantG = a?.pantsG ?: 0.24f
        val pantB = a?.pantsB ?: 0.28f
        val shoeR = a?.shoeR ?: 0.18f
        val shoeG = a?.shoeG ?: 0.42f
        val shoeB = a?.shoeB ?: 0.78f
        val topStyle = a?.topStyle ?: TopStyle.TSHIRT
        // Tank top exposes shoulders/arms as skin
        val sleeveR = if (topStyle == TopStyle.RIBBED_TANK) skinR else shirtR
        val sleeveG = if (topStyle == TopStyle.RIBBED_TANK) skinG else shirtG
        val sleeveB = if (topStyle == TopStyle.RIBBED_TANK) skinB else shirtB

        return OutfitPalette(
            skinR = skinR, skinG = skinG, skinB = skinB,
            hairR = hairR, hairG = hairG, hairB = hairB,
            shirtR = shirtR, shirtG = shirtG, shirtB = shirtB,
            sleeveR = sleeveR, sleeveG = sleeveG, sleeveB = sleeveB,
            pantR = pantR, pantG = pantG, pantB = pantB,
            shoeR = shoeR, shoeG = shoeG, shoeB = shoeB,
            harnessR = a?.harnessR ?: 0.14f,
            harnessG = a?.harnessG ?: 0.15f,
            harnessB = a?.harnessB ?: 0.18f,
            harnessAccentR = a?.harnessAccentR ?: 0.92f,
            harnessAccentG = a?.harnessAccentG ?: 0.76f,
            harnessAccentB = a?.harnessAccentB ?: 0.18f,
            irisR = a?.irisR ?: 0.28f,
            irisG = a?.irisG ?: 0.42f,
            irisB = a?.irisB ?: 0.56f,
            isProStage = false,
            isChildStage = false,
            hasLongPants = true,
            hasWaistBelt = true,
            isSwimwear = false,
            wearsHarness = fallbackHasHarness,
            wearsHelmet = false,
            hasBeard = a?.hasGoatee == true,
            hasFreckles = a?.hasFreckles == true,
            hasBrowRidge = a?.hasBrowRidge == true,
            hairStyle = a?.hairStyle ?: HairStyle.SHORT_BLACK,
            glassesStyle = a?.glassesStyle ?: GlassesStyle.NONE,
            topStyle = topStyle,
            pantsStyle = a?.pantsStyle ?: PantsStyle.LOOSE_CASUAL_PANTS,
            shoeHasWhiteEmblem = a?.shoeHasWhiteEmblem == true,
            shoeHasNeonOrangeLoop = a?.shoeHasNeonOrangeLoop == true,
            shoulderWidthFactor = a?.shoulderWidthFactor ?: 1.0f,
            hipWidthFactor = a?.hipWidthFactor ?: 1.0f
        )
    }

    /**
     * Renders the lifelike human head, sculpted face features, glasses/sunglasses,
     * freckles/brow ridge/goatee, and spring-damper animated hair!
     */
    fun drawDetailedHead(
        meshes: CharacterMeshSet,
        headPos: Vec3,
        headMult: Float,
        faceSignZ: Float,
        palette: OutfitPalette,
        drawMesh: (GlMesh, Vec3, Float, Float, Float, Float, Float, Float, Float, Float) -> Unit,
        drawBox: (Vec3, Float, Float, Float, Float, Float, Float, Float) -> Unit,
        drawCyl: (Vec3, Vec3, Float, Float, Float, Float, Float) -> Unit,
        drawEllipsoid: (Vec3, Float, Float, Float, Float, Float, Float, Float) -> Unit = { p, rx, ry, rz, r, g, b, rough ->
            drawBox(p, rx * 2f, ry * 2f, rz * 2f, r, g, b, rough)
        },
        hairSwayX: Float = 0f,
        hairSwayY: Float = 0f,
        hairBounce: Float = 0f,
        elapsedSec: Float = 0f
    ) {
        val m = headMult
        val rotY = if (faceSignZ < 0f) 180f else 0f
        val sR = palette.skinR; val sG = palette.skinG; val sB = palette.skinB
        val hR = palette.hairR; val hG = palette.hairG; val hB = palette.hairB

        // 1. Unified sculpted head loft (jaw, chin, cheeks, brow, crown, ears)
        meshes.head?.let {
            drawMesh(it, headPos, m, m, m, rotY, sR, sG, sB, 0.62f)
        }

        val fz = 0.097f * m * faceSignZ
        val backZ = -faceSignZ

        // 2. Gary's subtle curved Neanderthal-like brow ridge (dezent ausgeprägt)
        if (palette.hasBrowRidge) {
            drawEllipsoid(
                headPos + Vec3(0f, 0.044f * m, fz * 0.98f),
                0.068f * m, 0.015f * m, 0.024f * m,
                sR * 0.95f, sG * 0.93f, sB * 0.92f, 0.66f
            )
        }

        // 3. Natural warm cheek blush + Sunny's freckles
        for (side in listOf(-1f, 1f)) {
            drawEllipsoid(
                headPos + Vec3(side * 0.052f * m, -0.018f * m, 0.088f * m * faceSignZ),
                0.022f * m, 0.014f * m, 0.010f * m,
                (sR * 1.04f).coerceAtMost(1f), sG * 0.80f, sB * 0.76f, 0.72f
            )
            if (palette.hasFreckles) {
                val fColR = sR * 0.68f; val fColG = sG * 0.52f; val fColB = sB * 0.40f
                for ((ox, oy) in listOf(0.036f to -0.008f, 0.046f to -0.015f, 0.058f to -0.006f, 0.042f to -0.022f)) {
                    drawEllipsoid(
                        headPos + Vec3(side * ox * m, oy * m, 0.098f * m * faceSignZ),
                        0.0038f * m, 0.0032f * m, 0.003f * m,
                        fColR, fColG, fColB, 0.82f
                    )
                }
            }
        }
        if (palette.hasFreckles) {
            drawEllipsoid(headPos + Vec3(0f, -0.004f * m, 0.112f * m * faceSignZ), 0.0038f * m, 0.0030f * m, 0.003f * m, sR * 0.68f, sG * 0.52f, sB * 0.40f, 0.82f)
        }

        // 4. Sculpted human nose bridge & tip
        drawEllipsoid(
            headPos + Vec3(0f, -0.002f * m, 0.106f * m * faceSignZ),
            0.013f * m, 0.022f * m, 0.018f * m,
            sR * 0.96f, sG * 0.94f, sB * 0.92f, 0.60f
        )
        drawEllipsoid(
            headPos + Vec3(0f, -0.018f * m, 0.114f * m * faceSignZ),
            0.016f * m, 0.010f * m, 0.014f * m,
            (sR * 1.02f).coerceAtMost(1f), sG * 0.88f, sB * 0.84f, 0.62f
        )

        // 5. Realistic eyes (sclera, colored iris, dark pupil, soft eyelid/lash line & arched brows)
        for (side in listOf(-1f, 1f)) {
            val ex = side * 0.036f * m
            // Soft shaped eyebrows
            drawEllipsoid(
                headPos + Vec3(ex, 0.036f * m, fz * 1.01f),
                0.020f * m, 0.0052f * m, 0.008f * m,
                hR * 0.78f, hG * 0.76f, hB * 0.74f, 0.88f
            )
            // Eye sclera (off-white curved almond shape)
            drawEllipsoid(
                headPos + Vec3(ex, 0.014f * m, fz),
                0.0155f * m, 0.0105f * m, 0.0065f * m,
                0.96f, 0.95f, 0.94f, 0.25f
            )
            // Colored iris
            drawEllipsoid(
                headPos + Vec3(ex, 0.014f * m, fz + 0.0045f * m * faceSignZ),
                0.0085f * m, 0.0085f * m, 0.0038f * m,
                palette.irisR, palette.irisG, palette.irisB, 0.18f
            )
            // Crisp pupil + catchlight sparkle
            drawEllipsoid(
                headPos + Vec3(ex, 0.014f * m, fz + 0.0068f * m * faceSignZ),
                0.0046f * m, 0.0046f * m, 0.0025f * m,
                0.06f, 0.06f, 0.08f, 0.12f
            )
            drawEllipsoid(
                headPos + Vec3(ex + 0.003f * m, 0.017f * m, fz + 0.0085f * m * faceSignZ),
                0.0018f * m, 0.0018f * m, 0.0015f * m,
                0.99f, 0.99f, 0.99f, 0.10f
            )
            // Upper lash/eyelid line
            drawBox(
                headPos + Vec3(ex, 0.023f * m, fz + 0.004f * m * faceSignZ),
                0.030f * m, 0.004f * m, 0.006f * m,
                0.14f, 0.11f, 0.10f, 0.78f
            )
        }

        // 6. Natural sculpted upper & lower lips
        val lipR = (sR * 0.78f + 0.12f).coerceAtMost(0.95f)
        val lipG = sG * 0.56f
        val lipB = sB * 0.55f
        drawEllipsoid(headPos + Vec3(0f, -0.048f * m, 0.095f * m * faceSignZ), 0.023f * m, 0.0055f * m, 0.009f * m, lipR * 0.92f, lipG * 0.90f, lipB * 0.90f, 0.45f)
        drawEllipsoid(headPos + Vec3(0f, -0.056f * m, 0.093f * m * faceSignZ), 0.020f * m, 0.0065f * m, 0.009f * m, lipR, lipG, lipB, 0.40f)

        // 7. Gary's dark-blonde goatee (Ziegenbart)
        if (palette.hasBeard) {
            drawEllipsoid(headPos + Vec3(0f, -0.074f * m, 0.076f * m * faceSignZ), 0.026f * m, 0.028f * m, 0.020f * m, hR * 0.90f, hG * 0.88f, hB * 0.84f, 0.92f)
            drawEllipsoid(headPos + Vec3(0f, -0.037f * m, 0.092f * m * faceSignZ), 0.026f * m, 0.007f * m, 0.010f * m, hR * 0.88f, hG * 0.86f, hB * 0.82f, 0.92f)
        }

        // 8. Character-specific Glasses & Sunglasses
        drawGlasses(headPos, m, faceSignZ, palette.glassesStyle, drawBox, drawCyl, drawEllipsoid)

        // 9. Base hair cap + Dynamic spring-damper animated hair geometry!
        meshes.hair?.let {
            val scaleY = when (palette.hairStyle) {
                HairStyle.SHORT_BLACK -> m * 0.96f
                HairStyle.MAN_BUN_BLONDE -> m * 1.01f
                else -> m * 1.04f
            }
            drawMesh(it, headPos, m * 1.01f, scaleY, m * 1.01f, rotY, hR, hG, hB, 0.56f)
        }
        drawDynamicHair(
            headPos = headPos,
            m = m,
            backZ = backZ,
            faceSignZ = faceSignZ,
            style = palette.hairStyle,
            hR = hR, hG = hG, hB = hB,
            swayX = hairSwayX,
            swayY = hairSwayY,
            bounce = hairBounce,
            elapsedSec = elapsedSec,
            drawEllipsoid = drawEllipsoid,
            drawCyl = drawCyl
        )
    }

    private fun drawGlasses(
        headPos: Vec3,
        m: Float,
        faceSignZ: Float,
        style: GlassesStyle,
        drawBox: (Vec3, Float, Float, Float, Float, Float, Float, Float) -> Unit,
        drawCyl: (Vec3, Vec3, Float, Float, Float, Float, Float) -> Unit,
        drawEllipsoid: (Vec3, Float, Float, Float, Float, Float, Float, Float) -> Unit
    ) {
        if (style == GlassesStyle.NONE) return
        val gz = 0.114f * m * faceSignZ
        when (style) {
            GlassesStyle.LARGE_THIN_FRAME -> {
                // Sunny: relatively large lenses with delicate thin bronze-gold frame
                val fR = 0.52f; val fG = 0.42f; val fB = 0.28f
                for (side in listOf(-1f, 1f)) {
                    val gx = side * 0.036f * m
                    drawBox(headPos + Vec3(gx, 0.032f * m, gz), 0.044f * m, 0.004f * m, 0.005f * m, fR, fG, fB, 0.22f)
                    drawBox(headPos + Vec3(gx, -0.006f * m, gz), 0.044f * m, 0.004f * m, 0.005f * m, fR, fG, fB, 0.22f)
                    drawBox(headPos + Vec3(gx - 0.022f * m, 0.013f * m, gz), 0.004f * m, 0.040f * m, 0.005f * m, fR, fG, fB, 0.22f)
                    drawBox(headPos + Vec3(gx + 0.022f * m, 0.013f * m, gz), 0.004f * m, 0.040f * m, 0.005f * m, fR, fG, fB, 0.22f)
                    // Temple arm reaching back to ear
                    drawCyl(
                        headPos + Vec3(side * 0.058f * m, 0.020f * m, gz),
                        headPos + Vec3(side * 0.095f * m, 0.014f * m, 0.005f * m),
                        0.0028f * m, fR, fG, fB, 0.24f
                    )
                }
                // Bridge
                drawBox(headPos + Vec3(0f, 0.018f * m, gz), 0.028f * m, 0.004f * m, 0.005f * m, fR, fG, fB, 0.22f)
            }
            GlassesStyle.THIN_FRAME -> {
                // Gary: thin metallic dark-gunmetal frame glasses
                val fR = 0.22f; val fG = 0.24f; val fB = 0.28f
                for (side in listOf(-1f, 1f)) {
                    val gx = side * 0.036f * m
                    drawBox(headPos + Vec3(gx, 0.026f * m, gz), 0.039f * m, 0.004f * m, 0.005f * m, fR, fG, fB, 0.20f)
                    drawBox(headPos + Vec3(gx, -0.001f * m, gz), 0.039f * m, 0.004f * m, 0.005f * m, fR, fG, fB, 0.20f)
                    drawBox(headPos + Vec3(gx - 0.0195f * m, 0.0125f * m, gz), 0.004f * m, 0.030f * m, 0.005f * m, fR, fG, fB, 0.20f)
                    drawBox(headPos + Vec3(gx + 0.0195f * m, 0.0125f * m, gz), 0.004f * m, 0.030f * m, 0.005f * m, fR, fG, fB, 0.20f)
                    drawCyl(
                        headPos + Vec3(side * 0.056f * m, 0.018f * m, gz),
                        headPos + Vec3(side * 0.095f * m, 0.014f * m, 0.005f * m),
                        0.0028f * m, fR, fG, fB, 0.22f
                    )
                }
                drawBox(headPos + Vec3(0f, 0.016f * m, gz), 0.032f * m, 0.004f * m, 0.005f * m, fR, fG, fB, 0.20f)
            }
            GlassesStyle.SUNGLASSES -> {
                // Johnny: stylish tinted dark sunglasses
                val fR = 0.08f; val fG = 0.08f; val fB = 0.10f
                for (side in listOf(-1f, 1f)) {
                    val gx = side * 0.037f * m
                    drawEllipsoid(headPos + Vec3(gx, 0.013f * m, gz), 0.023f * m, 0.016f * m, 0.006f * m, 0.05f, 0.07f, 0.10f, 0.08f)
                    drawBox(headPos + Vec3(gx, 0.026f * m, gz), 0.048f * m, 0.005f * m, 0.007f * m, fR, fG, fB, 0.16f)
                    drawCyl(
                        headPos + Vec3(side * 0.060f * m, 0.020f * m, gz),
                        headPos + Vec3(side * 0.095f * m, 0.014f * m, 0.005f * m),
                        0.004f * m, fR, fG, fB, 0.18f
                    )
                }
                drawBox(headPos + Vec3(0f, 0.022f * m, gz), 0.030f * m, 0.006f * m, 0.007f * m, fR, fG, fB, 0.16f)
            }
            GlassesStyle.NONE -> Unit
        }
    }

    /**
     * Multi-segment spring-damper animated hair geometry per character.
     */
    private fun drawDynamicHair(
        headPos: Vec3,
        m: Float,
        backZ: Float,
        faceSignZ: Float,
        style: HairStyle,
        hR: Float, hG: Float, hB: Float,
        swayX: Float,
        swayY: Float,
        bounce: Float,
        elapsedSec: Float,
        drawEllipsoid: (Vec3, Float, Float, Float, Float, Float, Float, Float) -> Unit,
        drawCyl: (Vec3, Vec3, Float, Float, Float, Float, Float) -> Unit
    ) {
        val sx = swayX * 0.14f * m
        val sy = swayY * 0.10f * m
        val b = bounce * 0.025f * m
        when (style) {
            HairStyle.CURLY_BROWN -> {
                // Julia: bouncy multi-cluster curly brown locks framing cheeks & back of neck
                val curls = listOf(
                    Triple(-0.088f, 0.040f, 0.02f),
                    Triple( 0.088f, 0.040f, 0.02f),
                    Triple(-0.102f, -0.018f, -0.02f),
                    Triple( 0.102f, -0.018f, -0.02f),
                    Triple(-0.092f, -0.078f, -0.04f),
                    Triple( 0.092f, -0.078f, -0.04f),
                    Triple(-0.048f, -0.105f, -0.08f),
                    Triple( 0.000f, -0.112f, -0.09f),
                    Triple( 0.048f, -0.105f, -0.08f),
                    Triple(-0.068f, 0.086f, -0.03f),
                    Triple( 0.000f, 0.098f, -0.02f),
                    Triple( 0.068f, 0.086f, -0.03f)
                )
                for ((i, c) in curls.withIndex()) {
                    val phase = elapsedSec * 2.6f + i * 0.7f
                    val micro = sin(phase) * (0.006f + b * 0.8f)
                    val depthW = if (c.second < 0f) 1.0f else 0.35f
                    drawEllipsoid(
                        headPos + Vec3(c.first * m + sx * depthW + micro, c.second * m + sy * depthW, c.third * m * faceSignZ + backZ * 0.02f * m),
                        0.046f * m, 0.044f * m, 0.044f * m,
                        hR * (0.90f + (i % 3) * 0.07f), hG * (0.90f + (i % 3) * 0.07f), hB * (0.90f + (i % 3) * 0.07f),
                        0.56f
                    )
                }
            }
            HairStyle.LONG_BLONDE -> {
                // Sunny: multi-segment long blonde pendulum chain cascading past shoulders
                val anchorL = headPos + Vec3(-0.066f * m, 0.01f * m, backZ * 0.072f * m)
                val anchorR = headPos + Vec3( 0.066f * m, 0.01f * m, backZ * 0.072f * m)
                val anchorC = headPos + Vec3(0f, 0.02f * m, backZ * 0.092f * m)
                for ((idx, base) in listOf(anchorL, anchorC, anchorR).withIndex()) {
                    val spread = (idx - 1) * 0.018f * m
                    var prev = base
                    for (seg in 1..4) {
                        val t = seg / 4f
                        val flex = t * t
                        val breeze = sin(elapsedSec * 2.2f + idx * 0.9f + seg * 0.6f) * 0.010f * flex
                        val next = base + Vec3(sx * 1.45f * flex + spread * t + breeze, -0.078f * seg * m + sy * 0.65f * flex, backZ * 0.032f * m * flex)
                        val r = (0.044f - seg * 0.0055f) * m
                        drawCyl(prev, next, r, hR * (0.96f + t * 0.08f), hG * (0.96f + t * 0.08f), hB * (0.94f + t * 0.08f), 0.50f)
                        prev = next
                    }
                }
                // Soft side-swept blonde framing strands
                drawEllipsoid(headPos + Vec3(-0.086f * m + sx * 0.4f, -0.03f * m, 0.04f * m * faceSignZ), 0.026f * m, 0.085f * m, 0.028f * m, hR, hG, hB, 0.52f)
                drawEllipsoid(headPos + Vec3( 0.086f * m + sx * 0.4f, -0.03f * m, 0.04f * m * faceSignZ), 0.026f * m, 0.085f * m, 0.028f * m, hR, hG, hB, 0.52f)
            }
            HairStyle.MAN_BUN_BLONDE -> {
                // Gary: dark-blonde tied man bun at the crown-back + hair tie + subtle dynamic nape strands
                val bunCenter = headPos + Vec3(sx * 0.28f, 0.072f * m + sy * 0.18f, backZ * 0.128f * m)
                drawCyl(
                    headPos + Vec3(0f, 0.062f * m, backZ * 0.095f * m),
                    bunCenter,
                    0.026f * m, 0.14f, 0.14f, 0.16f, 0.85f // dark elastic hair band
                )
                drawEllipsoid(bunCenter, 0.048f * m, 0.046f * m, 0.048f * m, hR * 1.04f, hG * 1.02f, hB * 0.96f, 0.58f)
                // Loose spring-driven nape & temple strands
                for (side in listOf(-1f, 1f)) {
                    drawCyl(
                        headPos + Vec3(side * 0.056f * m, -0.055f * m, backZ * 0.068f * m),
                        headPos + Vec3(side * 0.062f * m + sx * 0.65f, -0.125f * m + sy * 0.4f, backZ * 0.084f * m),
                        0.011f * m, hR * 0.92f, hG * 0.92f, hB * 0.90f, 0.60f
                    )
                }
            }
            HairStyle.SHORT_BLACK -> {
                // Johnny: sleek tapered short black crop hugging the skull cleanly
                drawEllipsoid(headPos + Vec3(0f, 0.094f * m, 0.012f * m * faceSignZ), 0.092f * m, 0.036f * m, 0.098f * m, hR, hG, hB, 0.58f)
            }
        }
    }

    /**
     * Renders waist belt, character-colored climbing harness (turquoise for Sunny, white for Johnny,
     * blue+yellow accents for Gary, charcoal+rose for Julia), gear loops, and chalk bag.
     */
    fun drawHarnessDetails(
        meshes: CharacterMeshSet,
        pelvis: Vec3,
        hs: Float,
        muscle: Float,
        pelvisBulk: Float,
        bagSideZ: Float,
        palette: OutfitPalette,
        drawMesh: (GlMesh, Vec3, Float, Float, Float, Float, Float, Float, Float, Float) -> Unit,
        drawBox: (Vec3, Float, Float, Float, Float, Float, Float, Float) -> Unit,
        drawEllipsoid: (Vec3, Float, Float, Float, Float, Float, Float, Float) -> Unit,
        drawCyl: (Vec3, Vec3, Float, Float, Float, Float, Float) -> Unit
    ) {
        if (!palette.wearsHarness) return
        val hW = 0.146f * muscle * pelvisBulk * palette.hipWidthFactor
        // Padded waist belt in character harness color
        drawBox(pelvis + Vec3(0f, 0.044f * hs, 0f), hW * 2.04f, 0.060f * pelvisBulk, 0.198f * muscle * pelvisBulk, palette.harnessR, palette.harnessG, palette.harnessB, 0.72f)
        // Contrast accent trim strip along belt
        drawBox(pelvis + Vec3(0f, 0.044f * hs, bagSideZ * 0.100f * muscle * pelvisBulk), hW * 1.98f, 0.016f * pelvisBulk, 0.016f * pelvisBulk, palette.harnessAccentR, palette.harnessAccentG, palette.harnessAccentB, 0.52f)
        // Metal front buckle
        drawBox(pelvis + Vec3(0f, 0.044f * hs, -bagSideZ * 0.108f * muscle * pelvisBulk), 0.052f * pelvisBulk, 0.048f * pelvisBulk, 0.026f * pelvisBulk, 0.90f, 0.76f, 0.24f, 0.24f)
        // Leg-loop accent rings wrapping hips
        for (side in listOf(-1f, 1f)) {
            drawCyl(
                pelvis + Vec3(side * 0.115f * pelvisBulk * palette.hipWidthFactor, -0.055f * hs, 0f),
                pelvis + Vec3(side * 0.115f * pelvisBulk * palette.hipWidthFactor, -0.105f * hs, 0f),
                0.108f * pelvisBulk,
                palette.harnessR, palette.harnessG, palette.harnessB, 0.76f
            )
            // Gary's yellow accents / Johnny's red pockets rendered cleanly on hips/thighs!
            if (palette.pantsStyle == PantsStyle.BLACK_RED_POCKETS) {
                drawBox(
                    pelvis + Vec3(side * 0.148f * pelvisBulk, -0.10f * hs, bagSideZ * 0.03f * pelvisBulk),
                    0.024f * pelvisBulk, 0.125f * hs, 0.110f * pelvisBulk,
                    0.82f, 0.14f, 0.14f, 0.84f
                )
            }
        }

        // Gear loops
        val loopScale = pelvisBulk * 0.98f
        meshes.gearLoopL?.let {
            drawMesh(it, pelvis + Vec3(-hW * 0.98f, 0.028f * hs, 0f), loopScale, loopScale, loopScale, 0f, palette.harnessAccentR, palette.harnessAccentG, palette.harnessAccentB, 0.40f)
        }
        meshes.gearLoopR?.let {
            drawMesh(it, pelvis + Vec3( hW * 0.98f, 0.028f * hs, 0f), loopScale, loopScale, loopScale, 0f, palette.harnessAccentR, palette.harnessAccentG, palette.harnessAccentB, 0.40f)
        }

        // Chalk bag on lower back matching harness accent
        val bagPos = pelvis + Vec3(0.025f * hs, -0.01f * hs, bagSideZ * 0.136f * muscle * pelvisBulk)
        drawCyl(bagPos + Vec3(0f, -0.064f * pelvisBulk, 0f), bagPos + Vec3(0f, 0.054f * pelvisBulk, 0f), 0.050f * pelvisBulk, palette.harnessR * 0.85f, palette.harnessG * 0.85f, palette.harnessB * 0.85f, 0.88f)
        drawEllipsoid(bagPos + Vec3(0f, 0.056f * pelvisBulk, 0f), 0.046f * pelvisBulk, 0.020f * pelvisBulk, 0.046f * pelvisBulk, 0.94f, 0.93f, 0.90f, 1.0f)
    }

    fun drawProJacketDetails(
        pelvis: Vec3,
        chest: Vec3,
        hs: Float,
        torsoBulk: Float,
        backSignZ: Float,
        drawBox: (Vec3, Float, Float, Float, Float, Float, Float, Float) -> Unit,
        drawCyl: (Vec3, Vec3, Float, Float, Float, Float, Float) -> Unit
    ) {
        // Intentionally empty — pure free-climbing sport apparel only.
    }

    fun drawHand(
        meshes: CharacterMeshSet,
        handPos: Vec3,
        pelvisBulk: Float,
        forwardSignZ: Float,
        r: Float, g: Float, b: Float,
        drawMesh: (GlMesh, Vec3, Float, Float, Float, Float, Float, Float, Float, Float) -> Unit,
        drawBox: (Vec3, Float, Float, Float, Float, Float, Float, Float) -> Unit,
        isLeft: Boolean = false,
        holdingRope: Boolean = false
    ) {
        val rotY = if (forwardSignZ < 0f) 180f else 0f
        val hm = when {
            holdingRope && isLeft -> meshes.clipHandLeft ?: meshes.handLeft ?: meshes.hand
            holdingRope && !isLeft -> meshes.clipHandRight ?: meshes.handRight ?: meshes.hand
            isLeft -> meshes.handLeft ?: meshes.hand
            else -> meshes.handRight ?: meshes.hand
        }
        val scale = if (holdingRope) pelvisBulk * 1.18f else pelvisBulk * 1.06f
        val yOff = if (holdingRope) -0.040f * scale else -0.018f * scale
        if (hm != null) {
            drawMesh(hm, handPos + Vec3(0f, yOff, 0f), scale, scale, scale, rotY, r, g, b, 0.64f)
        } else {
            drawBox(handPos, 0.068f * pelvisBulk, 0.080f * pelvisBulk, 0.044f * pelvisBulk, r, g, b, 0.68f)
        }
    }

    /**
     * Renders climbing shoes including Gary's blue upper, white emblem, black rubber sole,
     * and neon-orange rear heel pull loop!
     */
    fun drawBoot(
        meshes: CharacterMeshSet,
        footPos: Vec3,
        pelvisBulk: Float,
        forwardSignZ: Float,
        palette: OutfitPalette,
        drawMesh: (GlMesh, Vec3, Float, Float, Float, Float, Float, Float, Float, Float) -> Unit,
        drawBox: (Vec3, Float, Float, Float, Float, Float, Float, Float) -> Unit
    ) {
        val rotY = if (forwardSignZ < 0f) 180f else 0f
        val bu = meshes.bootUpper
        val bs = meshes.bootSole
        if (bu != null && bs != null) {
            drawMesh(bu, footPos, pelvisBulk, pelvisBulk, pelvisBulk, rotY, palette.shoeR, palette.shoeG, palette.shoeB, 0.68f)
            drawMesh(bs, footPos, pelvisBulk, pelvisBulk, pelvisBulk, rotY, 0.06f, 0.06f, 0.07f, 0.96f)
        } else {
            val fz = forwardSignZ * 0.042f * pelvisBulk
            drawBox(footPos + Vec3(0f, 0.008f * pelvisBulk, fz), 0.088f * pelvisBulk, 0.068f * pelvisBulk, 0.172f * pelvisBulk, palette.shoeR, palette.shoeG, palette.shoeB, 0.68f)
            drawBox(footPos + Vec3(0f, -0.028f * pelvisBulk, fz), 0.094f * pelvisBulk, 0.023f * pelvisBulk, 0.182f * pelvisBulk, 0.06f, 0.06f, 0.07f, 0.94f)
        }

        // Gary's white emblem on the shoe side
        if (palette.shoeHasWhiteEmblem) {
            drawBox(
                footPos + Vec3(0.046f * pelvisBulk, 0.012f * pelvisBulk, forwardSignZ * 0.035f * pelvisBulk),
                0.010f * pelvisBulk, 0.026f * pelvisBulk, 0.042f * pelvisBulk,
                0.96f, 0.96f, 0.98f, 0.42f
            )
            drawBox(
                footPos + Vec3(-0.046f * pelvisBulk, 0.012f * pelvisBulk, forwardSignZ * 0.035f * pelvisBulk),
                0.010f * pelvisBulk, 0.026f * pelvisBulk, 0.042f * pelvisBulk,
                0.96f, 0.96f, 0.98f, 0.42f
            )
        }
        // Gary's neon-orange heel pull loop at the back of each shoe
        if (palette.shoeHasNeonOrangeLoop) {
            drawBox(
                footPos + Vec3(0f, 0.046f * pelvisBulk, -forwardSignZ * 0.056f * pelvisBulk),
                0.020f * pelvisBulk, 0.036f * pelvisBulk, 0.026f * pelvisBulk,
                1.00f, 0.36f, 0.04f, 0.35f
            )
        }
    }
}
