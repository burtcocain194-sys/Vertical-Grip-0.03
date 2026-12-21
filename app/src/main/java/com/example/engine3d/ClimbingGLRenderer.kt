package com.example.engine3d

import android.content.Context
import android.graphics.BitmapFactory
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import com.example.R
import com.example.data.IndoorRoutes
import com.example.model.CharacterVisualProfile
import com.example.model.ClimbPhase
import com.example.model.EnvironmentTheme
import com.example.model.HoldType
import com.example.model.LimbType
import com.example.model.ParticleKind
import com.example.model.PhysicsSnapshot
import com.example.model.QuickdrawBolt
import com.example.model.Vec2
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import java.util.concurrent.atomic.AtomicReference
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin

enum class CameraViewMode(val label: String) {
    FRONT("Frontal"),
    PROFILE("Profil 3D"),
    LOW_ANGLE("Blick hoch")
}

data class RenderOverlayState(
    val snapshot: PhysicsSnapshot,
    val showHeatmap: Boolean = false,
    val brushActive: Boolean = false,
    val brushWorldPos: Vec3? = null,
    val brushRadius: Float = 0.55f,
    val brushMode: BrushMode = BrushMode.GRIP_PLUS,
    val cameraMode: CameraViewMode = CameraViewMode.FRONT,
    val pitchStop: CameraPitchStop = CameraPitchStop.FRONT,
    val yawStop: CameraYawStop = CameraYawStop.CENTER,
    val orbitYawDeg: Float = 0f,
    val orbitPitchDeg: Float = 0f,
    val cameraHeightOffset: Float = 0f,
    val characterVisual: CharacterVisualProfile? = null,
    val hallBrowseMode: Boolean = false,
    val hallPanX: Float = 3.5f,
    val hallSelectedRouteId: String? = null
)

internal class GlMesh(data: MeshData) {
    val vao: Int
    val vbo: Int
    val ibo: Int
    val indexCount: Int = data.indexCount

    init {
        val vaos = IntArray(1)
        val bufs = IntArray(2)
        GLES30.glGenVertexArrays(1, vaos, 0)
        GLES30.glGenBuffers(2, bufs, 0)
        vao = vaos[0]; vbo = bufs[0]; ibo = bufs[1]

        val vb: FloatBuffer = ByteBuffer.allocateDirect(data.vertices.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
                put(data.vertices); position(0)
            }
        val ib: ShortBuffer = ByteBuffer.allocateDirect(data.indices.size * 2)
            .order(ByteOrder.nativeOrder()).asShortBuffer().apply {
                put(data.indices); position(0)
            }

        GLES30.glBindVertexArray(vao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, data.vertices.size * 4, vb, GLES30.GL_STATIC_DRAW)

        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, ibo)
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, data.indices.size * 2, ib, GLES30.GL_STATIC_DRAW)

        val stride = MeshBuilders.STRIDE_BYTES
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 12)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, stride, 24)
        GLES30.glBindVertexArray(0)
    }

    fun draw() {
        GLES30.glBindVertexArray(vao)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, indexCount, GLES30.GL_UNSIGNED_SHORT, 0)
        GLES30.glBindVertexArray(0)
    }

    fun release() {
        GLES30.glDeleteBuffers(2, intArrayOf(vbo, ibo), 0)
        GLES30.glDeleteVertexArrays(1, intArrayOf(vao), 0)
    }
}

internal class DynamicGlMesh {
    private var vao = 0
    private var vbo = 0
    private var ibo = 0
    private var vb: FloatBuffer? = null
    private var ib: ShortBuffer? = null
    private var indexCount = 0
    private var vboCapacityBytes = 0
    private var iboCapacityBytes = 0

    fun init() {
        if (vao != 0) return
        val vaos = IntArray(1)
        val bufs = IntArray(2)
        GLES30.glGenVertexArrays(1, vaos, 0)
        GLES30.glGenBuffers(2, bufs, 0)
        vao = vaos[0]; vbo = bufs[0]; ibo = bufs[1]

        GLES30.glBindVertexArray(vao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, ibo)
        val stride = MeshBuilders.STRIDE_BYTES
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 12)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, stride, 24)
        GLES30.glBindVertexArray(0)
    }

    fun uploadAndDraw(data: MeshData) {
        if (vao == 0 || data.indexCount <= 0) return
        indexCount = data.indexCount
        val vBytes = data.vertices.size * 4
        val iBytes = data.indices.size * 2

        var curVb = vb
        if (curVb == null || curVb.capacity() < data.vertices.size) {
            curVb = ByteBuffer.allocateDirect((vBytes * 3) / 2)
                .order(ByteOrder.nativeOrder()).asFloatBuffer()
            vb = curVb
        }
        curVb.clear()
        curVb.put(data.vertices)
        curVb.position(0)

        var curIb = ib
        if (curIb == null || curIb.capacity() < data.indices.size) {
            curIb = ByteBuffer.allocateDirect((iBytes * 3) / 2)
                .order(ByteOrder.nativeOrder()).asShortBuffer()
            ib = curIb
        }
        curIb.clear()
        curIb.put(data.indices)
        curIb.position(0)

        GLES30.glBindVertexArray(vao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        if (vBytes <= vboCapacityBytes) {
            GLES30.glBufferSubData(GLES30.GL_ARRAY_BUFFER, 0, vBytes, curVb)
        } else {
            val alloc = (vBytes * 3) / 2
            GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, alloc, null, GLES30.GL_DYNAMIC_DRAW)
            GLES30.glBufferSubData(GLES30.GL_ARRAY_BUFFER, 0, vBytes, curVb)
            vboCapacityBytes = alloc
        }
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, ibo)
        if (iBytes <= iboCapacityBytes) {
            GLES30.glBufferSubData(GLES30.GL_ELEMENT_ARRAY_BUFFER, 0, iBytes, curIb)
        } else {
            val alloc = (iBytes * 3) / 2
            GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, alloc, null, GLES30.GL_DYNAMIC_DRAW)
            GLES30.glBufferSubData(GLES30.GL_ELEMENT_ARRAY_BUFFER, 0, iBytes, curIb)
            iboCapacityBytes = alloc
        }
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, indexCount, GLES30.GL_UNSIGNED_SHORT, 0)
        GLES30.glBindVertexArray(0)
    }
}

private class RockUniforms(prog: Int) {
    val uMVP = GLES30.glGetUniformLocation(prog, "uMVP")
    val uModel = GLES30.glGetUniformLocation(prog, "uModel")
    val uCamPos = GLES30.glGetUniformLocation(prog, "uCamPos")
    val uSunDir = GLES30.glGetUniformLocation(prog, "uSunDir")
    val uClimberTorso = GLES30.glGetUniformLocation(prog, "uClimberTorso")
    val uClimberLH = GLES30.glGetUniformLocation(prog, "uClimberLH")
    val uClimberRH = GLES30.glGetUniformLocation(prog, "uClimberRH")
    val uHeatmapAlpha = GLES30.glGetUniformLocation(prog, "uHeatmapAlpha")
    val uBrushActive = GLES30.glGetUniformLocation(prog, "uBrushActive")
    val uBrushPos = GLES30.glGetUniformLocation(prog, "uBrushPos")
    val uBrushRadius = GLES30.glGetUniformLocation(prog, "uBrushRadius")
    val uBrushColor = GLES30.glGetUniformLocation(prog, "uBrushColor")
    val uAimActive = GLES30.glGetUniformLocation(prog, "uAimActive")
    val uAimPos = GLES30.glGetUniformLocation(prog, "uAimPos")
    val uAimGrip = GLES30.glGetUniformLocation(prog, "uAimGrip")
    val uRockTex = GLES30.glGetUniformLocation(prog, "uRockTex")
    val uRockMixTex = GLES30.glGetUniformLocation(prog, "uRockMixTex")
    val uGripTex = GLES30.glGetUniformLocation(prog, "uGripTex")
    val uTexTileScale = GLES30.glGetUniformLocation(prog, "uTexTileScale")
    val uWetBaseHeight = GLES30.glGetUniformLocation(prog, "uWetBaseHeight")
    val uWetness = GLES30.glGetUniformLocation(prog, "uWetness")
    val uBumpStrength = GLES30.glGetUniformLocation(prog, "uBumpStrength")
    val uRockTint = GLES30.glGetUniformLocation(prog, "uRockTint")
}

internal class SolidUniforms(prog: Int) {
    val uMVP = GLES30.glGetUniformLocation(prog, "uMVP")
    val uModel = GLES30.glGetUniformLocation(prog, "uModel")
    val uColor = GLES30.glGetUniformLocation(prog, "uColor")
    val uCamPos = GLES30.glGetUniformLocation(prog, "uCamPos")
    val uSunDir = GLES30.glGetUniformLocation(prog, "uSunDir")
    val uRoughness = GLES30.glGetUniformLocation(prog, "uRoughness")
    val uAlpha = GLES30.glGetUniformLocation(prog, "uAlpha")
    val uTex = GLES30.glGetUniformLocation(prog, "uTex")
    val uUseTex = GLES30.glGetUniformLocation(prog, "uUseTex")
    val uTexScale = GLES30.glGetUniformLocation(prog, "uTexScale")
    val uTexStrength = GLES30.glGetUniformLocation(prog, "uTexStrength")

    private var lastUseTex = -1f
    private var lastTexId = -1
    private var lastScale = -1f
    private var lastStrength = -1f

    fun invalidateCache() {
        lastUseTex = -1f
        lastTexId = -1
        lastScale = -1f
        lastStrength = -1f
    }

    fun bindNoTex() {
        if (lastUseTex == 0f) return
        GLES30.glUniform1f(uUseTex, 0f)
        lastUseTex = 0f
    }

    fun bindWorldTex(texId: Int, scale: Float, strength: Float) {
        if (texId == 0) { bindNoTex(); return }
        if (lastUseTex == 1f && lastTexId == texId && lastScale == scale && lastStrength == strength) return
        if (lastTexId != texId) {
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
            GLES30.glUniform1i(uTex, 0)
            lastTexId = texId
        }
        if (lastUseTex != 1f) { GLES30.glUniform1f(uUseTex, 1f); lastUseTex = 1f }
        if (lastScale != scale) { GLES30.glUniform1f(uTexScale, scale); lastScale = scale }
        if (lastStrength != strength) { GLES30.glUniform1f(uTexStrength, strength); lastStrength = strength }
    }

    fun bindUvTex(texId: Int, scale: Float, strength: Float) {
        if (texId == 0) { bindNoTex(); return }
        if (lastUseTex == 2f && lastTexId == texId && lastScale == scale && lastStrength == strength) return
        if (lastTexId != texId) {
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
            GLES30.glUniform1i(uTex, 0)
            lastTexId = texId
        }
        if (lastUseTex != 2f) { GLES30.glUniform1f(uUseTex, 2f); lastUseTex = 2f }
        if (lastScale != scale) { GLES30.glUniform1f(uTexScale, scale); lastScale = scale }
        if (lastStrength != strength) { GLES30.glUniform1f(uTexStrength, strength); lastStrength = strength }
    }
}

class ClimbingGLRenderer(
    private val context: Context,
    initialField: RockSurfaceField
) : GLSurfaceView.Renderer {

    @Volatile
    private var surfaceField: RockSurfaceField = initialField
    private val pendingField = AtomicReference<RockSurfaceField?>(null)
    private val overlayRef = AtomicReference<RenderOverlayState?>(null)

    private var physicsCallback: ((Float) -> PhysicsSnapshot)? = null
    private var lastFrameNanos = 0L

    private var rockProgram = 0
    private var solidProgram = 0
    private var skyProgram = 0
    private var skyVao = 0

    private var rockU: RockUniforms? = null
    private var solidU: SolidUniforms? = null

    private val rockPhotoTexIds = mutableMapOf<Int, Int>()
    private var texClothingId = 0
    private var texSkinId = 0
    private var texGroundId = 0
    private var texPlantsId = 0
    private var cachedClippedRouteId: String = ""
    private var cachedClippedIds: Set<String> = emptySet()
    private var cachedClippedBolts: List<QuickdrawBolt> = emptyList()
    private var gripTexId = 0
    private var gripBuffer: ByteBuffer? = null
    private val textures = ProceduralTextureSet()
    private val charMeshes = CharacterMeshSet()

    // Scene meshes (lean segment counts for smooth 60 FPS!)
    private var cliffMesh: GlMesh? = null
    private var sphereMesh: GlMesh? = null
    private var puffMesh: GlMesh? = null
    private var cylinderMesh: GlMesh? = null
    private var boxMesh: GlMesh? = null
    private var coneMesh: GlMesh? = null
    private var mountainMesh: GlMesh? = null
    private var triWallMeshes: List<TriPanel> = emptyList()
    private var triWallDimsKey: String = ""
    // Sculpted realistic indoor climbing hold meshes
    private var jugMesh: GlMesh? = null
    private var ledgeMesh: GlMesh? = null
    private var pinchMesh: GlMesh? = null
    private var crimpMesh: GlMesh? = null
    private var sloperMesh: GlMesh? = null
    private var footholdMesh: GlMesh? = null
    private var sidepullMesh: GlMesh? = null
    private var upperBinerFrameMesh: GlMesh? = null
    private var upperBinerGateMesh: GlMesh? = null
    private var lowerBinerFrameMesh: GlMesh? = null
    private var lowerBinerGateMesh: GlMesh? = null
    private var boltHangerEyeMesh: GlMesh? = null
    private var dogboneSlingMesh: GlMesh? = null
    private var hexNutMesh: GlMesh? = null
    private val quickdrawEnvCache = HashMap<Long, Triple<Float, Float, Float>>()
    private val anchorEnvCache = HashMap<Long, Float>()
    private val mainRopeMesh = DynamicGlMesh()
    private val clipRopeMesh = DynamicGlMesh()
    private val topRopeMesh = DynamicGlMesh()

    private var viewportW = 1
    private var viewportH = 1

    // Pre-allocated matrices & scratch arrays (zero GC pressure inside onDrawFrame!)
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val invVpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val tmpNearIn = FloatArray(4)
    private val tmpFarIn = FloatArray(4)
    private val tmpNearOut = FloatArray(4)
    private val tmpFarOut = FloatArray(4)

    private var lastCamPos = Vec3(3.5f, 3f, 8f)
    private var heatmapBlend = 0f

    private val sunDir = Vec3(0.58f, 0.80f, 0.42f).normalized()
    private val matrixLock = Any()

    private var curCamPos = Vec3(3.5f, 2.5f, 7.6f)
    private var curTarget = Vec3(3.5f, 2.5f, 0.0f)
    private var lastFrameDt = 0.016f
    private val smoothLimbRelJoint = mutableMapOf<LimbType, Vec3>()
    private val smoothLimbRelTip = mutableMapOf<LimbType, Vec3>()
    private val smoothLimbTip = mutableMapOf<LimbType, Vec3>()
    private var smoothPelvisZ: Float? = null
    private var smoothChestZ: Float? = null
    private var lastSmoothRouteId: String? = null

    fun setPhysicsStepper(stepper: (Float) -> PhysicsSnapshot) {
        physicsCallback = stepper
    }

    fun setSurfaceField(field: RockSurfaceField) {
        pendingField.set(field)
    }

    fun updateState(state: RenderOverlayState) {
        overlayRef.set(state)
    }

    fun raycastRock(viewX: Float, viewY: Float): Vec3? {
        val w = viewportW.toFloat().coerceAtLeast(1f)
        val h = viewportH.toFloat().coerceAtLeast(1f)
        val ndcX = (2f * viewX) / w - 1f
        val ndcY = 1f - (2f * viewY) / h

        tmpNearIn[0] = ndcX; tmpNearIn[1] = ndcY; tmpNearIn[2] = -1f; tmpNearIn[3] = 1f
        tmpFarIn[0] = ndcX; tmpFarIn[1] = ndcY; tmpFarIn[2] = 1f; tmpFarIn[3] = 1f
        synchronized(matrixLock) {
            Matrix.multiplyMV(tmpNearOut, 0, invVpMatrix, 0, tmpNearIn, 0)
            Matrix.multiplyMV(tmpFarOut, 0, invVpMatrix, 0, tmpFarIn, 0)
        }
        if (kotlin.math.abs(tmpNearOut[3]) < 1e-6f || kotlin.math.abs(tmpFarOut[3]) < 1e-6f) return null
        val origin = Vec3(tmpNearOut[0] / tmpNearOut[3], tmpNearOut[1] / tmpNearOut[3], tmpNearOut[2] / tmpNearOut[3])
        val far = Vec3(tmpFarOut[0] / tmpFarOut[3], tmpFarOut[1] / tmpFarOut[3], tmpFarOut[2] / tmpFarOut[3])
        return surfaceField.raycast(origin, (far - origin).normalized())
    }

    /** Intersects a screen tap ray with the flat indoor climbing wall plane z = 0.04f. */
    fun raycastWallPlane(viewX: Float, viewY: Float, planeZ: Float = 0.04f): Vec3? {
        val w = viewportW.toFloat().coerceAtLeast(1f)
        val h = viewportH.toFloat().coerceAtLeast(1f)
        val ndcX = (2f * viewX) / w - 1f
        val ndcY = 1f - (2f * viewY) / h

        tmpNearIn[0] = ndcX; tmpNearIn[1] = ndcY; tmpNearIn[2] = -1f; tmpNearIn[3] = 1f
        tmpFarIn[0] = ndcX; tmpFarIn[1] = ndcY; tmpFarIn[2] = 1f; tmpFarIn[3] = 1f
        synchronized(matrixLock) {
            Matrix.multiplyMV(tmpNearOut, 0, invVpMatrix, 0, tmpNearIn, 0)
            Matrix.multiplyMV(tmpFarOut, 0, invVpMatrix, 0, tmpFarIn, 0)
        }
        if (kotlin.math.abs(tmpNearOut[3]) < 1e-6f || kotlin.math.abs(tmpFarOut[3]) < 1e-6f) return null
        val origin = Vec3(tmpNearOut[0] / tmpNearOut[3], tmpNearOut[1] / tmpNearOut[3], tmpNearOut[2] / tmpNearOut[3])
        val far = Vec3(tmpFarOut[0] / tmpFarOut[3], tmpFarOut[1] / tmpFarOut[3], tmpFarOut[2] / tmpFarOut[3])
        val dir = (far - origin).normalized()
        if (kotlin.math.abs(dir.z) < 1e-4f) return null
        val t = (planeZ - origin.z) / dir.z
        if (t <= 0f) return null
        return origin + dir * t
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glDepthFunc(GLES30.GL_LEQUAL)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_BACK)
        GLES30.glClearColor(0.18f, 0.25f, 0.32f, 1f)

        rockProgram = ClimbingShaders.linkProgram(ClimbingShaders.ROCK_VERTEX, ClimbingShaders.ROCK_FRAGMENT)
        solidProgram = ClimbingShaders.linkProgram(ClimbingShaders.SOLID_VERTEX, ClimbingShaders.SOLID_FRAGMENT)
        skyProgram = ClimbingShaders.linkProgram(ClimbingShaders.SKY_VERTEX, ClimbingShaders.SKY_FRAGMENT)

        rockU = RockUniforms(rockProgram)
        solidU = SolidUniforms(solidProgram)

        val skyVaos = IntArray(1)
        GLES30.glGenVertexArrays(1, skyVaos, 0)
        skyVao = skyVaos[0]

        // Lean scenery meshes + cohesive sculpted character mesh bundle
        sphereMesh = GlMesh(MeshBuilders.buildSphere(8, 10))
        puffMesh = GlMesh(MeshBuilders.buildSphere(5, 6))
        cylinderMesh = GlMesh(MeshBuilders.buildCylinder(10))
        boxMesh = GlMesh(MeshBuilders.buildBox())
        coneMesh = GlMesh(MeshBuilders.buildCone(10))
        mountainMesh = GlMesh(MeshBuilders.buildMountainBackdrop())
        charMeshes.init()
        jugMesh = GlMesh(HoldMeshBuilders.buildJugMesh())
        ledgeMesh = GlMesh(HoldMeshBuilders.buildLedgeMesh())
        pinchMesh = GlMesh(HoldMeshBuilders.buildPinchMesh())
        crimpMesh = GlMesh(HoldMeshBuilders.buildCrimpMesh())
        sloperMesh = GlMesh(HoldMeshBuilders.buildSloperMesh())
        footholdMesh = GlMesh(HoldMeshBuilders.buildFootholdMesh())
        sidepullMesh = GlMesh(HoldMeshBuilders.buildOverhangSidepullMesh())
        upperBinerFrameMesh = GlMesh(QuickdrawMeshBuilders.buildCarabinerFrame(isLowerRopeBiner = false))
        upperBinerGateMesh = GlMesh(QuickdrawMeshBuilders.buildCarabinerGate(isBent = false))
        lowerBinerFrameMesh = GlMesh(QuickdrawMeshBuilders.buildCarabinerFrame(isLowerRopeBiner = true))
        lowerBinerGateMesh = GlMesh(QuickdrawMeshBuilders.buildCarabinerGate(isBent = true))
        boltHangerEyeMesh = GlMesh(QuickdrawMeshBuilders.buildBoltHangerEye())
        dogboneSlingMesh = GlMesh(QuickdrawMeshBuilders.buildDogboneSling())
        hexNutMesh = GlMesh(QuickdrawMeshBuilders.buildHexNut())

        rockPhotoTexIds.clear()
        texClothingId = getOrLoadRockPhotoTexture(com.example.R.drawable.tex_clothing_photo)
        texSkinId = getOrLoadRockPhotoTexture(com.example.R.drawable.tex_skin_photo)
        texGroundId = getOrLoadRockPhotoTexture(com.example.R.drawable.tex_ground_photo)
        texPlantsId = getOrLoadRockPhotoTexture(com.example.R.drawable.tex_plants_photo)
        textures.init()
        mainRopeMesh.init()
        clipRopeMesh.init()
        topRopeMesh.init()
        initGripTexture(surfaceField)
        cliffMesh = GlMesh(MeshBuilders.buildCliffMesh(surfaceField))
        lastFrameNanos = 0L
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportW = width.coerceAtLeast(1)
        viewportH = height.coerceAtLeast(1)
        GLES30.glViewport(0, 0, viewportW, viewportH)
        val aspect = viewportW.toFloat() / viewportH.toFloat()
        Matrix.perspectiveM(projMatrix, 0, 48f, aspect, 0.25f, 80f)
    }

    override fun onDrawFrame(gl: GL10?) {
        // Step physics directly inside GL thread vsync for silky zero-jitter 60 FPS motion!
        val now = System.nanoTime()
        val dt = if (lastFrameNanos == 0L) 0.016f else ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.120f)
        lastFrameNanos = now
        lastFrameDt = dt

        pendingField.getAndSet(null)?.let { newField ->
            surfaceField = newField
            cliffMesh?.release()
            cliffMesh = GlMesh(MeshBuilders.buildCliffMesh(newField))
            initGripTexture(newField)
            smoothLimbRelJoint.clear()
            smoothLimbRelTip.clear()
            smoothLimbTip.clear()
            smoothPelvisZ = null
            smoothChestZ = null
            quickdrawEnvCache.clear()
            anchorEnvCache.clear()
        }

        val field = surfaceField
        if (field.textureDirty) {
            uploadGripTexture(field)
            field.markTextureUploaded()
        }

        val state = overlayRef.get() ?: return
        val snap = physicsCallback?.invoke(dt) ?: state.snapshot

        val targetHeat = if (state.showHeatmap || state.brushActive) 1f else 0f
        heatmapBlend += (targetHeat - heatmapBlend) * 0.14f

        val focusX = if (state.hallBrowseMode) {
            state.hallPanX.coerceIn(0.8f, field.worldWidth - 0.8f)
        } else {
            snap.pelvis.x.coerceIn(1.2f, field.worldWidth - 1.2f)
        }
        val focusY = if (state.hallBrowseMode) {
            (2.85f + state.cameraHeightOffset).coerceIn(1.4f, field.worldHeight - 1.2f)
        } else if (snap.isStandingOnGround) {
            (snap.pelvis.y + 0.56f + state.cameraHeightOffset).coerceIn(1.32f, field.worldHeight - 1.0f)
        } else {
            (snap.chest.y + 0.16f + state.cameraHeightOffset).coerceIn(1.55f, (field.worldHeight - 0.5f).coerceAtLeast(1.8f))
        }
        val focusZ = wallSurfaceZ(field, snap.environmentTheme, focusX, focusY)

        // Smooth continuous orbital angles controlled by touch-dragging on the center canvas
        val baseYawRad = Math.toRadians(state.orbitYawDeg.toDouble()).toFloat()
        val basePitchRad = Math.toRadians(state.orbitPitchDeg.toDouble()).toFloat()

        val aspect = viewportW.toFloat() / viewportH.toFloat()
        val camDist = when {
            state.hallBrowseMode -> if (aspect < 0.7f) 7.6f else 6.0f
            snap.environmentTheme == EnvironmentTheme.PLAYGROUND_PYRAMID -> if (aspect < 0.7f) 6.6f else 5.6f
            snap.environmentTheme == EnvironmentTheme.MEDITERRANEAN_COVE -> if (aspect < 0.7f) 6.2f else 5.0f
            snap.environmentTheme == EnvironmentTheme.INDOOR_GYM || snap.environmentTheme == EnvironmentTheme.INDOOR_LEAD_ARENA -> if (aspect < 0.7f) 6.2f else 5.1f
            snap.isStandingOnGround -> if (aspect < 0.7f) 6.8f else 5.6f
            else -> if (aspect < 0.7f) 6.3f else 5.2f
        }

        val isFpvClip = snap.ropeClip.isHoldingRope &&
            (snap.ropeClip.nearbyBoltPos ?: snap.ropeClip.clippedSnapBoltPos) != null &&
            !state.hallBrowseMode
        val shakeX = if (snap.screenShake > 0f && !state.hallBrowseMode) sin(snap.elapsedMs * 0.08f) * snap.screenShake * 0.12f else 0f
        val shakeY = if (snap.screenShake > 0f && !state.hallBrowseMode) cos(snap.elapsedMs * 0.11f) * snap.screenShake * 0.09f else 0f

        val targetPos: Vec3
        val desiredCam: Vec3
        val camLerp: Float
        if (isFpvClip) {
            val bp = snap.ropeClip.nearbyBoltPos ?: snap.ropeClip.clippedSnapBoltPos!!
            val (_, _, binerZ) = quickdrawWallEnvelope(field, snap.environmentTheme, bp.x, bp.y)
            val clipHand = snap.ropeClip.holdingRopeLimb?.let { snap.limbs[it]?.position }
                ?: Vec2(bp.x, bp.y - 0.245f - 0.24f)
            val clipTip = snap.ropeClip.clipRopeTip ?: (clipHand + Vec2(0f, 0.145f))
            val tremor = snap.ropeClip.clipTremorFactor
            val tSec = snap.elapsedMs * 0.001f
            val fpvShakeX = sin(tSec * 22f) * tremor * 0.008f + shakeX * 0.2f
            val fpvShakeY = cos(tSec * 26f) * tremor * 0.007f + shakeY * 0.2f
            val sideSign = if (snap.ropeClip.quickdrawGateOnRight) 1f else -1f
            val binerY = bp.y - 0.245f
            // Frame quickdraw, swinging bent-gate carabiner, flexible rope loop, AND the hand holding it!
            val midX = bp.x * 0.68f + clipTip.x * 0.32f
            val midY = bp.y * 0.12f + binerY * 0.56f + clipHand.y * 0.32f
            val midZ = binerZ
            val clipDist = if (aspect < 0.7f) 1.56f else 1.32f
            targetPos = Vec3(midX, midY, midZ)
            desiredCam = Vec3(
                midX + sideSign * 0.14f + fpvShakeX,
                midY - 0.03f + fpvShakeY,
                midZ + clipDist
            )
            camLerp = (dt * 28.0f).coerceIn(0.45f, 0.92f)
        } else {
            targetPos = Vec3(focusX, focusY, focusZ + 0.18f)
            desiredCam = Vec3(
                x = targetPos.x + sin(baseYawRad) * cos(basePitchRad) * camDist + shakeX,
                y = (targetPos.y + sin(basePitchRad) * camDist + 0.25f + shakeY).coerceAtLeast(0.75f),
                z = targetPos.z + cos(baseYawRad) * cos(basePitchRad) * camDist
            )
            camLerp = (dt * 26.0f).coerceIn(0.40f, 0.90f)
        }

        curCamPos += (desiredCam - curCamPos) * camLerp
        curTarget += (targetPos - curTarget) * (dt * (if (isFpvClip) 30.0f else 24.0f)).coerceIn(0.40f, 0.92f)
        lastCamPos = curCamPos

        Matrix.setLookAtM(
            viewMatrix, 0,
            curCamPos.x, curCamPos.y, curCamPos.z,
            curTarget.x, curTarget.y, curTarget.z,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
        synchronized(matrixLock) {
            Matrix.invertM(invVpMatrix, 0, vpMatrix, 0)
        }

        EnvironmentRenderer.clearColorFor(snap.environmentTheme)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        // 1. Atmospheric sky gradient (for outdoor themes only)
        if (!EnvironmentRenderer.isIndoor(snap.environmentTheme)) {
            GLES30.glDisable(GLES30.GL_DEPTH_TEST)
            GLES30.glUseProgram(skyProgram)
            GLES30.glBindVertexArray(skyVao)
            GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, 3)
            GLES30.glBindVertexArray(0)
            GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        }

        // 2. Active Career / Free-Climb 3D Environment
        val su = solidU ?: return
        GLES30.glUseProgram(solidProgram)
        setSolidGlobals(su, 1f)

        EnvironmentRenderer.renderBackdrop(
            theme = snap.environmentTheme,
            elapsedMs = snap.elapsedMs,
            worldWidth = field.worldWidth,
            worldHeight = field.worldHeight,
            drawBox = { pos, sx, sy, sz, r, g, b, rough ->
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, pos.x, pos.y, pos.z)
                Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
                drawSolidMesh(su, boxMesh!!, r, g, b, rough)
            },
            drawSphere = { pos, rad, r, g, b, rough ->
                drawSphere(su, pos, rad, r, g, b, rough)
            },
            drawCyl = { a, b, rad, r, g, bCol, rough ->
                drawCylSegment(su, a, b, rad, r, g, bCol, rough)
            },
            drawMountains = {
                val style = RockPhotoStyles.forRouteId(field.route.id)
                val mTex = getOrLoadRockPhotoTexture(style.primaryResId).takeIf { it != 0 } ?: textures.rockDetail
                // Far distant snow-capped alpine peaks (untextured atmospheric blue-white haze = faster!)
                su.bindNoTex()
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, -4.5f, 2.2f, -12.0f)
                Matrix.scaleM(modelMatrix, 0, 1.32f, 1.48f, 1.0f)
                drawSolidMesh(su, mountainMesh!!, 0.74f, 0.82f, 0.92f, 0.98f)
                // Mid-range sunlit limestone alpine ridges with photo rock texture
                su.bindWorldTex(mTex, 0.08f, 0.34f)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, 2.8f, 0.6f, -3.5f)
                Matrix.scaleM(modelMatrix, 0, 1.08f, 1.06f, 1.0f)
                drawSolidMesh(su, mountainMesh!!, 0.44f, 0.52f, 0.62f, 0.96f)
                // Near forested spruce foothills bridging valley into the mountain range
                su.bindNoTex()
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, -1.5f, -2.4f, 5.5f)
                Matrix.scaleM(modelMatrix, 0, 0.96f, 0.62f, 1.0f)
                drawSolidMesh(su, mountainMesh!!, 0.21f, 0.35f, 0.24f, 0.96f)
            },
            drawRockCliff = {
                renderRockCliff(field, state, snap)
                GLES30.glUseProgram(solidProgram)
                setSolidGlobals(su, 1f)
            },
            drawPine = { pos, scale ->
                drawPineTree(su, pos, scale)
            },
            drawCloud = { pos, scale ->
                drawCloud(su, pos, scale)
            },
            drawTriangulatedWall = { w, h, isLeadArena ->
                drawTriangulatedIndoorWall(su, w, h, isLeadArena)
            },
            drawEllipsoid = { pos, rx, ry, rz, r, g, b, rough ->
                drawEllipsoid(su, pos, rx, ry, rz, r, g, b, rough)
            },
            drawCone = { pos, rad, height, r, g, b, rough ->
                coneMesh?.let { cm ->
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, pos.x, pos.y, pos.z)
                    Matrix.scaleM(modelMatrix, 0, rad, height, rad)
                    drawSolidMesh(su, cm, r, g, b, rough)
                }
            },
            textures = textures,
            groundTexId = texGroundId,
            plantsTexId = texPlantsId,
            bindWorldTex = { id, scale, strength -> su.bindWorldTex(id, scale, strength) },
            bindNoTex = { su.bindNoTex() }
        )

        // 3. Indoor Multi-Route Holds, Hardware, Rope, Clipping Arc, Anatomical Character
        GLES30.glUseProgram(solidProgram)
        setSolidGlobals(su, 1f)
        su.bindNoTex()

        if (EnvironmentRenderer.isIndoor(snap.environmentTheme)) {
            val highlightId = if (state.hallBrowseMode) state.hallSelectedRouteId else snap.activeIndoorRouteId
            renderIndoorColoredHolds(su, field, snap, highlightId)
        }
        if (snap.hasRope && !state.hallBrowseMode) {
            renderQuickdrawsAndAnchor(su, field, snap)
            renderDynamicRope(su, field, snap)
        }
        if (!state.hallBrowseMode) {
            if (isFpvClip) {
                renderClipHandCloseUp(su, field, snap, state.characterVisual)
            } else {
                renderClimberHuman3D(su, field, snap, state.characterVisual, isFpvClip = false)
            }
        }

        // 4. Soft chalk / water splash particles
        if (snap.particles.isNotEmpty()) {
            GLES30.glEnable(GLES30.GL_BLEND)
            GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
            renderParticles(su, field, snap)
            GLES30.glDisable(GLES30.GL_BLEND)
        }
    }

    private fun renderRockCliff(field: RockSurfaceField, state: RenderOverlayState, snap: PhysicsSnapshot) {
        val ru = rockU ?: return
        GLES30.glUseProgram(rockProgram)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES30.glUniformMatrix4fv(ru.uMVP, 1, false, mvpMatrix, 0)
        GLES30.glUniformMatrix4fv(ru.uModel, 1, false, modelMatrix, 0)
        GLES30.glUniform3f(ru.uCamPos, lastCamPos.x, lastCamPos.y, lastCamPos.z)
        GLES30.glUniform3f(ru.uSunDir, sunDir.x, sunDir.y, sunDir.z)

        val lh = snap.limbs[LimbType.LEFT_HAND]?.position ?: snap.chest
        val rh = snap.limbs[LimbType.RIGHT_HAND]?.position ?: snap.chest
        GLES30.glUniform3f(ru.uClimberTorso, snap.chest.x, snap.chest.y, 0f)
        GLES30.glUniform3f(ru.uClimberLH, lh.x, lh.y, 0f)
        GLES30.glUniform3f(ru.uClimberRH, rh.x, rh.y, 0f)
        GLES30.glUniform1f(ru.uHeatmapAlpha, heatmapBlend)

        val bp = state.brushWorldPos
        GLES30.glUniform1f(ru.uBrushActive, if (state.brushActive && bp != null) 1f else 0f)
        if (bp != null) {
            GLES30.glUniform3f(ru.uBrushPos, bp.x, bp.y, bp.z)
        }
        GLES30.glUniform1f(ru.uBrushRadius, state.brushRadius)
        when (state.brushMode) {
            BrushMode.GRIP_PLUS -> GLES30.glUniform3f(ru.uBrushColor, 0.25f, 0.85f, 0.56f)
            BrushMode.GRIP_MINUS -> GLES30.glUniform3f(ru.uBrushColor, 0.88f, 0.36f, 0.30f)
            BrushMode.CHALK_ONLY -> GLES30.glUniform3f(ru.uBrushColor, 0.95f, 0.94f, 0.90f)
        }

        val dragLimb = snap.activeDragLimb?.let { snap.limbs[it] }
        if (dragLimb != null && !state.brushActive && !snap.ropeClip.isHoldingRope) {
            val s = field.sampleSurface(dragLimb.position.x, dragLimb.position.y)
            GLES30.glUniform1f(ru.uAimActive, 1f)
            GLES30.glUniform3f(ru.uAimPos, dragLimb.position.x, dragLimb.position.y, s.z)
            GLES30.glUniform1f(ru.uAimGrip, s.grip)
        } else {
            GLES30.glUniform1f(ru.uAimActive, 0f)
        }

        val style = RockPhotoStyles.forRouteId(field.route.id)
        val primaryTex = getOrLoadRockPhotoTexture(style.primaryResId)
        val secondaryTex = if (style.wetBaseHeight > 0.01f) getOrLoadRockPhotoTexture(style.secondaryResId) else primaryTex

        GLES30.glUniform1f(ru.uTexTileScale, style.tileScale)
        GLES30.glUniform1f(ru.uWetBaseHeight, style.wetBaseHeight)
        GLES30.glUniform1f(ru.uWetness, style.wetness)
        GLES30.glUniform1f(ru.uBumpStrength, style.bumpStrength)
        GLES30.glUniform3f(ru.uRockTint, style.tintR, style.tintG, style.tintB)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, primaryTex)
        GLES30.glUniform1i(ru.uRockTex, 0)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, gripTexId)
        GLES30.glUniform1i(ru.uGripTex, 1)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE2)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, secondaryTex)
        GLES30.glUniform1i(ru.uRockMixTex, 2)

        cliffMesh?.draw()
    }

    /**
     * Computes guaranteed rock-clearance Z positions across the ENTIRE quickdraw footprint
     * (hanger plate down past the lower bent-gate carabiner) so quickdraws NEVER sink inside ledges or bulges.
     * Returns Triple(zAtBolt, hangerPlateZ, lowerBinerCenterZ).
     */
    private fun envCacheKey(theme: EnvironmentTheme, bx: Float, by: Float): Long {
        val ix = (bx * 100f).toInt().toLong() and 0xFFFFFL
        val iy = (by * 100f).toInt().toLong() and 0xFFFFFL
        return (theme.ordinal.toLong() shl 40) or (ix shl 20) or iy
    }

    private fun quickdrawWallEnvelope(
        field: RockSurfaceField,
        theme: EnvironmentTheme,
        bx: Float,
        by: Float
    ): Triple<Float, Float, Float> {
        val key = envCacheKey(theme, bx, by)
        quickdrawEnvCache[key]?.let { return it }

        val zBolt = wallSurfaceZ(field, theme, bx, by)
        val result = if (EnvironmentRenderer.isIndoor(theme) || theme == EnvironmentTheme.PLAYGROUND_PYRAMID) {
            Triple(zBolt, zBolt + 0.024f, zBolt + 0.195f)
        } else {
            var maxNearBolt = zBolt
            var ox = -0.16f
            while (ox <= 0.161f) {
                var oy = -0.12f
                while (oy <= 0.101f) {
                    val wz = wallSurfaceZ(field, theme, bx + ox, by + oy)
                    if (wz > maxNearBolt) maxNearBolt = wz
                    oy += 0.075f
                }
                ox += 0.08f
            }
            var maxLower = maxNearBolt
            ox = -0.18f
            while (ox <= 0.181f) {
                var oy = -0.38f
                while (oy <= -0.139f) {
                    val wz = wallSurfaceZ(field, theme, bx + ox, by + oy)
                    if (wz > maxLower) maxLower = wz
                    oy += 0.08f
                }
                ox += 0.09f
            }
            val hangerZ = maxOf(zBolt + 0.085f, maxNearBolt + 0.075f, maxLower - 0.015f)
            val lowerZ = maxOf(hangerZ + 0.165f, maxLower + 0.22f)
            Triple(zBolt, hangerZ, lowerZ)
        }
        quickdrawEnvCache[key] = result
        return result
    }

    /**
     * Exact articulated rigid-chain pendulum center for the lower cobalt-blue carabiner.
     * Both the dogbone sling and lower carabiner hang from the SAME rotated upper-biner pivot,
     * eliminating gaps, shearing, or stretching during Klipp-Modus!
     */
    private fun quickdrawChainPose(
        field: RockSurfaceField,
        snap: PhysicsSnapshot,
        bx: Float,
        by: Float,
        qScale: Float,
        isTarget: Boolean
    ): Triple<Vec3, Vec3, Vec3> {
        val (_, hangerZ, lowerZ) = quickdrawWallEnvelope(field, snap.environmentTheme, bx, by)
        val swingDeg = if (isTarget) snap.ropeClip.binerSwingAngleDeg else 0f
        val pitchDeg = if (isTarget) snap.ropeClip.binerPitchDeg else 0f
        val sr = Math.toRadians(swingDeg.toDouble()).toFloat()
        // Negate pitchDeg around +X so downward arm swings FORWARD (+Z toward camera), never into rock
        val pr = Math.toRadians(-pitchDeg.toDouble()).toFloat()
        val cs = cos(sr); val ss = sin(sr)
        val cp = cos(pr); val sp = sin(pr)

        val eyePivot = Vec3(bx, by - 0.016f * qScale, hangerZ + 0.056f * qScale)
        // Upper carabiner sits slightly tilted downward & forward from the steel hanger eye
        val topRest = Vec3(0f, -0.058f * qScale, (lowerZ - eyePivot.z) * 0.22f)
        val uSr = Math.toRadians((swingDeg * 0.28f).toDouble()).toFloat()
        val uPr = Math.toRadians((-pitchDeg * 0.24f).toDouble()).toFloat()
        val ucs = cos(uSr); val uss = sin(uSr)
        val ucp = cos(uPr); val usp = sin(uPr)
        val ty1 = topRest.y * ucp - topRest.z * usp
        val tz1 = topRest.y * usp + topRest.z * ucp
        val topBinerCenter = eyePivot + Vec3(topRest.x * ucs - ty1 * uss, topRest.x * uss + ty1 * ucs, tz1)

        // Exact lower loop of the upper carabiner -> origin of the rigid dogbone + lower carabiner pendulum!
        val slingTopOffset = Vec3(0f, -0.056f * qScale, 0.008f * qScale)
        val sy1 = slingTopOffset.y * ucp - slingTopOffset.z * usp
        val sz1 = slingTopOffset.y * usp + slingTopOffset.z * ucp
        val slingTop = topBinerCenter + Vec3(slingTopOffset.x * ucs - sy1 * uss, slingTopOffset.x * uss + sy1 * ucs, sz1)

        // Rigid pendulum length from upper basket down through the cream striped webbing into lower basket
        val slingLen = 0.136f * qScale
        val binerDrop = slingLen + 0.064f * qScale
        val dzBase = (lowerZ - slingTop.z).coerceAtLeast(0.01f)
        val dropRest = Vec3(0f, -binerDrop, dzBase * 0.45f)
        val dy1 = dropRest.y * cp - dropRest.z * sp
        val dz1 = (dropRest.y * sp + dropRest.z * cp).coerceAtLeast(dropRest.z - 0.008f)
        val lowerCenter = slingTop + Vec3(dropRest.x * cs - dy1 * ss, dropRest.x * ss + dy1 * cs, dz1)

        return Triple(topBinerCenter, slingTop, lowerCenter)
    }

    private fun quickdrawLowerCenter(
        field: RockSurfaceField,
        snap: PhysicsSnapshot,
        bx: Float,
        by: Float,
        isTarget: Boolean
    ): Vec3 {
        val isFpvClip = snap.ropeClip.isHoldingRope
        val qScale = if (isTarget && isFpvClip) 1.38f else if (isTarget) 1.18f else 1.08f
        return quickdrawChainPose(field, snap, bx, by, qScale, isTarget).third
    }

    private fun renderQuickdrawsAndAnchor(su: SolidUniforms, field: RockSurfaceField, snap: PhysicsSnapshot) {
        val targetBoltId = snap.ropeClip.nearbyBoltId
        val isFpvClip = snap.ropeClip.isHoldingRope
        val hasSiblings = snap.route.companionBolts.isNotEmpty()
        val mainCount = snap.route.bolts.size
        val totalCount = mainCount + if (hasSiblings) snap.route.companionBolts.size else 0
        for (bi in 0 until totalCount) {
            val isSiblingRoute = bi >= mainCount
            val bolt = if (isSiblingRoute) snap.route.companionBolts[bi - mainCount] else snap.route.bolts[bi]
            val (zBolt, hangerZ, _) = quickdrawWallEnvelope(field, snap.environmentTheme, bolt.x, bolt.y)
            val isClipped = !isSiblingRoute && bolt.id in snap.clippedBoltIds
            val snapBoltPos = snap.ropeClip.clippedSnapBoltPos
            val isSnapTarget = !isSiblingRoute &&
                snap.ropeClip.clipSnapConfirmTimer > 0f &&
                snapBoltPos != null &&
                kotlin.math.abs(bolt.x - snapBoltPos.x) < 0.02f &&
                kotlin.math.abs(bolt.y - snapBoltPos.y) < 0.02f
            val isTarget = (!isSiblingRoute && bolt.id == targetBoltId && !isClipped) || isSnapTarget
            val gateOnRight = if (isTarget) snap.ropeClip.quickdrawGateOnRight else ((bolt.id.hashCode() and 1) == 0)
            val gateSign = if (gateOnRight) 1f else -1f

            if (bolt.isAnchor) {
                val aKey = envCacheKey(snap.environmentTheme, bolt.x, bolt.y)
                val maxAnchorEnv = anchorEnvCache.getOrPut(aKey) {
                    var mx = zBolt
                    var ox = -0.24f
                    while (ox <= 0.241f) {
                        var oy = -0.32f
                        while (oy <= 0.101f) {
                            val wz = wallSurfaceZ(field, snap.environmentTheme, bolt.x + ox, bolt.y + oy)
                            if (wz > mx) mx = wz
                            oy += 0.14f
                        }
                        ox += 0.12f
                    }
                    mx
                }
                val az = maxAnchorEnv + 0.095f
                val leftWallZ = wallSurfaceZ(field, snap.environmentTheme, bolt.x - 0.14f, bolt.y)
                val rightWallZ = wallSurfaceZ(field, snap.environmentTheme, bolt.x + 0.14f, bolt.y)
                su.bindNoTex()
                drawCylSegment(su, Vec3(bolt.x - 0.14f, bolt.y, leftWallZ - 0.04f), Vec3(bolt.x - 0.14f, bolt.y, az + 0.055f), 0.018f, 0.64f, 0.67f, 0.72f, 0.24f)
                drawCylSegment(su, Vec3(bolt.x + 0.14f, bolt.y, rightWallZ - 0.04f), Vec3(bolt.x + 0.14f, bolt.y, az + 0.055f), 0.018f, 0.64f, 0.67f, 0.72f, 0.24f)
                drawSphere(su, Vec3(bolt.x - 0.14f, bolt.y, az + 0.055f), 0.058f, 0.80f, 0.82f, 0.85f, 0.14f)
                drawSphere(su, Vec3(bolt.x + 0.14f, bolt.y, az + 0.055f), 0.058f, 0.80f, 0.82f, 0.85f, 0.14f)
                drawCylSegment(su, Vec3(bolt.x - 0.14f, bolt.y, az + 0.055f), Vec3(bolt.x, bolt.y - 0.20f, az + 0.135f), 0.020f, 0.74f, 0.76f, 0.80f, 0.18f)
                drawCylSegment(su, Vec3(bolt.x + 0.14f, bolt.y, az + 0.055f), Vec3(bolt.x, bolt.y - 0.20f, az + 0.135f), 0.020f, 0.74f, 0.76f, 0.80f, 0.18f)
                val ringR = if (isTarget) 0.098f else 0.078f
                drawSphere(
                    su, Vec3(bolt.x, bolt.y - 0.22f, az + 0.145f), ringR,
                    if (isClipped) 0.24f else if (isSiblingRoute) 0.65f else 0.94f,
                    if (isClipped) 0.78f else if (isSiblingRoute) 0.68f else 0.72f,
                    if (isClipped) 0.45f else if (isSiblingRoute) 0.72f else 0.24f,
                    0.18f
                )
            } else if (isSiblingRoute) {
                su.bindNoTex()
                val hanger = Vec3(bolt.x, bolt.y, hangerZ + 0.01f)
                drawCylSegment(su, Vec3(bolt.x, bolt.y, zBolt - 0.04f), hanger, 0.013f, 0.58f, 0.61f, 0.65f, 0.28f)
                drawEllipsoid(su, hanger, 0.044f, 0.032f, 0.016f, 0.66f, 0.69f, 0.72f, 0.22f)
                drawSphere(su, hanger + Vec3(0f, 0f, 0.015f), 0.016f, 0.46f, 0.48f, 0.52f, 0.26f)
            } else {
                // Authentic sport-climbing Expressschlinge modeled directly after the user's photo:
                // Warm stainless teardrop hanger + hex nut, cobalt-blue forged D-carabiners,
                // straight/bent polished silver gates, and off-white striped sewn webbing!
                val qScale = if (isTarget && isFpvClip) 1.38f else if (isTarget) 1.18f else 1.08f
                val hangerPlate = Vec3(bolt.x, bolt.y, hangerZ)
                val swingDeg = if (isTarget) snap.ropeClip.binerSwingAngleDeg else 0f
                val pitchDeg = if (isTarget) snap.ropeClip.binerPitchDeg else 0f
                val twistYawDeg = -swingDeg * 0.30f
                val (topBinerCenter, slingTop, lowerCenter) = quickdrawChainPose(field, snap, bolt.x, bolt.y, qScale, isTarget)

                su.bindNoTex()
                // Stainless expansion stud anchoring the hanger back into the rock behind any ledge
                if (hangerZ > zBolt + 0.018f) {
                    drawCylSegment(
                        su,
                        Vec3(bolt.x, bolt.y, zBolt - 0.05f),
                        hangerPlate + Vec3(0f, 0f, 0.004f),
                        0.015f * qScale, 0.66f, 0.65f, 0.62f, 0.28f
                    )
                }

                // 1. Brushed warm-titanium teardrop hanger plate, washer, 6-sided hex nut & D-eye
                drawEllipsoid(su, hangerPlate, 0.042f * qScale, 0.048f * qScale, 0.010f * qScale, 0.72f, 0.70f, 0.64f, 0.26f)
                drawCylSegment(
                    su,
                    hangerPlate + Vec3(0f, 0.012f * qScale, 0.004f),
                    hangerPlate + Vec3(0f, 0.012f * qScale, 0.015f * qScale),
                    0.022f * qScale, 0.78f, 0.76f, 0.70f, 0.20f
                )
                hexNutMesh?.let { nut ->
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, hangerPlate.x, hangerPlate.y + 0.012f * qScale, hangerPlate.z + 0.016f * qScale)
                    Matrix.rotateM(modelMatrix, 0, 90f, 1f, 0f, 0f)
                    Matrix.scaleM(modelMatrix, 0, 0.016f * qScale, 0.014f * qScale, 0.016f * qScale)
                    drawSolidMesh(su, nut, 0.80f, 0.77f, 0.68f, 0.18f)
                }
                drawSphere(su, hangerPlate + Vec3(0f, 0.012f * qScale, 0.029f * qScale), 0.009f * qScale, 0.56f, 0.55f, 0.52f, 0.24f)
                boltHangerEyeMesh?.let { eye ->
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, hangerPlate.x, hangerPlate.y - 0.012f * qScale, hangerPlate.z + 0.004f)
                    Matrix.scaleM(modelMatrix, 0, qScale, qScale, qScale)
                    drawSolidMesh(su, eye, 0.76f, 0.76f, 0.74f, 0.18f)
                }

                // 2. Upper anodized deep cobalt-blue D-carabiner + straight polished silver gate
                val upperRotY = (if (gateSign > 0f) 0f else 180f) + twistYawDeg * 0.35f
                val upperSwing = swingDeg * 0.28f
                val upperPitch = -pitchDeg * 0.24f
                upperBinerFrameMesh?.let { frame ->
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, topBinerCenter.x, topBinerCenter.y, topBinerCenter.z)
                    Matrix.rotateM(modelMatrix, 0, upperSwing, 0f, 0f, 1f)
                    Matrix.rotateM(modelMatrix, 0, upperPitch, 1f, 0f, 0f)
                    Matrix.rotateM(modelMatrix, 0, upperRotY, 0f, 1f, 0f)
                    Matrix.scaleM(modelMatrix, 0, 0.94f * qScale, 0.94f * qScale, 0.94f * qScale)
                    drawSolidMesh(su, frame, 0.09f, 0.18f, 0.62f, 0.15f)
                }
                upperBinerGateMesh?.let { gate ->
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, topBinerCenter.x, topBinerCenter.y, topBinerCenter.z)
                    Matrix.rotateM(modelMatrix, 0, upperSwing, 0f, 0f, 1f)
                    Matrix.rotateM(modelMatrix, 0, upperPitch, 1f, 0f, 0f)
                    Matrix.rotateM(modelMatrix, 0, upperRotY, 0f, 1f, 0f)
                    Matrix.scaleM(modelMatrix, 0, 0.94f * qScale, 0.94f * qScale, 0.94f * qScale)
                    drawSolidMesh(su, gate, 0.85f, 0.88f, 0.92f, 0.12f)
                }

                // 3. Flat off-white sewn nylon dogbone sling with 3 dark stripes + 4 black bar-tacks!
                val sRad = Math.toRadians(swingDeg.toDouble()).toFloat()
                val pRad = Math.toRadians((-pitchDeg).toDouble()).toFloat()
                val sCos = cos(sRad); val sSin = sin(sRad)
                val pCos = cos(pRad); val pSin = sin(pRad)
                val topLoopY = 0.064f * qScale
                val loopY1 = topLoopY * pCos
                val loopZ1 = topLoopY * pSin
                val slingBot = lowerCenter + Vec3(-loopY1 * sSin, loopY1 * sCos, loopZ1)
                val slingMid = (slingTop + slingBot) * 0.5f
                val slingVec = slingTop - slingBot
                val slingLen = slingVec.length().coerceAtLeast(0.08f)
                val slingDir = slingVec * (1f / slingLen)
                val slingTiltXDeg = Math.toDegrees(kotlin.math.atan2(slingVec.z.toDouble(), slingVec.y.toDouble().coerceAtLeast(0.02))).toFloat()
                val slingTiltZDeg = (-Math.toDegrees(kotlin.math.atan2(slingVec.x.toDouble(), slingVec.y.toDouble().coerceAtLeast(0.02)))).toFloat()
                val slingScaleY = slingLen / 0.144f

                su.bindUvTex(textures.dogboneSling, 1.0f, 0.96f)
                dogboneSlingMesh?.let { sling ->
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, slingMid.x, slingMid.y, slingMid.z)
                    Matrix.rotateM(modelMatrix, 0, slingTiltZDeg, 0f, 0f, 1f)
                    Matrix.rotateM(modelMatrix, 0, slingTiltXDeg, 1f, 0f, 0f)
                    Matrix.rotateM(modelMatrix, 0, twistYawDeg * 0.45f, 0f, 1f, 0f)
                    Matrix.scaleM(modelMatrix, 0, qScale * 1.04f, slingScaleY, qScale * 1.04f)
                    // Subtle tint shifts toward fresh mint-cream once clipped for crisp gameplay clarity
                    val tr = if (isClipped) 0.80f else 0.98f
                    val tg = if (isClipped) 0.96f else 0.97f
                    val tb = if (isClipped) 0.84f else 0.93f
                    drawSolidMesh(su, sling, tr, tg, tb, 0.90f)
                }
                su.bindNoTex()
                // Compact dark-charcoal rubber keeper collar holding the lower carabiner neatly aligned
                drawCylSegment(
                    su,
                    slingBot + slingDir * (0.015f * qScale),
                    slingBot - slingDir * (0.012f * qScale),
                    0.016f * qScale, 0.14f, 0.15f, 0.18f, 0.84f
                )

                // 4. Lower forged cobalt-blue rope carabiner + curved ergonomic bent silver gate!
                val metalR = if (isClipped) 0.16f else 0.10f
                val metalG = if (isClipped) 0.72f else 0.21f
                val metalB = if (isClipped) 0.46f else 0.68f
                val gR = if (isClipped) 0.84f else 0.88f
                val gG = if (isClipped) 0.96f else 0.90f
                val gB = if (isClipped) 0.88f else 0.94f
                val lowerRotY = (if (gateSign > 0f) 0f else 180f) + twistYawDeg
                val openAngleDeg = if (isTarget && isFpvClip) snap.ropeClip.gateOpenAngleDeg.coerceIn(0f, 36f) else 0f

                lowerBinerFrameMesh?.let { frame ->
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, lowerCenter.x, lowerCenter.y, lowerCenter.z)
                    Matrix.rotateM(modelMatrix, 0, swingDeg, 0f, 0f, 1f)
                    Matrix.rotateM(modelMatrix, 0, -pitchDeg, 1f, 0f, 0f)
                    Matrix.rotateM(modelMatrix, 0, lowerRotY, 0f, 1f, 0f)
                    Matrix.scaleM(modelMatrix, 0, qScale, qScale, qScale)
                    drawSolidMesh(su, frame, metalR, metalG, metalB, 0.13f)
                }
                lowerBinerGateMesh?.let { gate ->
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, lowerCenter.x, lowerCenter.y, lowerCenter.z)
                    Matrix.rotateM(modelMatrix, 0, swingDeg, 0f, 0f, 1f)
                    Matrix.rotateM(modelMatrix, 0, -pitchDeg, 1f, 0f, 0f)
                    Matrix.rotateM(modelMatrix, 0, lowerRotY, 0f, 1f, 0f)
                    if (openAngleDeg != 0f) {
                        val hx = 0.033f * qScale
                        val hy = -0.044f * qScale
                        Matrix.translateM(modelMatrix, 0, hx, hy, 0f)
                        Matrix.rotateM(modelMatrix, 0, openAngleDeg, 0f, 0f, 1f)
                        Matrix.translateM(modelMatrix, 0, -hx, -hy, 0f)
                    }
                    Matrix.scaleM(modelMatrix, 0, qScale, qScale, qScale)
                    drawSolidMesh(su, gate, gR, gG, gB, 0.12f)
                }
                // Hinge pin & keylock nose rivets locked onto the swinging rotated carabiner frame
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, lowerCenter.x, lowerCenter.y, lowerCenter.z)
                Matrix.rotateM(modelMatrix, 0, swingDeg, 0f, 0f, 1f)
                Matrix.rotateM(modelMatrix, 0, -pitchDeg, 1f, 0f, 0f)
                Matrix.rotateM(modelMatrix, 0, lowerRotY, 0f, 1f, 0f)
                Matrix.translateM(modelMatrix, 0, 0.033f * qScale, -0.045f * qScale, 0f)
                Matrix.scaleM(modelMatrix, 0, 0.0086f * qScale, 0.0086f * qScale, 0.0086f * qScale)
                drawSolidMesh(su, sphereMesh!!, 0.16f, 0.18f, 0.22f, 0.20f)

                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, lowerCenter.x, lowerCenter.y, lowerCenter.z)
                Matrix.rotateM(modelMatrix, 0, swingDeg, 0f, 0f, 1f)
                Matrix.rotateM(modelMatrix, 0, -pitchDeg, 1f, 0f, 0f)
                Matrix.rotateM(modelMatrix, 0, lowerRotY, 0f, 1f, 0f)
                Matrix.translateM(modelMatrix, 0, 0.035f * qScale, 0.046f * qScale, 0f)
                Matrix.scaleM(modelMatrix, 0, 0.0084f * qScale, 0.0084f * qScale, 0.0084f * qScale)
                drawSolidMesh(su, sphereMesh!!, metalR * 1.15f, metalG * 1.15f, metalB, 0.14f)
            }
        }
    }

    private fun renderIndoorColoredHolds(
        su: SolidUniforms,
        field: RockSurfaceField,
        snap: PhysicsSnapshot,
        activeId: String?
    ) {
        val maxY = field.worldHeight - 0.25f
        for (route in IndoorRoutes.allRoutes) {
            val isActive = (activeId == null) || (route.id == activeId)
            val dim = if (isActive) 1.0f else 0.48f
            val r = (if (isActive) route.r else route.r * dim + 0.18f).coerceIn(0f, 1f)
            val g = (if (isActive) route.g else route.g * dim + 0.18f).coerceIn(0f, 1f)
            val b = (if (isActive) route.b else route.b * dim + 0.18f).coerceIn(0f, 1f)
            for (hold in route.holds) {
                if (hold.y > maxY) continue
                val wz = wallSurfaceZ(field, snap.environmentTheme, hold.x, hold.y)
                val sx = hold.width * 0.44f
                val sy = hold.height * 0.44f
                val sz = when (hold.type) {
                    HoldType.JUG -> 0.115f
                    HoldType.LEDGE -> 0.088f
                    HoldType.PINCH -> 0.098f
                    HoldType.SLOPER -> 0.096f
                    HoldType.OVERHANG_HOLD -> 0.090f
                    HoldType.CRIMP -> 0.056f
                    HoldType.FOOTHOLD -> 0.048f
                }
                val mesh = when (hold.type) {
                    HoldType.JUG -> jugMesh
                    HoldType.LEDGE -> ledgeMesh
                    HoldType.PINCH -> pinchMesh
                    HoldType.CRIMP -> crimpMesh
                    HoldType.SLOPER -> sloperMesh
                    HoldType.FOOTHOLD -> footholdMesh
                    HoldType.OVERHANG_HOLD -> sidepullMesh
                } ?: continue

                // Subtle tight dark contact AO shadow rim tucked behind the hold (NO ugly white sticker halos!)
                su.bindNoTex()
                drawEllipsoid(
                    su,
                    Vec3(hold.x, hold.y - 0.012f, wz + 0.004f),
                    sx * 1.05f,
                    sy * 1.05f,
                    0.012f,
                    0.08f,
                    0.09f,
                    0.11f,
                    0.96f
                )

                // Draw real sculpted 3D hold with grainy polyurethane texture & chalk dust
                su.bindWorldTex(textures.holdResin, 2.8f, 0.58f)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, hold.x, hold.y, wz + 0.006f)
                if (hold.rotationDeg != 0f) {
                    Matrix.rotateM(modelMatrix, 0, hold.rotationDeg, 0f, 0f, 1f)
                }
                Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
                val roughness = if (hold.type == HoldType.SLOPER) 0.48f else 0.72f
                drawSolidMesh(su, mesh, r, g, b, roughness)

                // Subtle metallic recessed hex-bolt socket inside the hold center
                su.bindNoTex()
                drawSphere(su, Vec3(hold.x, hold.y, wz + sz * 0.72f), 0.013f, 0.24f, 0.26f, 0.29f, 0.22f)
            }
        }
        su.bindNoTex()
    }

    private fun renderDynamicRope(su: SolidUniforms, field: RockSurfaceField, snap: PhysicsSnapshot) {
        val coreSag = (1f - snap.coreTension) * 0.18f
        val hangSwing = if (snap.isHangingFromRope || snap.phase == ClimbPhase.FALLING || snap.phase == ClimbPhase.CAUGHT_ON_ROPE) {
            snap.wallSwingOffset
        } else 0f
        val pelvisEnvZ = maxOf(
            wallSurfaceZ(field, snap.environmentTheme, snap.pelvis.x, snap.pelvis.y),
            wallSurfaceZ(field, snap.environmentTheme, snap.pelvis.x - 0.18f, snap.pelvis.y),
            wallSurfaceZ(field, snap.environmentTheme, snap.pelvis.x + 0.18f, snap.pelvis.y),
            wallSurfaceZ(field, snap.environmentTheme, snap.chest.x, snap.chest.y)
        )
        val pelvisZ = (smoothPelvisZ ?: (pelvisEnvZ + 0.36f + coreSag + hangSwing)).coerceAtLeast(pelvisEnvZ + 0.30f)
        val tieIn = Vec3(snap.pelvis.x, snap.pelvis.y, pelvisZ)
        val tSec = snap.elapsedMs * 0.001f

        val taut = snap.ropeTension > 0.18f
        val rCol = if (taut) 0.96f else 0.88f
        val gCol = if (taut) 0.54f else 0.38f
        val bCol = if (taut) 0.22f else 0.16f

        val ropeTex = if (EnvironmentRenderer.isIndoor(snap.environmentTheme)) textures.ropeIndoor else textures.ropeOutdoor
        su.bindUvTex(ropeTex, 2.2f, 0.85f)

        if (snap.isTopRope) {
            // Top-Rope: seamless continuous braided strand up through top pulley and back down to belay side
            val anchor = snap.route.bolts.firstOrNull { it.isAnchor } ?: snap.route.bolts.lastOrNull()
            if (anchor != null) {
                val az = wallSurfaceZ(field, snap.environmentTheme, anchor.x, anchor.y) + 0.15f
                val pulley = Vec3(anchor.x, anchor.y - 0.16f, az)
                su.bindNoTex()
                drawSphere(su, pulley, 0.062f, 0.88f, 0.72f, 0.22f, 0.18f)
                su.bindUvTex(ropeTex, 1.0f, 0.88f)
                val swayX = if (taut) 0f else sin(tSec * 1.9f) * 0.024f
                val climberMid = (tieIn + pulley) * 0.5f + Vec3(swayX, 0f, if (taut) 0.01f else 0.09f)
                val belayFoot = Vec3(anchor.x + 0.62f, 0.05f, wallSurfaceZ(field, snap.environmentTheme, anchor.x, 0.1f) + 0.52f)
                val belayMid = (pulley + belayFoot) * 0.5f + Vec3(0.06f + swayX * 0.8f, -0.05f, 0.10f)
                val ropeData = MeshBuilders.buildSmoothRopeTube(
                    controlPoints = listOf(tieIn, climberMid, pulley, belayMid, belayFoot),
                    radius = 0.012f,
                    radialSlices = 8,
                    subdivisionsPerSpan = 5,
                    uvRepeatPerMeter = 7.0f
                )
                drawDynamicRopeMesh(su, topRopeMesh, ropeData, rCol, gCol, bCol, 0.78f)
            }
            su.bindNoTex()
            return
        }

        if (snap.route.id != cachedClippedRouteId || snap.clippedBoltIds != cachedClippedIds) {
            cachedClippedRouteId = snap.route.id
            cachedClippedIds = snap.clippedBoltIds
            cachedClippedBolts = snap.route.bolts.filter { it.id in snap.clippedBoltIds }.sortedByDescending { it.y }
        }
        val clipped = cachedClippedBolts
        val holdLimb = snap.ropeClip.holdingRopeLimb
        val hand3 = holdLimb?.let { hl ->
            val hp = snap.limbs[hl]?.position ?: snap.chest
            smoothLimbTip[hl] ?: Vec3(hp.x, hp.y, wallSurfaceZ(field, snap.environmentTheme, hp.x, hp.y) + 0.19f)
        }
        val snapBolt = snap.ropeClip.clippedSnapBoltPos
        val snapConfirm = snap.ropeClip.clipSnapConfirmTimer > 0f && holdLimb == null && snapBolt != null
        val clipApex3 = when {
            holdLimb != null -> {
                val tip2 = snap.ropeClip.clipRopeTip
                val binerBolt = snap.ropeClip.nearbyBoltPos
                val bz = binerBolt?.let { quickdrawLowerCenter(field, snap, it.x, it.y, isTarget = true).z }
                    ?: (hand3?.z ?: (pelvisZ + 0.04f))
                if (tip2 != null) {
                    Vec3(tip2.x, tip2.y, bz)
                } else if (hand3 != null) {
                    Vec3(hand3.x, hand3.y + 0.145f, bz)
                } else null
            }
            snapConfirm -> {
                val lc = quickdrawLowerCenter(field, snap, snapBolt.x, snapBolt.y, isTarget = true)
                // Resting cleanly inside the swinging lower basket right after the click!
                Vec3(lc.x - 0.008f, lc.y - 0.088f, lc.z)
            }
            else -> null
        }

        // During clipping mode, draw ONE continuous stiff-yet-flexible climbing rope bight anchored down to the climber!
        val anchorPts = if ((holdLimb != null || snapConfirm) && clipApex3 != null) {
            val gateSign = if (snap.ropeClip.quickdrawGateOnRight) 1f else -1f
            val baseX = clipApex3.x
            val apexY = clipApex3.y
            val apexZ = clipApex3.z
            val flexX = if (snapConfirm) 0f else snap.ropeClip.ropeFlexOffsetX
            val flexY = if (snapConfirm) 0f else snap.ropeClip.ropeFlexOffsetY
            val handY = apexY - 0.145f - flexY * 0.6f
            val baseZ = maxOf(apexZ + 0.02f, pelvisZ)
            val tieX = if (snapConfirm) tieIn.x else (baseX * 0.55f + tieIn.x * 0.45f)
            val tieY = minOf(handY - 0.80f, tieIn.y + 0.05f)
            mutableListOf(
                Vec3(tieX - gateSign * 0.032f, tieY, baseZ),
                Vec3(baseX - flexX * 0.90f - gateSign * 0.052f, handY - 0.36f, baseZ * 0.55f + apexZ * 0.45f),
                Vec3(baseX - flexX * 0.45f - gateSign * 0.022f, handY - 0.04f, apexZ + 0.010f),
                Vec3(baseX - flexX * 0.20f - gateSign * 0.018f, handY + 0.045f, apexZ + 0.004f),
                Vec3(baseX - gateSign * 0.018f, apexY - 0.042f, apexZ + 0.002f),
                clipApex3,
                Vec3(baseX + gateSign * 0.018f, apexY - 0.042f, apexZ + 0.002f),
                Vec3(baseX - flexX * 0.20f + gateSign * 0.018f, handY + 0.045f, apexZ + 0.004f),
                Vec3(baseX - flexX * 0.45f + gateSign * 0.022f, handY - 0.04f, apexZ + 0.010f),
                Vec3(baseX - flexX * 0.90f + gateSign * 0.052f, handY - 0.36f, baseZ * 0.55f + apexZ * 0.45f),
                Vec3(tieX + gateSign * 0.032f, tieY, baseZ)
            )
        } else {
            val pts = mutableListOf(tieIn)
            for (b in clipped) {
                val (_, _, bLowerZ) = quickdrawWallEnvelope(field, snap.environmentTheme, b.x, b.y)
                pts += Vec3(b.x, b.y - 0.245f, bLowerZ)
            }
            val groundX = clipped.lastOrNull()?.x ?: snap.pelvis.x
            val groundZ = if (snap.isStandingOnGround) {
                pelvisZ
            } else {
                wallSurfaceZ(field, snap.environmentTheme, groundX, 0.1f) + 0.56f
            }
            pts += Vec3(groundX + 0.10f, 0.02f, groundZ)
            pts
        }

        // Smooth catenary control points with subtle natural light sway on slack spans
        val ctrlPts = mutableListOf<Vec3>()
        if ((holdLimb != null || snapConfirm) && clipApex3 != null) {
            ctrlPts += anchorPts
        } else {
            for (i in 0 until anchorPts.size - 1) {
                val a = anchorPts[i]
                val b = anchorPts[i + 1]
                if (i == 0) ctrlPts += a
                val spanLen = (b - a).length()
                val sagAmt = if (taut) 0.015f else (spanLen * 0.075f).coerceIn(0.04f, 0.20f)
                val swayAmt = if (taut) 0.0f else (spanLen * 0.014f).coerceIn(0.012f, 0.036f)
                val swayX = sin(tSec * 2.0f + i * 1.35f) * swayAmt
                val swayZ = cos(tSec * 1.65f + i * 0.95f) * swayAmt * 0.55f
                val m1 = Vec3(
                    a.x + (b.x - a.x) * 0.33f + swayX * 0.8f,
                    a.y + (b.y - a.y) * 0.33f - sagAmt * 0.82f,
                    a.z + (b.z - a.z) * 0.33f + sagAmt * 0.38f + swayZ * 0.7f
                )
                val m2 = Vec3(
                    a.x + (b.x - a.x) * 0.67f + swayX,
                    a.y + (b.y - a.y) * 0.67f - sagAmt * 0.82f,
                    a.z + (b.z - a.z) * 0.67f + sagAmt * 0.38f + swayZ
                )
                ctrlPts += m1
                ctrlPts += m2
                ctrlPts += b
            }
        }

        su.bindUvTex(ropeTex, 1.0f, 0.90f)
        val mainTube = MeshBuilders.buildSmoothRopeTube(
            controlPoints = ctrlPts,
            radius = 0.0125f,
            radialSlices = if (holdLimb != null || snapConfirm) 8 else 7,
            subdivisionsPerSpan = if (holdLimb != null || snapConfirm) 6 else 4,
            uvRepeatPerMeter = 7.5f
        )
        drawDynamicRopeMesh(su, mainRopeMesh, mainTube, rCol, gCol, bCol, 0.80f)

        // Show harness tie-in figure-eight knot only outside clip mode (when climber is visible!)
        if (holdLimb == null && !snapConfirm) {
            su.bindNoTex()
            drawSphere(su, tieIn, 0.024f, rCol * 0.92f, gCol * 0.92f, bCol * 0.92f, 0.82f)
        }
    }

    /**
     * Renders the crisp close-up hand (with 4 distinct curled fingers & opposable thumb) firmly
     * gripping the stiff climbing rope loop inside Klipp-Modus so the player sees their own hand
     * pushing the rope tip from outside to inside against the carabiner gate!
     */
    private fun renderClipHandCloseUp(
        su: SolidUniforms,
        field: RockSurfaceField,
        snap: PhysicsSnapshot,
        visual: CharacterVisualProfile?
    ) {
        val holdLimb = snap.ropeClip.holdingRopeLimb ?: return
        val tip2 = snap.ropeClip.clipRopeTip ?: return
        val binerBolt = snap.ropeClip.nearbyBoltPos ?: return
        val lc = quickdrawLowerCenter(field, snap, binerBolt.x, binerBolt.y, isTarget = true)
        val bz = lc.z
        val flexX = snap.ropeClip.ropeFlexOffsetX
        val flexY = snap.ropeClip.ropeFlexOffsetY
        val tremor = snap.ropeClip.clipTremorFactor
        val tSec = snap.elapsedMs * 0.001f
        val wristJitterX = sin(tSec * 24f) * tremor * 0.005f
        val wristJitterY = cos(tSec * 28f) * tremor * 0.004f
        val handCenter = Vec3(
            tip2.x - flexX * 0.6f + wristJitterX,
            tip2.y - 0.145f - flexY * 0.5f + wristJitterY,
            bz + 0.028f
        )
        // Tilt wrist naturally toward the carabiner gate & rope bow for realistic thumb-push leverage
        val toBinerX = lc.x - handCenter.x
        val toBinerY = (lc.y - handCenter.y).coerceAtLeast(0.06f)
        val approachAngle = Math.toDegrees(kotlin.math.atan2(toBinerX.toDouble(), toBinerY.toDouble())).toFloat()
        val wristRotZDeg = (-approachAngle * 0.36f - snap.ropeClip.binerSwingAngleDeg * 0.55f + flexX * 140f).coerceIn(-26f, 26f)

        val pal = LowPolyCharacterRenderer.resolvePalette(
            characterId = visual?.characterId,
            appearance = visual?.appearance,
            stage = visual?.lifeStage,
            fallbackHasHarness = true
        )
        val ls = snap.limbs[holdLimb]
        val hr: Float; val hg: Float; val hb: Float
        when {
            ls?.isShaking == true || ls?.hasShakeBoost == true -> { hr = 0.94f; hg = 0.76f; hb = 0.34f }
            ls?.isLowStamina == true -> { hr = 0.86f; hg = 0.34f; hb = 0.28f }
            else -> { hr = pal.skinR * 1.03f; hg = pal.skinG * 1.03f; hb = pal.skinB * 1.04f }
        }
        val hs = visual?.heightScale?.coerceIn(0.58f, 1.14f) ?: 1.0f
        val pelvisBulk = 0.76f + hs * 0.28f
        val isLeft = holdLimb.isLeft

        su.bindWorldTex(texSkinId, 5.5f, 0.62f)
        GLES30.glUniform1f(su.uAlpha, 1f)

        val drawCharMesh: (GlMesh, Vec3, Float, Float, Float, Float, Float, Float, Float, Float) -> Unit = { mesh, p, sx, sy, sz, ry, r, g, b, ro ->
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, p.x, p.y, p.z)
            Matrix.rotateM(modelMatrix, 0, wristRotZDeg, 0f, 0f, 1f)
            if (ry != 0f) Matrix.rotateM(modelMatrix, 0, ry, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
            drawSolidMesh(su, mesh, r, g, b, ro)
        }
        val drawCharBox: (Vec3, Float, Float, Float, Float, Float, Float, Float) -> Unit = { p, sx, sy, sz, r, g, b, ro ->
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, p.x, p.y, p.z)
            Matrix.rotateM(modelMatrix, 0, wristRotZDeg, 0f, 0f, 1f)
            Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
            drawSolidMesh(su, boxMesh!!, r, g, b, ro)
        }

        // Wrist cap + angled forearm anchored toward the climber's shoulder side
        val wristPos = handCenter + Vec3(sin(Math.toRadians(wristRotZDeg.toDouble())).toFloat() * 0.056f * pelvisBulk, -0.056f * pelvisBulk, 0.012f)
        val elbowStub = wristPos + Vec3(
            (if (isLeft) -0.14f else 0.14f) * pelvisBulk + (snap.pelvis.x - binerBolt.x) * 0.16f,
            -0.36f * pelvisBulk,
            0.14f
        )
        val jointM = charMeshes.jointCap ?: sphereMesh
        jointM?.let {
            drawCharMesh(it, wristPos, 0.036f * pelvisBulk, 0.036f * pelvisBulk, 0.036f * pelvisBulk, 0f, hr, hg, hb, 0.80f)
        }
        charMeshes.forearm?.let { fm ->
            drawTaperedSegment(su, fm, elbowStub, wristPos, pal.skinR, pal.skinG, pal.skinB, 0.80f, pelvisBulk * 1.04f)
        }
        // Solid gripping hand with 4 individual fingers & opposable thumb curled around the rope!
        LowPolyCharacterRenderer.drawHand(
            meshes = charMeshes,
            handPos = handCenter,
            pelvisBulk = pelvisBulk,
            forwardSignZ = -1f,
            r = hr, g = hg, b = hb,
            drawMesh = drawCharMesh,
            drawBox = drawCharBox,
            isLeft = isLeft,
            holdingRope = true
        )
        su.bindNoTex()
    }


    private fun drawDynamicRopeMesh(
        su: SolidUniforms,
        mesh: DynamicGlMesh,
        data: MeshData,
        r: Float,
        g: Float,
        b: Float,
        roughness: Float
    ) {
        if (data.indexCount <= 0) return
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(su.uMVP, 1, false, mvpMatrix, 0)
        GLES30.glUniformMatrix4fv(su.uModel, 1, false, modelMatrix, 0)
        GLES30.glUniform3f(su.uColor, r, g, b)
        GLES30.glUniform1f(su.uRoughness, roughness)
        mesh.uploadAndDraw(data)
    }

    /**
     * Sculpted, anatomically accurate 3D human climber whose height, head proportion, muscle mass,
     * clothing (kid tee / swimwear / gym kit / pro alpine kit + helmet + harness) evolve across the Career!
     * Uses rigid torso-anchored neck/head, rounded shoulder girdle & pelvis/glutes, midpoint rock Z clearance,
     * and FPV translucency on torso/neck/head during quickdraw clipping so the carabiner stays 100% unobstructed.
     */
    private fun renderClimberHuman3D(
        su: SolidUniforms,
        field: RockSurfaceField,
        snap: PhysicsSnapshot,
        visual: CharacterVisualProfile?,
        isFpvClip: Boolean = false
    ) {
        val stage = visual?.lifeStage
        val app = visual?.appearance
        val hs = (visual?.heightScale ?: 1.0f).coerceIn(0.58f, 1.14f)
        val muscle = (visual?.muscleScale ?: 1.0f).coerceIn(0.62f, 1.48f)
        val forearmBulk = (0.58f + (visual?.forearmScale ?: muscle).coerceIn(0.62f, 1.50f) * 0.44f) * (0.72f + hs * 0.28f)
        val upperArmBulk = (0.58f + (visual?.upperArmScale ?: muscle).coerceIn(0.62f, 1.50f) * 0.44f) * (0.72f + hs * 0.28f)
        val thighBulk = (0.58f + (visual?.thighScale ?: muscle).coerceIn(0.62f, 1.50f) * 0.44f) * (0.72f + hs * 0.28f)
        val calfBulk = (0.58f + (visual?.calfScale ?: muscle).coerceIn(0.62f, 1.50f) * 0.44f) * (0.72f + hs * 0.28f)
        val coreScaleVal = (visual?.coreScale ?: muscle).coerceIn(0.62f, 1.55f)
        val headMult = (stage?.headScale ?: 1.0f) * hs.coerceIn(0.76f, 1.06f)
        val wearsHarness = stage?.wearsHarness ?: snap.hasRope
        val isSwimwear = stage?.isSwimwear ?: false

        // Level 2 Cove celebration:
        val jumpT = snap.jumpAnimationProgress
        val isCheeringOrJumping = snap.environmentTheme == EnvironmentTheme.MEDITERRANEAN_COVE && jumpT > 0f
        val leapU = if (isCheeringOrJumping) ((jumpT - 0.38f) / 0.47f).coerceIn(0f, 1f) else 0f
        val plungeU = if (isCheeringOrJumping) ((jumpT - 0.85f) / 0.15f).coerceIn(0f, 1f) else 0f
        val cheerBounce = if (isCheeringOrJumping && jumpT < 0.38f) kotlin.math.abs(sin(jumpT * 28f)) * 0.12f else 0f
        val jumpArcY = when {
            !isCheeringOrJumping -> 0f
            jumpT < 0.38f -> cheerBounce
            else -> sin(leapU * PI.toFloat()) * 1.12f - leapU * leapU * 2.95f - plungeU * 0.75f
        }
        val jumpArcZ = when {
            !isCheeringOrJumping -> 0f
            jumpT < 0.38f -> 0.28f
            else -> 0.28f + leapU * 2.55f + plungeU * 0.22f
        }

        fun wallZ(x: Float, y: Float): Float = wallSurfaceZ(field, snap.environmentTheme, x, y)
        fun safeWallZ(x: Float, y: Float, clearance: Float): Float = wallZ(x, y) + clearance

        val basePelvisX = if (isCheeringOrJumping) 10.12f else snap.pelvis.x
        val basePelvisY = if (isCheeringOrJumping) 3.82f else snap.pelvis.y
        val baseChestX = if (isCheeringOrJumping) 10.12f else snap.chest.x
        val baseChestY = if (isCheeringOrJumping) (3.82f + 0.50f * hs) else snap.chest.y

        val hangSwing = if (snap.isHangingFromRope || snap.phase == ClimbPhase.FALLING || snap.phase == ClimbPhase.CAUGHT_ON_ROPE) {
            snap.wallSwingOffset
        } else 0f
        val feetOnGround = snap.limbs.values.count { !it.type.isHand && it.attachedHoldId == "ground" }
        val groundPlaneZ = wallZ(basePelvisX, 0.20f) + 0.56f
        val hipSag = if (isCheeringOrJumping || snap.isStandingOnGround) 0f else (1f - snap.coreTension) * 0.06f + hangSwing
        val chestSag = if (isCheeringOrJumping || snap.isStandingOnGround) 0f else (1f - snap.coreTension) * 0.03f + hangSwing

        // Macro true-MAX rock envelope prevents glutes, torso, shoulders & head from sinking into rock ridges!
        val midTorsoX = (basePelvisX + baseChestX) * 0.5f
        val midTorsoY = (basePelvisY + baseChestY) * 0.5f
        val pelvisWall = maxOf(
            wallZ(basePelvisX, basePelvisY),
            wallZ(basePelvisX - 0.20f, basePelvisY),
            wallZ(basePelvisX + 0.20f, basePelvisY),
            wallZ(basePelvisX, basePelvisY - 0.12f)
        )
        val chestWall = maxOf(
            wallZ(baseChestX, baseChestY),
            wallZ(baseChestX - 0.22f, baseChestY),
            wallZ(baseChestX + 0.22f, baseChestY),
            wallZ(baseChestX, baseChestY + 0.12f)
        )
        val midWall = maxOf(
            wallZ(midTorsoX, midTorsoY),
            wallZ(midTorsoX - 0.20f, midTorsoY),
            wallZ(midTorsoX + 0.20f, midTorsoY)
        )
        val torsoEnvelopeZ = maxOf(pelvisWall, chestWall, midWall)

        var targetPelvisZ = when {
            snap.isStandingOnGround -> groundPlaneZ
            feetOnGround >= 1 && !isCheeringOrJumping ->
                maxOf(groundPlaneZ - 0.04f, torsoEnvelopeZ + 0.36f) + jumpArcZ
            else ->
                maxOf(pelvisWall + 0.36f, torsoEnvelopeZ + 0.34f) + hipSag + jumpArcZ
        }
        var targetChestZ = when {
            snap.isStandingOnGround -> groundPlaneZ
            feetOnGround >= 1 && !isCheeringOrJumping ->
                maxOf(groundPlaneZ - 0.05f, torsoEnvelopeZ + 0.35f) + jumpArcZ
            else ->
                maxOf(chestWall + 0.35f, torsoEnvelopeZ + 0.34f) + chestSag + jumpArcZ
        }

        // Strict anatomical spine lean cap (~10° max forward/backward Z tilt) so torso never bends like a banana!
        val maxLeanZ = 0.085f * hs
        if (targetChestZ > targetPelvisZ + maxLeanZ) targetPelvisZ = targetChestZ - maxLeanZ
        if (targetChestZ < targetPelvisZ - maxLeanZ) targetChestZ = targetPelvisZ - maxLeanZ

        if (lastSmoothRouteId != field.route.id) {
            smoothLimbRelJoint.clear()
            smoothLimbRelTip.clear()
            smoothLimbTip.clear()
            smoothPelvisZ = null
            smoothChestZ = null
            lastSmoothRouteId = field.route.id
        }
        val torsoZAlpha = (1f - kotlin.math.exp((-24.0 * lastFrameDt).coerceAtLeast(-20.0))).toFloat().coerceIn(0.22f, 1f)
        val rawSmoothedPelvisZ = smoothPelvisZ?.takeIf { kotlin.math.abs(it - targetPelvisZ) < 1.2f }
            ?.let { it + (targetPelvisZ - it) * torsoZAlpha } ?: targetPelvisZ
        val rawSmoothedChestZ = smoothChestZ?.takeIf { kotlin.math.abs(it - targetChestZ) < 1.2f }
            ?.let { it + (targetChestZ - it) * torsoZAlpha } ?: targetChestZ
        // Hard minimum rock floor even mid-transition so the torso can NEVER clip into a sudden bulge
        val minTorsoZ = if (snap.isStandingOnGround) groundPlaneZ - 0.05f else torsoEnvelopeZ + 0.30f + jumpArcZ
        val pelvisZ = maxOf(rawSmoothedPelvisZ, minTorsoZ)
        val chestZ = maxOf(rawSmoothedChestZ, minTorsoZ).coerceIn(pelvisZ - maxLeanZ, pelvisZ + maxLeanZ)
        smoothPelvisZ = pelvisZ
        smoothChestZ = chestZ

        val pelvis3 = Vec3(basePelvisX, basePelvisY + jumpArcY, pelvisZ)
        val chest3 = Vec3(baseChestX, baseChestY + jumpArcY, chestZ)
        // Rigid spine vector prevents chest/neck from ever stretching or bending like rubber!
        val spineRaw = chest3 - pelvis3
        val spineLenRaw = spineRaw.length().coerceAtLeast(1e-4f)
        val spineDir = spineRaw * (1f / spineLenRaw)

        // Rigidly anchored neck & head along spineDir (completely fixes giraffe-neck bug & overhang head clipping!)
        val neckBase3 = chest3 + spineDir * (0.040f * hs)
        val headOffset = 0.098f * headMult + 0.040f * hs
        val rawHead3 = neckBase3 + spineDir * headOffset
        val head3 = if (snap.isStandingOnGround) {
            Vec3(rawHead3.x, rawHead3.y, groundPlaneZ)
        } else {
            val headEnvZ = maxOf(
                wallZ(rawHead3.x, rawHead3.y),
                wallZ(rawHead3.x - 0.14f, rawHead3.y),
                wallZ(rawHead3.x + 0.14f, rawHead3.y),
                wallZ(rawHead3.x, rawHead3.y + 0.14f)
            )
            val headMinZ = maxOf(chest3.z - 0.04f, headEnvZ + 0.25f + jumpArcZ)
            Vec3(rawHead3.x, rawHead3.y, headMinZ.coerceAtMost(maxOf(chest3.z + 0.28f, headEnvZ + 0.25f + jumpArcZ)))
        }
        val spineTiltZDeg = (-Math.toDegrees(kotlin.math.atan2(spineDir.x.toDouble(), spineDir.y.coerceAtLeast(0.15f).toDouble()))).toFloat().coerceIn(-20f, 20f)
        val spineTiltRad = Math.toRadians(spineTiltZDeg.toDouble()).toFloat()
        val torsoRight = Vec3(cos(spineTiltRad), sin(spineTiltRad), 0f)

        val pal = LowPolyCharacterRenderer.resolvePalette(
            characterId = visual?.characterId,
            appearance = app,
            stage = stage,
            fallbackHasHarness = snap.hasRope
        )
        val skinR = pal.skinR; val skinG = pal.skinG; val skinB = pal.skinB
        val shirtR = pal.shirtR; val shirtG = pal.shirtG; val shirtB = pal.shirtB
        val sleeveR = pal.sleeveR; val sleeveG = pal.sleeveG; val sleeveB = pal.sleeveB
        val pantR = pal.pantR; val pantG = pal.pantG; val pantB = pal.pantB
        val isProStage = pal.isProStage

        val torsoR = shirtR; val torsoG = shirtG; val torsoB = shirtB
        val bottomR = pantR; val bottomG = pantG; val bottomB = pantB

        val drawCharMesh: (GlMesh, Vec3, Float, Float, Float, Float, Float, Float, Float, Float) -> Unit = { mesh, p, sx, sy, sz, rotY, r, g, b, ro ->
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, p.x, p.y, p.z)
            if (rotY != 0f) Matrix.rotateM(modelMatrix, 0, rotY, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
            drawSolidMesh(su, mesh, r, g, b, ro)
        }
        val drawTiltedCharMesh: (GlMesh, Vec3, Float, Float, Float, Float, Float, Float, Float, Float, Float) -> Unit = { mesh, p, sx, sy, sz, rotY, rotZ, r, g, b, ro ->
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, p.x, p.y, p.z)
            if (rotZ != 0f) Matrix.rotateM(modelMatrix, 0, rotZ, 0f, 0f, 1f)
            if (rotY != 0f) Matrix.rotateM(modelMatrix, 0, rotY, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
            drawSolidMesh(su, mesh, r, g, b, ro)
        }
        val drawCharBox: (Vec3, Float, Float, Float, Float, Float, Float, Float) -> Unit = { p, sx, sy, sz, r, g, b, ro ->
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, p.x, p.y, p.z)
            Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
            drawSolidMesh(su, boxMesh!!, r, g, b, ro)
        }
        val drawCharEll: (Vec3, Float, Float, Float, Float, Float, Float, Float) -> Unit = { p, rx, ry, rz, r, g, b, ro ->
            drawEllipsoid(su, p, rx, ry, rz, r, g, b, ro)
        }
        val drawCharCyl: (Vec3, Vec3, Float, Float, Float, Float, Float) -> Unit = { a, b, rad, r, g, bl, ro ->
            drawCylSegment(su, a, b, rad, r, g, bl, ro)
        }

        val pelvisBulk = 0.72f + hs * 0.28f
        val torsoBulk = (0.58f + coreScaleVal * 0.46f) * pelvisBulk
        val uArm = charMeshes.upperArm
        val fArm = charMeshes.forearm
        val thighM = charMeshes.thigh
        val calfM = charMeshes.calf
        val clippingLimb = snap.ropeClip.holdingRopeLimb

        // Helper to compute exact rigid 3D limb joints WITH rock-ridge midpoint clearance so limbs NEVER vanish inside the rock!
        fun solveLimb3D(type: LimbType): Triple<Vec3, Vec3, Vec3>? {
            val ls = snap.limbs[type] ?: return null
            val shakeOffX = if (ls.isShaking) sin(ls.shakePhase) * 0.06f else 0f
            val shakeOffY = if (ls.isShaking) cos(ls.shakePhase * 1.3f) * 0.03f else 0f

            val sideSign = if (type.isLeft) -1f else 1f
            val aZ = if (type.isHand) chestZ else pelvisZ
            // Weld every limb socket rigidly onto the exact rendered torso shoulder/hip mesh —
            // eliminates detached limbs during fast falls, rope catches, and swings!
            val rawAnchor = if (type.isHand) {
                chest3 - spineDir * (0.020f * hs) + torsoRight * (sideSign * 0.165f * hs)
            } else {
                pelvis3 - spineDir * (0.042f * hs) + torsoRight * (sideSign * 0.100f * hs)
            }

            val tipX = ls.position.x + shakeOffX
            val tipY = ls.position.y + shakeOffY + jumpArcY
            val isGroundFoot = !type.isHand && !ls.isDragging && ls.attachedHoldId == "ground"
            val isBracedFoot = !type.isHand && ls.attachedHoldId == "wall_brace" && hangSwing <= 0.46f
            val tipClear = when {
                ls.isDragging -> 0.175f
                isBracedFoot -> 0.12f
                snap.isHangingFromRope || snap.phase == ClimbPhase.FALLING || snap.phase == ClimbPhase.CAUGHT_ON_ROPE -> 0.16f + hangSwing
                else -> 0.125f
            }
            val rawTipZ = when {
                snap.isStandingOnGround && !ls.isDragging && (!ls.isAttached || ls.attachedHoldId == "ground") -> groundPlaneZ
                isGroundFoot -> groundPlaneZ
                else -> safeWallZ(tipX, tipY, tipClear) + jumpArcZ
            }

            val jX = ls.jointPoint.x
            val jY = ls.jointPoint.y + jumpArcY
            val boneClear = if (type.isHand) 0.135f else 0.155f
            val midWallA = maxOf(
                wallZ((rawAnchor.x + jX) * 0.5f, (rawAnchor.y + jY) * 0.5f),
                wallZ(rawAnchor.x * 0.3f + jX * 0.7f, rawAnchor.y * 0.3f + jY * 0.7f)
            )
            val midWallB = maxOf(
                wallZ((jX + tipX) * 0.5f, (jY + tipY) * 0.5f),
                wallZ(jX * 0.7f + tipX * 0.3f, jY * 0.7f + tipY * 0.3f),
                wallZ(jX * 0.3f + tipX * 0.7f, jY * 0.3f + tipY * 0.7f)
            )
            val minJointZ = maxOf(
                safeWallZ(jX, jY, boneClear + 0.02f),
                midWallA + boneClear + 0.025f,
                midWallB + boneClear + 0.03f
            ) + jumpArcZ
            val rawJointZ = if (type.isHand) {
                maxOf((aZ + rawTipZ) * 0.5f + 0.04f, minJointZ)
            } else {
                maxOf((aZ + rawTipZ) * 0.5f + 0.025f, minJointZ)
            }

            val isRestingOnGround = (snap.isStandingOnGround && !ls.isDragging && (!ls.isAttached || ls.attachedHoldId == "ground")) || isGroundFoot
            val midX = (rawAnchor.x + tipX) * 0.5f
            val midY = (rawAnchor.y + tipY) * 0.5f
            val rawJoint3 = when {
                isCheeringOrJumping && type.isHand -> rawAnchor + Vec3(sideSign * 0.18f * hs, 0.34f * hs, 0.04f)
                isCheeringOrJumping && jumpT < 0.38f -> rawAnchor + Vec3(sideSign * 0.04f * hs, -0.46f * hs, 0.06f)
                isCheeringOrJumping -> rawAnchor + Vec3(sideSign * 0.12f * hs, -0.28f * hs, 0.22f)
                !type.isHand -> {
                    val isHighStep = tipY > pelvis3.y - 0.48f * hs
                    val naturalJX = if (isHighStep) jX else (midX * 0.55f + jX * 0.45f)
                    Vec3(naturalJX, jY, rawJointZ)
                }
                else -> Vec3(jX, jY, rawJointZ)
            }
            val rawTip3 = when {
                isCheeringOrJumping && type.isHand -> rawJoint3 + Vec3(sideSign * 0.08f * hs, 0.34f * hs, 0.02f)
                isCheeringOrJumping && jumpT < 0.38f -> rawJoint3 + Vec3(sideSign * 0.02f * hs, -0.44f * hs, -0.02f)
                isCheeringOrJumping -> rawJoint3 + Vec3(sideSign * 0.04f * hs, -0.36f * hs, -0.10f)
                else -> Vec3(tipX, tipY, rawTipZ)
            }

            // True 3D 2-bone IK solver with anatomical pole vector so knees NEVER twist backward toward +Z!
            val lenA = (if (type.isHand) 0.39f else 0.48f) * hs
            val lenB = (if (type.isHand) 0.36f else 0.46f) * hs

            if (isRestingOnGround) {
                val d = rawTip3 - rawAnchor
                val distRaw = kotlin.math.sqrt(d.x * d.x + d.y * d.y + d.z * d.z).coerceAtLeast(1e-4f)
                val maxReach = (lenA + lenB) * 0.996f
                val dist = distRaw.coerceIn(0.05f, maxReach)
                val a = ((lenA * lenA - lenB * lenB + dist * dist) / (2f * dist)).coerceIn(0f, lenA)
                val h = kotlin.math.sqrt((lenA * lenA - a * a).coerceAtLeast(0f))
                val mid = rawAnchor + d * (a / distRaw)
                val jFinalMinZ = safeWallZ(mid.x, mid.y, boneClear) + jumpArcZ
                val joint3 = if (!type.isHand) {
                    Vec3(mid.x, mid.y, maxOf(mid.z - h * 0.85f, jFinalMinZ))
                } else {
                    Vec3(mid.x + sideSign * 0.015f * hs, mid.y, maxOf(mid.z + h * 0.92f, jFinalMinZ))
                }
                val tip3 = if (distRaw > maxReach) rawAnchor + d * (maxReach / distRaw) else rawTip3
                return Triple(rawAnchor, joint3, tip3)
            }

            if (isCheeringOrJumping) {
                val vA = rawJoint3 - rawAnchor
                val dA = kotlin.math.sqrt(vA.x * vA.x + vA.y * vA.y + vA.z * vA.z).coerceAtLeast(1e-4f)
                val joint3 = rawAnchor + vA * (lenA / dA)
                val vB = rawTip3 - joint3
                val dB = kotlin.math.sqrt(vB.x * vB.x + vB.y * vB.y + vB.z * vB.z).coerceAtLeast(1e-4f)
                return Triple(rawAnchor, joint3, joint3 + vB * (lenB / dB))
            }

            // Compute exact single-plane 3D hinge IK with realistic anatomical hard-stop (~168° extension, ~35° flexion)!
            // Clear the tip against the wall FIRST, then solve ONCE strictly on the hinge plane so knees/elbows
            // NEVER twist off-plane, hyperextend past straight, or flip near full extension!
            val targetVec = rawTip3 - rawAnchor
            val rawDist = targetVec.length().coerceAtLeast(1e-4f)
            val maxReach = (lenA + lenB) * 0.978f
            val minReach = maxOf(kotlin.math.abs(lenA - lenB) + 0.06f, (lenA + lenB) * 0.30f)
            val dist = rawDist.coerceIn(minReach, maxReach)
            val dir = targetVec * (1f / rawDist)
            val tip3Clamped = rawAnchor + dir * dist

            val pole = if (type.isHand) {
                // Elbows bend outward laterally & slightly downward/away from rock
                Vec3(sideSign * 0.72f, -0.44f, 0.32f).normalized()
            } else {
                val isHighStep = tipY > pelvis3.y - 0.48f * hs
                // Knees ALWAYS bend outward laterally & upward (frog-leg), never backwards toward +Z
                Vec3(sideSign * (if (isHighStep) 0.86f else 0.74f), if (isHighStep) 0.48f else 0.30f, -0.14f).normalized()
            }
            var bendAxis = pole - dir * pole.dot(dir)
            if (bendAxis.length() < 1e-4f) {
                val fallback = Vec3(sideSign, if (type.isHand) -0.25f else 0.25f, if (type.isHand) 0.2f else -0.15f)
                bendAxis = fallback - dir * fallback.dot(dir)
            }
            bendAxis = bendAxis.normalized()
            val along = (lenA * lenA - lenB * lenB + dist * dist) / (2f * dist)
            val h = kotlin.math.sqrt((lenA * lenA - along * along).coerceAtLeast(0f))
            var joint3 = rawAnchor + dir * along + bendAxis * h

            // If the elbow/knee OR either bone midpoint dips inside a rock bulge, lift tip3 outward
            // and RE-SOLVE strictly on the single anatomical hinge plane (zero twist, zero hyperextension).
            fun minClearDeficit(a: Vec3, j: Vec3, t: Vec3): Float {
                val mA = (a + j) * 0.5f
                val mB = (j + t) * 0.5f
                val dJ = (safeWallZ(j.x, j.y, boneClear) + jumpArcZ) - j.z
                val dA = (safeWallZ(mA.x, mA.y, boneClear) + jumpArcZ) - mA.z
                val dB = (safeWallZ(mB.x, mB.y, boneClear) + jumpArcZ) - mB.z
                return maxOf(0f, dJ, dA, dB)
            }
            val deficit = minClearDeficit(rawAnchor, joint3, tip3Clamped)
            if (deficit > 0f) {
                val liftZ = (deficit * 1.45f).coerceAtMost(0.36f)
                val liftedTip = Vec3(tip3Clamped.x, tip3Clamped.y, tip3Clamped.z + liftZ)
                val lv = liftedTip - rawAnchor
                val lRaw = lv.length().coerceAtLeast(1e-4f)
                val lDist = lRaw.coerceIn(minReach, maxReach)
                val lDir = lv * (1f / lRaw)
                var lBend = pole - lDir * pole.dot(lDir)
                if (lBend.length() < 1e-4f) {
                    val fb = Vec3(sideSign, if (type.isHand) -0.25f else 0.25f, if (type.isHand) 0.2f else -0.15f)
                    lBend = fb - lDir * fb.dot(lDir)
                }
                lBend = lBend.normalized()
                val lAlong = (lenA * lenA - lenB * lenB + lDist * lDist) / (2f * lDist)
                val lH = kotlin.math.sqrt((lenA * lenA - lAlong * lAlong).coerceAtLeast(0f))
                joint3 = rawAnchor + lDir * lAlong + lBend * lH
                return Triple(rawAnchor, joint3, rawAnchor + lDir * lDist)
            }
            return Triple(rawAnchor, joint3, tip3Clamped)
        }

        fun drawSingleLimb(type: LimbType, anchor3: Vec3, joint3: Vec3, tip3: Vec3) {
            val ls = snap.limbs[type] ?: return
            if (type.isHand) {
                if (uArm != null && fArm != null) {
                    val sleeveEnd = anchor3 + (joint3 - anchor3) * (if (isProStage) 0.94f else 0.48f)
                    if (!isSwimwear) {
                        su.bindWorldTex(texClothingId, 4.6f, 0.72f)
                        drawTaperedSegment(su, uArm, anchor3, sleeveEnd, sleeveR, sleeveG, sleeveB, 0.86f, upperArmBulk * 1.14f)
                        if (isProStage) su.bindWorldTex(texClothingId, 4.6f, 0.72f) else su.bindWorldTex(texSkinId, 5.5f, 0.58f)
                        drawTaperedSegment(su, uArm, sleeveEnd, joint3, if (isProStage) sleeveR else skinR, if (isProStage) sleeveG else skinG, if (isProStage) sleeveB else skinB, 0.80f, upperArmBulk)
                    } else {
                        su.bindWorldTex(texSkinId, 5.5f, 0.58f)
                        drawTaperedSegment(su, uArm, anchor3, joint3, skinR, skinG, skinB, 0.78f, upperArmBulk)
                    }
                    // Rounded deltoid cap blending arm straight into shoulder girdle
                    val jCap = charMeshes.jointCap ?: sphereMesh
                    val elbowBulk = (upperArmBulk + forearmBulk) * 0.5f
                    if (jCap != null) {
                        if (isSwimwear) su.bindWorldTex(texSkinId, 5.5f, 0.58f) else su.bindWorldTex(texClothingId, 4.6f, 0.72f)
                        drawCharMesh(jCap, anchor3, 0.070f * torsoBulk, 0.070f * torsoBulk, 0.070f * torsoBulk, 0f, if (isSwimwear) skinR else sleeveR, if (isSwimwear) skinG else sleeveG, if (isSwimwear) skinB else sleeveB, 0.84f)
                        // Oversized seamless elbow joint cap closing ALL bend wedges!
                        if (isProStage) su.bindWorldTex(texClothingId, 4.6f, 0.65f) else su.bindWorldTex(texSkinId, 5.5f, 0.58f)
                        drawCharMesh(jCap, joint3, 0.056f * elbowBulk, 0.056f * elbowBulk, 0.056f * elbowBulk, 0f, if (isProStage) 0.28f else skinR, if (isProStage) 0.24f else skinG, if (isProStage) 0.22f else skinB, 0.82f)
                        // Seamless wrist cap joining forearm into palm
                        su.bindWorldTex(texSkinId, 5.5f, 0.58f)
                        drawCharMesh(jCap, tip3, 0.038f * forearmBulk, 0.038f * forearmBulk, 0.038f * forearmBulk, 0f, skinR, skinG, skinB, 0.78f)
                    } else {
                        if (isSwimwear) su.bindWorldTex(texSkinId, 5.5f, 0.58f) else su.bindWorldTex(texClothingId, 4.6f, 0.72f)
                        drawSphere(su, anchor3, 0.068f * torsoBulk, if (isSwimwear) skinR else sleeveR, if (isSwimwear) skinG else sleeveG, if (isSwimwear) skinB else sleeveB, 0.86f)
                        if (isProStage) su.bindWorldTex(texClothingId, 4.6f, 0.65f) else su.bindWorldTex(texSkinId, 5.5f, 0.58f)
                        drawSphere(su, joint3, 0.056f * elbowBulk, if (isProStage) 0.28f else skinR, if (isProStage) 0.24f else skinG, if (isProStage) 0.22f else skinB, 0.86f)
                    }
                    if (isProStage) {
                        su.bindWorldTex(texClothingId, 4.6f, 0.72f)
                        val patchEnd = joint3 + (tip3 - joint3) * 0.26f
                        val cuffStart = joint3 + (tip3 - joint3) * 0.78f
                        drawTaperedSegment(su, fArm, joint3, patchEnd, 0.30f, 0.25f, 0.22f, 0.90f, forearmBulk * 1.06f)
                        drawTaperedSegment(su, fArm, patchEnd, cuffStart, torsoR, torsoG, torsoB, 0.86f, forearmBulk * 1.04f)
                        drawTaperedSegment(su, fArm, cuffStart, tip3, 0.16f, 0.18f, 0.21f, 0.86f, forearmBulk * 0.98f)
                    } else {
                        su.bindWorldTex(texSkinId, 5.5f, 0.58f)
                        drawTaperedSegment(su, fArm, joint3, tip3, skinR, skinG, skinB, 0.78f, forearmBulk)
                    }
                }

                val hr: Float; val hg: Float; val hb: Float
                when {
                    ls.isShaking || ls.hasShakeBoost -> { hr = 0.94f; hg = 0.76f; hb = 0.34f }
                    ls.isLowStamina -> { hr = 0.86f; hg = 0.34f; hb = 0.28f }
                    else -> { hr = skinR * 1.04f; hg = skinG * 1.04f; hb = skinB * 1.06f }
                }
                su.bindWorldTex(texSkinId, 5.5f, 0.58f)
                LowPolyCharacterRenderer.drawHand(
                    meshes = charMeshes, handPos = tip3, pelvisBulk = pelvisBulk, forwardSignZ = -1f,
                    r = hr, g = hg, b = hb, drawMesh = drawCharMesh, drawBox = drawCharBox,
                    isLeft = type.isLeft, holdingRope = (type == clippingLimb)
                )
            } else {
                val thighColR = if (isSwimwear) skinR else bottomR
                val thighColG = if (isSwimwear) skinG else bottomG
                val thighColB = if (isSwimwear) skinB else bottomB
                val jCap = charMeshes.jointCap ?: sphereMesh
                val kneeBulk = (thighBulk + calfBulk) * 0.5f
                // Rounded hip/glute socket sphere blending thigh seamlessly into pelvisGlutes!
                if (isSwimwear) su.bindWorldTex(texSkinId, 5.5f, 0.58f) else su.bindWorldTex(texClothingId, 4.6f, 0.72f)
                if (jCap != null) {
                    drawCharMesh(jCap, anchor3, 0.088f * thighBulk * 0.94f, 0.088f * thighBulk * 0.94f, 0.088f * thighBulk * 0.94f, 0f, thighColR, thighColG, thighColB, 0.88f)
                } else {
                    drawSphere(su, anchor3, 0.088f * thighBulk * 0.94f, thighColR, thighColG, thighColB, 0.90f)
                }
                if (thighM != null && calfM != null) {
                    val thighStart = if (pal.wearsHarness) {
                        val loopEnd = anchor3 + (joint3 - anchor3) * 0.22f
                        su.bindWorldTex(texClothingId, 5.2f, 0.65f)
                        drawTaperedSegment(su, thighM, anchor3, loopEnd, 0.12f, 0.15f, 0.19f, 0.88f, thighBulk * 1.13f)
                        loopEnd
                    } else anchor3
                    if (!pal.hasLongPants && !isSwimwear) {
                        val shortsEnd = anchor3 + (joint3 - anchor3) * 0.72f
                        su.bindWorldTex(texClothingId, 4.6f, 0.72f)
                        drawTaperedSegment(su, thighM, thighStart, shortsEnd, thighColR, thighColG, thighColB, 0.90f, thighBulk * 1.10f)
                        su.bindWorldTex(texSkinId, 5.5f, 0.58f)
                        drawTaperedSegment(su, thighM, shortsEnd, joint3, skinR, skinG, skinB, 0.80f, thighBulk * 0.94f)
                    } else {
                        if (isSwimwear) su.bindWorldTex(texSkinId, 5.5f, 0.58f) else su.bindWorldTex(texClothingId, 4.6f, 0.72f)
                        drawTaperedSegment(su, thighM, thighStart, joint3, thighColR, thighColG, thighColB, 0.90f, thighBulk * 1.06f)
                    }
                    // Large seamless knee joint cap closing ALL thigh-to-calf wedges at any bend angle!
                    val kneeIsSkin = !pal.hasLongPants || isSwimwear
                    val kneeColR = if (kneeIsSkin) skinR else thighColR
                    val kneeColG = if (kneeIsSkin) skinG else thighColG
                    val kneeColB = if (kneeIsSkin) skinB else thighColB
                    val kneeRad = if (kneeIsSkin) 0.068f * kneeBulk else 0.075f * kneeBulk
                    if (kneeIsSkin) su.bindWorldTex(texSkinId, 5.5f, 0.58f) else su.bindWorldTex(texClothingId, 4.6f, 0.72f)
                    if (jCap != null) {
                        drawCharMesh(jCap, joint3, kneeRad, kneeRad, kneeRad, 0f, kneeColR, kneeColG, kneeColB, 0.86f)
                        // Seamless ankle cap connecting trouser cuff / shin into boot collar
                        if (pal.hasLongPants) su.bindWorldTex(texClothingId, 4.6f, 0.72f) else su.bindWorldTex(texSkinId, 5.5f, 0.58f)
                        drawCharMesh(jCap, tip3, 0.052f * calfBulk, 0.052f * calfBulk, 0.052f * calfBulk, 0f, if (pal.hasLongPants) bottomR * 0.84f else skinR, if (pal.hasLongPants) bottomG * 0.84f else skinG, if (pal.hasLongPants) bottomB * 0.84f else skinB, 0.88f)
                    } else {
                        drawSphere(su, joint3, kneeRad, kneeColR, kneeColG, kneeColB, 0.88f)
                    }
                    val calfR = if (pal.hasLongPants) bottomR * 0.92f else skinR
                    val calfG = if (pal.hasLongPants) bottomG * 0.92f else skinG
                    val calfB = if (pal.hasLongPants) bottomB * 0.92f else skinB
                    if (pal.hasLongPants) {
                        su.bindWorldTex(texClothingId, 4.6f, 0.72f)
                        val cuffStart = joint3 + (tip3 - joint3) * 0.78f
                        drawTaperedSegment(su, calfM, joint3, cuffStart, calfR, calfG, calfB, 0.92f, calfBulk * 1.08f)
                        drawTaperedSegment(su, calfM, cuffStart, tip3, calfR * 0.84f, calfG * 0.84f, calfB * 0.84f, 0.92f, calfBulk * 1.18f)
                    } else {
                        su.bindWorldTex(texSkinId, 5.5f, 0.58f)
                        drawTaperedSegment(su, calfM, joint3, tip3, calfR, calfG, calfB, 0.82f, calfBulk * 0.98f)
                    }
                }
                su.bindNoTex()
                LowPolyCharacterRenderer.drawBoot(
                    meshes = charMeshes, footPos = tip3, pelvisBulk = pelvisBulk, forwardSignZ = -1f,
                    palette = pal, drawMesh = drawCharMesh, drawBox = drawCharBox
                )
            }
        }

        fun drawBodyTorsoAndHead() {
            // 1. Sculpted Pelvis & Rounded Glutes (buttocks bulge cleanly toward +Z camera!) + Harness
            su.bindWorldTex(texClothingId, 4.6f, 0.72f)
            val gluteMesh = charMeshes.pelvisGlutes
            if (gluteMesh != null) {
                drawTiltedCharMesh(
                    gluteMesh, pelvis3,
                    coreScaleVal * pelvisBulk * 0.94f, hs * 1.02f, coreScaleVal * pelvisBulk * 1.00f,
                    180f, spineTiltZDeg * 0.45f,
                    bottomR, bottomG, bottomB, 0.90f
                )
            } else {
                drawEllipsoid(su, pelvis3, 0.145f * coreScaleVal * pelvisBulk, 0.110f * hs, 0.105f * coreScaleVal * pelvisBulk, bottomR, bottomG, bottomB, 0.90f)
            }
            su.bindNoTex()
            LowPolyCharacterRenderer.drawHarnessDetails(
                meshes = charMeshes, pelvis = pelvis3, hs = hs, muscle = muscle, pelvisBulk = pelvisBulk,
                bagSideZ = 1f, palette = pal,
                drawMesh = drawCharMesh, drawBox = drawCharBox, drawEllipsoid = drawCharEll, drawCyl = drawCharCyl
            )

            // 2. Sculpted Athletic V-Tapered Torso (photorealistic woven fabric texture!)
            su.bindWorldTex(texClothingId, 4.6f, 0.72f)
            charMeshes.torso?.let { tm ->
                drawTaperedSegment(su, tm, pelvis3 + spineDir * (0.02f * hs), chest3, torsoR, torsoG, torsoB, 0.86f, torsoBulk)
            }
            if (isProStage) {
                LowPolyCharacterRenderer.drawProJacketDetails(
                    pelvis = pelvis3, chest = chest3, hs = hs, torsoBulk = torsoBulk, backSignZ = 1f,
                    drawBox = drawCharBox, drawCyl = drawCharCyl
                )
            }

            // 3. Sculpted Upper-Chest / Trapezius / Rounded Deltoid Shoulder Girdle!
            val shGirdle = charMeshes.shoulderGirdle
            val shR = if (isProStage) sleeveR else torsoR
            val shG = if (isProStage) sleeveG else torsoG
            val shB = if (isProStage) sleeveB else torsoB
            if (shGirdle != null) {
                drawTiltedCharMesh(
                    shGirdle, chest3 - spineDir * (0.02f * hs),
                    torsoBulk * 0.98f, hs * 1.02f, torsoBulk * 0.98f,
                    180f, spineTiltZDeg,
                    shR, shG, shB, 0.86f
                )
            } else {
                val lSh3 = chest3 + Vec3(-0.19f * hs, 0f, 0f)
                val rSh3 = chest3 + Vec3(0.19f * hs, 0f, 0f)
                drawCylSegment(su, lSh3, rSh3, 0.068f * torsoBulk, shR, shG, shB, 0.86f)
                drawSphere(su, lSh3, 0.072f * torsoBulk, sleeveR, sleeveG, sleeveB, 0.86f)
                drawSphere(su, rSh3, 0.072f * torsoBulk, sleeveR, sleeveG, sleeveB, 0.86f)
            }

            // 4. Short Rigid Neck (skin micro-texture) & Cohesive Sculpted Head (helmet, eyes, hair crisp untextured!)
            su.bindWorldTex(texSkinId, 5.5f, 0.58f)
            drawCylSegment(su, neckBase3, head3 - spineDir * (0.045f * headMult), 0.046f * pelvisBulk, skinR, skinG, skinB, 0.78f)
            su.bindNoTex()
            LowPolyCharacterRenderer.drawDetailedHead(
                meshes = charMeshes, headPos = head3, headMult = headMult, faceSignZ = -1f, palette = pal,
                drawMesh = drawCharMesh, drawBox = drawCharBox, drawCyl = drawCharCyl
            )
        }

        val rawSolvedLimbs = LimbType.entries.mapNotNull { t -> solveLimb3D(t)?.let { t to it } }
        // Smooth ONLY the tip target relative to anchor (never smooth joint independently!)
        // then re-project onto the strict anatomical single-plane hinge with hard extension stop (~168°).
        val xyAlpha = (1f - kotlin.math.exp((-85.0 * lastFrameDt).coerceAtLeast(-20.0))).toFloat().coerceIn(0.72f, 1f)
        val zAlpha = (1f - kotlin.math.exp((-55.0 * lastFrameDt).coerceAtLeast(-20.0))).toFloat().coerceIn(0.55f, 1f)
        fun smoothRelV3(prev: Vec3?, target: Vec3): Vec3 {
            if (prev == null || (prev - target).length() > 0.9f) return target
            return Vec3(
                prev.x + (target.x - prev.x) * xyAlpha,
                prev.y + (target.y - prev.y) * xyAlpha,
                prev.z + (target.z - prev.z) * zAlpha
            )
        }
        val solvedLimbs = rawSolvedLimbs.map { (type, tri) ->
            val sa = tri.first
            val lenA = (if (type.isHand) 0.39f else 0.48f) * hs
            val lenB = (if (type.isHand) 0.36f else 0.46f) * hs
            val relT = smoothRelV3(smoothLimbRelTip[type], tri.third - sa)
            smoothLimbRelTip[type] = relT
            val sideSign = if (type.isLeft) -1f else 1f
            val maxReach = (lenA + lenB) * 0.978f
            val minReach = maxOf(kotlin.math.abs(lenA - lenB) + 0.06f, (lenA + lenB) * 0.30f)

            fun solveOnHinge(targetPos: Vec3): Pair<Vec3, Vec3> {
                val tv = targetPos - sa
                val rDist = tv.length().coerceAtLeast(1e-4f)
                val dist = rDist.coerceIn(minReach, maxReach)
                val dir = tv * (1f / rDist)
                val tClamped = sa + dir * dist
                val pole = if (type.isHand) {
                    Vec3(sideSign * 0.72f, -0.44f, 0.32f).normalized()
                } else {
                    val isHighStep = tClamped.y > pelvis3.y - 0.48f * hs
                    Vec3(sideSign * (if (isHighStep) 0.86f else 0.74f), if (isHighStep) 0.48f else 0.30f, -0.14f).normalized()
                }
                var bendAxis = pole - dir * pole.dot(dir)
                if (bendAxis.length() < 1e-4f) {
                    val fb = Vec3(sideSign, if (type.isHand) -0.25f else 0.25f, if (type.isHand) 0.2f else -0.15f)
                    bendAxis = fb - dir * fb.dot(dir)
                }
                bendAxis = bendAxis.normalized()
                val along = (lenA * lenA - lenB * lenB + dist * dist) / (2f * dist)
                val h = kotlin.math.sqrt((lenA * lenA - along * along).coerceAtLeast(0f))
                return (sa + dir * along + bendAxis * h) to tClamped
            }

            // Guarantee smoothed tip & mid-bones stay clear of protruding rock noses on the wall
            val tipClearFloor = if (type.isHand) 0.115f else 0.125f
            val boneClearFloor = if (type.isHand) 0.130f else 0.148f
            var candidateTip = sa + relT
            if (!snap.isStandingOnGround) {
                val minTz = safeWallZ(candidateTip.x, candidateTip.y, tipClearFloor) + jumpArcZ
                if (candidateTip.z < minTz) candidateTip = Vec3(candidateTip.x, candidateTip.y, minTz)
            }
            var (sj, st) = solveOnHinge(candidateTip)
            if (!snap.isStandingOnGround) {
                val mA = (sa + sj) * 0.5f
                val mB = (sj + st) * 0.5f
                val deficit = maxOf(
                    0f,
                    (safeWallZ(sj.x, sj.y, boneClearFloor) + jumpArcZ) - sj.z,
                    (safeWallZ(mA.x, mA.y, boneClearFloor) + jumpArcZ) - mA.z,
                    (safeWallZ(mB.x, mB.y, boneClearFloor) + jumpArcZ) - mB.z
                )
                if (deficit > 0f) {
                    val resolved = solveOnHinge(Vec3(st.x, st.y, st.z + (deficit * 1.45f).coerceAtMost(0.36f)))
                    sj = resolved.first
                    st = resolved.second
                }
            }
            smoothLimbRelJoint[type] = sj - sa
            smoothLimbTip[type] = st
            type to Triple(sa, sj, st)
        }

        drawBodyTorsoAndHead()
        for ((type, tri) in solvedLimbs) {
            drawSingleLimb(type, tri.first, tri.second, tri.third)
        }
        su.bindNoTex()
    }

    private fun renderParticles(su: SolidUniforms, field: RockSurfaceField, snap: PhysicsSnapshot) {
        val count = snap.particles.size.coerceAtMost(28)
        for (i in 0 until count) {
            val p = snap.particles[i]
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            GLES30.glUniform1f(su.uAlpha, alpha * if (p.kind == ParticleKind.CHALK) 0.48f else 0.90f)
            val pz = wallSurfaceZ(field, snap.environmentTheme, p.position.x, p.position.y) + 0.18f
            val pos = Vec3(p.position.x, p.position.y, pz)
            when (p.kind) {
                ParticleKind.CHALK -> drawPuff(su, pos, p.radius * 1.15f, 0.94f, 0.93f, 0.90f)
                ParticleKind.PEBBLE -> drawPuff(su, pos, p.radius * 0.7f, 0.34f, 0.31f, 0.28f)
                ParticleKind.SPARK -> drawPuff(su, pos, p.radius * 0.85f, 0.96f, 0.78f, 0.34f)
            }
        }
    }

    private fun wallSurfaceZ(field: RockSurfaceField, theme: EnvironmentTheme, x: Float, y: Float): Float = when {
        theme == EnvironmentTheme.PLAYGROUND_PYRAMID -> 0.04f
        EnvironmentRenderer.isIndoor(theme) -> 0.035f
        else -> field.surfaceZ(x, y)
    }

    private fun setSolidGlobals(su: SolidUniforms, alpha: Float) {
        su.invalidateCache()
        GLES30.glUniform3f(su.uCamPos, lastCamPos.x, lastCamPos.y, lastCamPos.z)
        GLES30.glUniform3f(su.uSunDir, sunDir.x, sunDir.y, sunDir.z)
        GLES30.glUniform1f(su.uAlpha, alpha)
    }

    private fun drawSphere(su: SolidUniforms, pos: Vec3, radius: Float, r: Float, g: Float, b: Float, roughness: Float) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, pos.x, pos.y, pos.z)
        Matrix.scaleM(modelMatrix, 0, radius, radius, radius)
        drawSolidMesh(su, sphereMesh!!, r, g, b, roughness)
    }

    private fun drawEllipsoid(su: SolidUniforms, pos: Vec3, rx: Float, ry: Float, rz: Float, r: Float, g: Float, b: Float, roughness: Float) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, pos.x, pos.y, pos.z)
        Matrix.scaleM(modelMatrix, 0, rx, ry, rz)
        drawSolidMesh(su, sphereMesh!!, r, g, b, roughness)
    }

    private fun drawPuff(su: SolidUniforms, pos: Vec3, radius: Float, r: Float, g: Float, b: Float) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, pos.x, pos.y, pos.z)
        Matrix.scaleM(modelMatrix, 0, radius, radius, radius)
        drawSolidMesh(su, puffMesh!!, r, g, b, 1.0f)
    }

    private fun drawCylSegment(su: SolidUniforms, from: Vec3, to: Vec3, radius: Float, r: Float, g: Float, b: Float, roughness: Float) {
        val diff = to - from
        val len = diff.length()
        if (len < 1e-4f) return
        val dir = diff * (1f / len)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, from.x, from.y, from.z)
        orientYTo(dir)
        Matrix.scaleM(modelMatrix, 0, radius, len, radius)
        drawSolidMesh(su, cylinderMesh!!, r, g, b, roughness)
    }

    private fun drawTaperedSegment(
        su: SolidUniforms,
        mesh: GlMesh,
        from: Vec3,
        to: Vec3,
        r: Float,
        g: Float,
        b: Float,
        roughness: Float,
        thicknessScale: Float = 1f
    ) {
        val diff = to - from
        val len = diff.length()
        if (len < 1e-4f) return
        val dir = diff * (1f / len)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, from.x, from.y, from.z)
        orientYTo(dir)
        Matrix.scaleM(modelMatrix, 0, thicknessScale, len, thicknessScale)
        drawSolidMesh(su, mesh, r, g, b, roughness)
    }

    private fun orientYTo(dir: Vec3) {
        val dot = dir.y.coerceIn(-1f, 1f)
        if (dot < -0.9999f) {
            Matrix.rotateM(modelMatrix, 0, 180f, 1f, 0f, 0f)
        } else if (dot < 0.9999f) {
            val angleDeg = Math.toDegrees(acos(dot.toDouble())).toFloat()
            Matrix.rotateM(modelMatrix, 0, angleDeg, dir.z, 0f, -dir.x)
        }
    }

    private data class TriPanel(
        val mesh: GlMesh,
        val r: Float,
        val g: Float,
        val b: Float
    )

    private val pineTierY = floatArrayOf(0.55f, 1.08f, 1.56f)
    private val pineTierRad = floatArrayOf(0.76f, 0.60f, 0.42f)
    private val pineTierR = floatArrayOf(0.72f, 0.80f, 0.90f)
    private val pineTierG = floatArrayOf(0.84f, 0.92f, 1.00f)
    private val pineTierB = floatArrayOf(0.68f, 0.74f, 0.82f)

    private fun drawPineTree(su: SolidUniforms, pos: Vec3, scale: Float) {
        val cm = coneMesh ?: return
        // Textured bark trunk
        su.bindWorldTex(textures.woodGrain, 1.4f, 0.68f)
        drawCylSegment(su, pos, pos + Vec3(0f, 0.65f * scale, 0f), 0.10f * scale, 0.46f, 0.30f, 0.18f, 0.95f)
        // 3 stacked photorealistic spruce/pine needle tiers (zero allocations!)
        val fTex = if (texPlantsId != 0) texPlantsId else textures.parkGrass
        su.bindWorldTex(fTex, 0.78f, 0.86f)
        for (i in pineTierY.indices) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, pos.x, pos.y + pineTierY[i] * scale, pos.z)
            Matrix.scaleM(modelMatrix, 0, pineTierRad[i] * scale, 0.88f * scale, pineTierRad[i] * scale)
            drawSolidMesh(su, cm, pineTierR[i], pineTierG[i], pineTierB[i], 0.92f)
        }
    }

    private fun drawCloud(su: SolidUniforms, pos: Vec3, scale: Float) {
        drawEllipsoid(su, pos, 0.95f * scale, 0.42f * scale, 0.45f * scale, 0.96f, 0.97f, 0.99f, 1.0f)
        drawEllipsoid(su, pos + Vec3(-0.56f * scale, -0.06f * scale, 0.05f), 0.58f * scale, 0.34f * scale, 0.38f * scale, 0.94f, 0.96f, 0.98f, 1.0f)
        drawEllipsoid(su, pos + Vec3(0.58f * scale, -0.04f * scale, -0.04f), 0.62f * scale, 0.36f * scale, 0.38f * scale, 0.95f, 0.97f, 0.99f, 1.0f)
        drawEllipsoid(su, pos + Vec3(0.12f * scale, 0.24f * scale, 0.02f), 0.52f * scale, 0.32f * scale, 0.34f * scale, 0.98f, 0.99f, 1.00f, 1.0f)
    }

    private fun ensureTriangulatedWall(w: Float, h: Float, isLeadArena: Boolean) {
        val key = "${w.toInt()}_${h.toInt()}_${if (isLeadArena) 1 else 0}"
        if (key == triWallDimsKey && triWallMeshes.isNotEmpty()) return
        triWallMeshes.forEach { it.mesh.release() }
        triWallDimsKey = key

        val palette = if (isLeadArena) {
            listOf(
                Triple(0.24f, 0.28f, 0.35f),
                Triple(0.32f, 0.34f, 0.38f),
                Triple(0.20f, 0.26f, 0.34f),
                Triple(0.42f, 0.38f, 0.32f),
                Triple(0.28f, 0.32f, 0.30f)
            )
        } else {
            // Warm taupe, pale sand, olive-grey, slate-blue & dark steel-blue matching reference top-left!
            listOf(
                Triple(0.70f, 0.62f, 0.50f),
                Triple(0.56f, 0.50f, 0.42f),
                Triple(0.46f, 0.49f, 0.42f),
                Triple(0.32f, 0.42f, 0.52f),
                Triple(0.24f, 0.34f, 0.46f)
            )
        }

        val cols = 4
        val rows = 4
        val dx = w / cols
        val dy = h / rows
        val built = mutableListOf<TriPanel>()
        var idx = 0
        for (ry in 0 until rows) {
            for (cx in 0 until cols) {
                fun jittered(ix: Int, iy: Int): Vec3 {
                    val isEdgeX = ix == 0 || ix == cols
                    val isEdgeY = iy == 0 || iy == rows
                    val jx = if (isEdgeX) 0f else sin((ix * 13 + iy * 7).toFloat()) * dx * 0.16f
                    val jy = if (isEdgeY) 0f else cos((ix * 5 + iy * 17).toFloat()) * dy * 0.14f
                    val jz = if (isEdgeX || isEdgeY) 0.02f else 0.02f + kotlin.math.abs(sin((ix * 3 + iy * 11).toFloat())) * 0.025f
                    return Vec3(ix * dx + jx, iy * dy + jy, jz)
                }
                val bl = jittered(cx, ry)
                val br = jittered(cx + 1, ry)
                val tl = jittered(cx, ry + 1)
                val tr = jittered(cx + 1, ry + 1)
                val flip = ((cx + ry) and 1) == 0
                val c1 = palette[(idx++) % palette.size]
                val c2 = palette[(idx++) % palette.size]
                if (flip) {
                    built += TriPanel(GlMesh(MeshBuilders.buildTriangle(bl, br, tr)), c1.first, c1.second, c1.third)
                    built += TriPanel(GlMesh(MeshBuilders.buildTriangle(bl, tr, tl)), c2.first, c2.second, c2.third)
                } else {
                    built += TriPanel(GlMesh(MeshBuilders.buildTriangle(bl, br, tl)), c1.first, c1.second, c1.third)
                    built += TriPanel(GlMesh(MeshBuilders.buildTriangle(br, tr, tl)), c2.first, c2.second, c2.third)
                }
            }
        }
        triWallMeshes = built
    }

    private fun drawTriangulatedIndoorWall(su: SolidUniforms, w: Float, h: Float, isLeadArena: Boolean) {
        ensureTriangulatedWall(w, h, isLeadArena)
        // Recessed dark seam plane behind panels so crisp panel gaps show between triangles
        su.bindNoTex()
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, w * 0.5f, h * 0.5f, -0.02f)
        Matrix.scaleM(modelMatrix, 0, w + 0.1f, h + 0.1f, 0.04f)
        drawSolidMesh(su, boxMesh!!, 0.10f, 0.11f, 0.13f, 0.98f)

        // Mix Bild 2 perforated M10 T-nut plywood panels & matte unperforated friction panels!
        Matrix.setIdentityM(modelMatrix, 0)
        triWallMeshes.forEachIndexed { i, p ->
            val texId = if ((i % 3) != 0) textures.plywoodTnut else textures.plywoodPlain
            su.bindWorldTex(texId, 0.72f, 0.72f)
            drawSolidMesh(su, p.mesh, p.r, p.g, p.b, 0.90f)
        }
        su.bindNoTex()
    }

    private fun drawSolidMesh(su: SolidUniforms, mesh: GlMesh, r: Float, g: Float, b: Float, roughness: Float) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(su.uMVP, 1, false, mvpMatrix, 0)
        GLES30.glUniformMatrix4fv(su.uModel, 1, false, modelMatrix, 0)
        GLES30.glUniform3f(su.uColor, r, g, b)
        GLES30.glUniform1f(su.uRoughness, roughness)
        mesh.draw()
    }

    private fun getOrLoadRockPhotoTexture(resId: Int): Int {
        rockPhotoTexIds[resId]?.let { return it }
        val opts = BitmapFactory.Options().apply {
            inScaled = false
            inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
        }
        val ids = IntArray(1)
        GLES30.glGenTextures(1, ids, 0)
        val texId = ids[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_REPEAT)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_REPEAT)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)

        val bmp = BitmapFactory.decodeResource(context.resources, resId, opts)
        if (bmp != null) {
            GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bmp, 0)
            GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
            bmp.recycle()
        }
        rockPhotoTexIds[resId] = texId
        return texId
    }

    private fun initGripTexture(field: RockSurfaceField) {
        if (gripTexId == 0) {
            val ids = IntArray(1)
            GLES30.glGenTextures(1, ids, 0)
            gripTexId = ids[0]
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, gripTexId)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        }
        val buf = ByteBuffer.allocateDirect(field.rgbaBytes.size).order(ByteOrder.nativeOrder())
        buf.put(field.rgbaBytes)
        buf.position(0)
        gripBuffer = buf

        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, gripTexId)
        GLES30.glTexImage2D(
            GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA,
            field.mapWidth, field.mapHeight, 0,
            GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, buf
        )
        field.markTextureUploaded()
    }

    private fun uploadGripTexture(field: RockSurfaceField) {
        val buf = gripBuffer ?: return
        if (buf.capacity() != field.rgbaBytes.size) {
            initGripTexture(field)
            return
        }
        buf.position(0)
        buf.put(field.rgbaBytes)
        buf.position(0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, gripTexId)
        GLES30.glTexSubImage2D(
            GLES30.GL_TEXTURE_2D, 0, 0, 0,
            field.mapWidth, field.mapHeight,
            GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, buf
        )
    }
}
