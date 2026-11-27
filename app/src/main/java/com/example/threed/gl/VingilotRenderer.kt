package com.example.threed.gl

import android.content.Context
import android.graphics.Bitmap
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import com.example.model.AtmospherePreset
import com.example.model.CameraPreset
import com.example.model.EarendilCameraPreset
import com.example.model.MeshStats
import com.example.model.MiniVingilotCameraPreset
import com.example.model.RenderMode
import com.example.model.ViewerSubject
import com.example.model.VingilotSettings
import com.example.threed.mesh.EarendilCharacterBuilder
import com.example.threed.mesh.MaterialType
import com.example.threed.mesh.MiniVingilotBuilder
import com.example.threed.mesh.SubMesh
import com.example.threed.mesh.VingilotModel
import com.example.threed.mesh.VingilotRiggingBuilder
import com.example.threed.texture.MaterialTextures
import com.example.threed.texture.ProceduralTextureGenerator
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.IntBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class VingilotRenderer(
    private val context: Context,
    private val isWallpaper: Boolean = false,
    private val onStatsReady: ((MeshStats) -> Unit)? = null,
) : GLSurfaceView.Renderer {

    private data class GlSubMesh(
        val subMesh: SubMesh,
        val vboId: Int,
        val eboId: Int,
        val wireEboId: Int,
    )

    private data class GlMaterialTextures(
        val albedoId: Int,
        val normalId: Int,
        val roughAoId: Int,
    )

    @Volatile var settings: VingilotSettings = VingilotSettings()
    @Volatile var renderMode: RenderMode = RenderMode.REALISTIC_PBR
    @Volatile private var subject: ViewerSubject = ViewerSubject.SHIP_VINGILOT

    // Interactive camera state (target & smoothed values)
    @Volatile private var targetYaw = CameraPreset.FULL_SHIP.yawDeg
    @Volatile private var targetPitch = CameraPreset.FULL_SHIP.pitchDeg
    @Volatile private var targetDist = CameraPreset.FULL_SHIP.distance
    @Volatile private var targetCenterX = CameraPreset.FULL_SHIP.targetX
    @Volatile private var targetCenterY = CameraPreset.FULL_SHIP.targetY
    @Volatile private var targetCenterZ = CameraPreset.FULL_SHIP.targetZ

    private var curYaw = targetYaw
    private var curPitch = targetPitch
    private var curDist = targetDist
    private var curCenterX = targetCenterX
    private var curCenterY = targetCenterY
    private var curCenterZ = targetCenterZ

    @Volatile private var parallaxOffsetX = 0f
    @Volatile private var parallaxOffsetY = 0f
    @Volatile private var userInteracting = false

    private var shipProgram = 0
    private var oceanProgram = 0
    private var skyProgram = 0
    private var haloProgram = 0
    private var shadowProgram = 0
    private var brightProgram = 0
    private var blurProgram = 0
    private var compositeProgram = 0

    private var skyVbo = 0
    private var haloVbo = 0
    private var oceanVbo = 0
    private var oceanEbo = 0
    private var oceanIndexCount = 0

    // Offscreen Render Targets
    private val shadowSize = 1024
    private var shadowFbo = 0
    private var shadowDepthTex = 0

    private var reflFbo = 0
    private var reflColorTex = 0
    private var reflDepthRb = 0
    private var reflWidth = 1
    private var reflHeight = 1

    private var sceneFbo = 0
    private var sceneColorTex = 0
    private var sceneDepthRb = 0

    private var bloomFboA = 0
    private var bloomTexA = 0
    private var bloomFboB = 0
    private var bloomTexB = 0
    private var bloomWidth = 1
    private var bloomHeight = 1

    private var fboAllocatedW = 0
    private var fboAllocatedH = 0
    private var fbosReady = false

    private var shipModelData: VingilotModel? = null
    private var miniShipModelData: VingilotModel? = null
    private var heroModelData: VingilotModel? = null
    private val shipGlMeshes = ArrayList<GlSubMesh>()
    private val miniShipGlMeshes = ArrayList<GlSubMesh>()
    private val heroGlMeshes = ArrayList<GlSubMesh>()
    private val glTextures = HashMap<MaterialType, GlMaterialTextures>()

    @Volatile private var pendingTextures: Map<MaterialType, MaterialTextures>? = null
    @Volatile private var released = false
    private var glReady = false

    private var width = 1
    private var height = 1
    private var startTimeNs = System.nanoTime()
    private var lastFrameNs = System.nanoTime()

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val invVpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private val lightViewMatrix = FloatArray(16)
    private val lightProjMatrix = FloatArray(16)
    private val lightVpMatrix = FloatArray(16)

    private val reflViewMatrix = FloatArray(16)
    private val reflVpMatrix = FloatArray(16)
    private val invReflVpMatrix = FloatArray(16)
    private val reflMvpMatrix = FloatArray(16)

    private fun activeModelData(): VingilotModel? {
        if (isWallpaper) return shipModelData
        return when (subject) {
            ViewerSubject.HERO_EARENDIL -> heroModelData
            ViewerSubject.SHIP_MINI_VINGILOT -> miniShipModelData
            ViewerSubject.SHIP_VINGILOT -> shipModelData
        }
    }

    private fun activeGlMeshes(): List<GlSubMesh> {
        if (isWallpaper) return shipGlMeshes
        return when (subject) {
            ViewerSubject.HERO_EARENDIL -> heroGlMeshes
            ViewerSubject.SHIP_MINI_VINGILOT -> miniShipGlMeshes
            ViewerSubject.SHIP_VINGILOT -> shipGlMeshes
        }
    }

    fun setSubject(newSubject: ViewerSubject) {
        if (subject == newSubject) return
        subject = newSubject
        when (newSubject) {
            ViewerSubject.HERO_EARENDIL -> {
                if (glReady) ensureHeroUploaded()
                applyEarendilCameraPreset(EarendilCameraPreset.FULL_HERO)
                heroModelData?.stats?.let { onStatsReady?.invoke(it) }
            }
            ViewerSubject.SHIP_MINI_VINGILOT -> {
                if (glReady) ensureMiniShipUploaded()
                applyMiniVingilotCameraPreset(MiniVingilotCameraPreset.FULL_BOAT)
                miniShipModelData?.stats?.let { onStatsReady?.invoke(it) }
            }
            ViewerSubject.SHIP_VINGILOT -> {
                applyCameraPreset(CameraPreset.FULL_SHIP)
                shipModelData?.stats?.let { onStatsReady?.invoke(it) }
            }
        }
    }

    private fun ensureHeroUploaded() {
        if (isWallpaper || heroModelData != null) return
        val heroModel = EarendilCharacterBuilder.buildCompleteEarendil()
        heroModelData = heroModel
        uploadSubMeshes(heroModel, heroGlMeshes)
    }

    private fun ensureMiniShipUploaded() {
        if (isWallpaper || miniShipModelData != null) return
        val miniModel = MiniVingilotBuilder.buildCompleteMiniVingilot()
        miniShipModelData = miniModel
        uploadSubMeshes(miniModel, miniShipGlMeshes)
    }

    fun applyCameraPreset(preset: CameraPreset) {
        targetYaw = preset.yawDeg
        targetPitch = preset.pitchDeg
        targetDist = preset.distance
        targetCenterX = preset.targetX
        targetCenterY = preset.targetY
        targetCenterZ = preset.targetZ
    }

    fun applyMiniVingilotCameraPreset(preset: MiniVingilotCameraPreset) {
        targetYaw = preset.yawDeg
        targetPitch = preset.pitchDeg
        targetDist = preset.distance
        targetCenterX = preset.targetX
        targetCenterY = preset.targetY
        targetCenterZ = preset.targetZ
    }

    fun applyEarendilCameraPreset(preset: EarendilCameraPreset) {
        targetYaw = preset.yawDeg
        targetPitch = preset.pitchDeg
        targetDist = preset.distance
        targetCenterX = preset.targetX
        targetCenterY = preset.targetY
        targetCenterZ = preset.targetZ
    }

    fun orbitBy(deltaYawDeg: Float, deltaPitchDeg: Float) {
        userInteracting = true
        targetYaw += deltaYawDeg
        targetPitch = (targetPitch + deltaPitchDeg).coerceIn(-12f, 68f)
    }

    fun endInteraction() {
        userInteracting = false
    }

    fun zoomBy(scaleFactor: Float) {
        targetDist = (targetDist / scaleFactor).coerceIn(1.05f, 16.5f)
    }

    fun panBy(dx: Float, dy: Float) {
        val yawRad = Math.toRadians(curYaw.toDouble()).toFloat()
        val rightX = cos(yawRad)
        val rightZ = -sin(yawRad)
        val scale = curDist * 0.0014f
        targetCenterX = (targetCenterX - rightX * dx * scale).coerceIn(-2.2f, 2.2f)
        targetCenterZ = (targetCenterZ - rightZ * dx * scale).coerceIn(-2.8f, 3.2f)
        targetCenterY = (targetCenterY + dy * scale).coerceIn(0.15f, 4.2f)
    }

    fun setWallpaperParallax(xOffset: Float, yOffset: Float) {
        parallaxOffsetX = (xOffset - 0.5f) * 26f
        parallaxOffsetY = (yOffset - 0.5f) * 6f
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glDepthFunc(GLES30.GL_LEQUAL)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_BACK)

        shipProgram = ShaderCompiler.buildProgram(ShipShaders.VERTEX, ShipShaders.FRAGMENT)
        oceanProgram = ShaderCompiler.buildProgram(OceanShaders.VERTEX, OceanShaders.FRAGMENT)
        skyProgram = ShaderCompiler.buildProgram(SkyShaders.VERTEX, SkyShaders.FRAGMENT)
        haloProgram = ShaderCompiler.buildProgram(HaloShaders.VERTEX, HaloShaders.FRAGMENT)
        shadowProgram = ShaderCompiler.buildProgram(ShadowShaders.VERTEX, ShadowShaders.FRAGMENT)
        brightProgram = ShaderCompiler.buildProgram(PostShaders.VERTEX, PostShaders.BRIGHT_PASS)
        blurProgram = ShaderCompiler.buildProgram(PostShaders.VERTEX, PostShaders.BLUR)
        compositeProgram = ShaderCompiler.buildProgram(PostShaders.VERTEX, PostShaders.COMPOSITE)

        uploadSkyAndHaloBuffers()
        uploadOceanMesh()
        uploadVingilotModelAndTextures()
        initShadowFbo()
        glReady = true

        if (isWallpaper) {
            targetDist = settings.wallpaperDistance
            curDist = settings.wallpaperDistance
        }
        startTimeNs = System.nanoTime()
        lastFrameNs = startTimeNs
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        this.width = width.coerceAtLeast(1)
        this.height = height.coerceAtLeast(1)
        GLES30.glViewport(0, 0, this.width, this.height)
        val aspect = this.width.toFloat() / this.height.toFloat()
        val fov = if (aspect < 0.7f) 50f else 44f
        Matrix.perspectiveM(projMatrix, 0, fov, aspect, 0.15f, 160f)
        ensureOffscreenFbos(this.width, this.height)
    }

    override fun onDrawFrame(gl: GL10?) {
        consumePendingTexturesIfReady()
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.05f)
        lastFrameNs = now
        val timeSec = ((now - startTimeNs) / 1_000_000_000.0).toFloat()

        val s = settings
        if (s.autoOrbit && !userInteracting && !isWallpaper) {
            targetYaw += dt * 7.5f
        } else if (isWallpaper) {
            targetYaw = if (s.autoOrbit) 34f + sin(timeSec * 0.14f) * 14f else 36f
            targetDist = s.wallpaperDistance
        }

        val smooth = (1f - kotlin.math.exp(-dt * 7.5f))
        curYaw += (targetYaw - curYaw) * smooth
        curPitch += (targetPitch - curPitch) * smooth
        curDist += (targetDist - curDist) * smooth
        curCenterX += (targetCenterX - curCenterX) * smooth
        curCenterY += (targetCenterY - curCenterY) * smooth
        curCenterZ += (targetCenterZ - curCenterZ) * smooth

        val effectiveYaw = curYaw + if (isWallpaper && s.homeParallax) parallaxOffsetX else 0f
        val effectivePitch = (curPitch + if (isWallpaper && s.homeParallax) parallaxOffsetY else 0f).coerceIn(-12f, 68f)

        val yawRad = Math.toRadians(effectiveYaw.toDouble()).toFloat()
        val pitchRad = Math.toRadians(effectivePitch.toDouble()).toFloat()
        val camX = curCenterX + curDist * cos(pitchRad) * sin(yawRad)
        val camY = (curCenterY + curDist * sin(pitchRad)).coerceAtLeast(0.22f)
        val camZ = curCenterZ + curDist * cos(pitchRad) * cos(yawRad)

        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, curCenterX, curCenterY, curCenterZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
        Matrix.invertM(invVpMatrix, 0, vpMatrix, 0)

        val atmo = s.atmosphere

        val isHero = !isWallpaper && subject == ViewerSubject.HERO_EARENDIL

        if (isHero) {
            Matrix.setIdentityM(modelMatrix, 0)
        } else {
            // Ship Model Matrix (gentle ocean swell pitch & roll)
            val waveAmp = if (s.showOcean) s.waveIntensity else s.waveIntensity * 0.25f
            val bobY = sin(timeSec * 1.25f) * 0.055f * waveAmp
            val rollDeg = sin(timeSec * 0.95f) * 2.2f * waveAmp
            val pitchDeg = cos(timeSec * 1.15f) * 1.4f * waveAmp
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, 0f, bobY, 0f)
            Matrix.rotateM(modelMatrix, 0, rollDeg, 0f, 0f, 1f)
            Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
        }
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        val rawSil = activeModelData()?.silmarilPos ?: when {
            isHero -> EarendilCharacterBuilder.HERO_SILMARIL_POS
            !isWallpaper && subject == ViewerSubject.SHIP_MINI_VINGILOT -> MiniVingilotBuilder.MINI_SILMARIL_POS
            else -> VingilotRiggingBuilder.SILMARIL_PEAK_POS
        }
        val silWorld = FloatArray(4)
        Matrix.multiplyMV(silWorld, 0, modelMatrix, 0, floatArrayOf(rawSil[0], rawSil[1], rawSil[2], 1f), 0)

        if (renderMode == RenderMode.WIREFRAME) {
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
            GLES30.glViewport(0, 0, width, height)
            GLES30.glClearColor(0.02f, 0.04f, 0.10f, 1f)
            GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
            drawSky(timeSec, atmo, s.starDensity, invVpMatrix)
            drawShip(
                timeSec, camX, camY, camZ, atmo, s, silWorld, mvpMatrix,
                clipBelowWater = false,
                useWaterline = !isHero && s.showOcean,
            )
            return
        }

        if (fboAllocatedW != width || fboAllocatedH != height) {
            ensureOffscreenFbos(width, height)
        }

        // 1. Directional Shadow Map Pass
        computeLightMatrix(atmo.sunDir, isHero = isHero)
        if (shadowFbo != 0 && shadowProgram != 0) {
            renderShadowPass(timeSec, s.windStrength)
        }

        // 2. Planar Ocean Reflection Pass (render mirrored camera view into reflFbo)
        var hasReflection = false
        if (!isHero && s.showOcean && fbosReady && reflFbo != 0) {
            renderPlanarReflectionPass(timeSec, camX, camY, camZ, atmo, s, silWorld)
            hasReflection = true
        }

        // 3. Main HDR-like Scene Pass (either into sceneFbo for Bloom or fallback to FBO 0)
        val usePost = fbosReady && sceneFbo != 0 && brightProgram != 0 && blurProgram != 0 && compositeProgram != 0
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, if (usePost) sceneFbo else 0)
        GLES30.glViewport(0, 0, width, height)
        GLES30.glClearColor(0.02f, 0.04f, 0.10f, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        drawSky(timeSec, atmo, s.starDensity, invVpMatrix)

        if (!isHero && s.showOcean) {
            drawOcean(timeSec, camX, camY, camZ, atmo, s.waveIntensity, silWorld, s.silmarilGlow, hasReflection)
        }

        drawShip(
            timeSec, camX, camY, camZ, atmo, s, silWorld, mvpMatrix,
            clipBelowWater = false,
            useWaterline = !isHero && s.showOcean,
        )
        drawSilmarilHalo(silWorld, s.silmarilGlow, timeSec, vpMatrix, viewMatrix, isHero = isHero)

        // 4. Multi-Pass Bloom + ACES Composite to Default Screen FBO 0
        if (usePost) {
            renderBloomAndComposite(s.silmarilGlow)
        }
    }

    private fun computeLightMatrix(sunDir: FloatArray, isHero: Boolean) {
        val len = sqrt(sunDir[0] * sunDir[0] + sunDir[1] * sunDir[1] + sunDir[2] * sunDir[2]).coerceAtLeast(0.001f)
        val lx = sunDir[0] / len
        val ly = (sunDir[1] / len).coerceAtLeast(0.22f)
        val lz = sunDir[2] / len
        val upX = if (abs(ly) > 0.96f) 1f else 0f
        val upY = if (abs(ly) > 0.96f) 0f else 1f
        if (isHero) {
            val dist = 6.5f
            Matrix.setLookAtM(
                lightViewMatrix, 0,
                lx * dist, 1.05f + ly * dist, lz * dist,
                0f, 1.05f, 0f,
                upX, upY, 0f,
            )
            Matrix.orthoM(lightProjMatrix, 0, -1.8f, 1.8f, -1.5f, 2.5f, 1.0f, 14.0f)
        } else {
            val dist = 14.5f
            Matrix.setLookAtM(
                lightViewMatrix, 0,
                lx * dist, 1.5f + ly * dist, lz * dist,
                0f, 1.5f, 0.1f,
                upX, upY, 0f,
            )
            Matrix.orthoM(lightProjMatrix, 0, -5.6f, 5.6f, -5.0f, 5.8f, 2.0f, 28.0f)
        }
        Matrix.multiplyMM(lightVpMatrix, 0, lightProjMatrix, 0, lightViewMatrix, 0)
    }

    private fun renderShadowPass(timeSec: Float, windStrength: Float) {
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, shadowFbo)
        GLES30.glViewport(0, 0, shadowSize, shadowSize)
        GLES30.glClear(GLES30.GL_DEPTH_BUFFER_BIT)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_FRONT)

        GLES30.glUseProgram(shadowProgram)
        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(shadowProgram, "uLightVP"), 1, false, lightVpMatrix, 0)
        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(shadowProgram, "uModel"), 1, false, modelMatrix, 0)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(shadowProgram, "uTime"), timeSec)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(shadowProgram, "uWindStrength"), windStrength)
        val uIsSailLoc = GLES30.glGetUniformLocation(shadowProgram, "uIsSail")

        val stride = SubMesh.FLOATS_PER_VERTEX * 4
        for (glMesh in activeGlMeshes()) {
            val mat = glMesh.subMesh.material
            if (mat.emissiveBoost > 0.01f) continue
            if (mat.doubleSided) {
                GLES30.glDisable(GLES30.GL_CULL_FACE)
            } else {
                GLES30.glEnable(GLES30.GL_CULL_FACE)
            }
            GLES30.glUniform1f(uIsSailLoc, if (glMesh.subMesh.isSail) 1f else 0f)

            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, glMesh.vboId)
            GLES30.glEnableVertexAttribArray(0)
            GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
            GLES30.glEnableVertexAttribArray(1)
            GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 12)
            GLES30.glEnableVertexAttribArray(4)
            GLES30.glVertexAttribPointer(4, 1, GLES30.GL_FLOAT, false, stride, 44)

            GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, glMesh.eboId)
            GLES30.glDrawElements(GLES30.GL_TRIANGLES, glMesh.subMesh.indices.size, GLES30.GL_UNSIGNED_INT, 0)
        }
        GLES30.glDisableVertexAttribArray(0)
        GLES30.glDisableVertexAttribArray(1)
        GLES30.glDisableVertexAttribArray(4)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, 0)
        GLES30.glCullFace(GLES30.GL_BACK)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
    }

    private fun renderPlanarReflectionPass(
        timeSec: Float,
        camX: Float,
        camY: Float,
        camZ: Float,
        atmo: AtmospherePreset,
        s: VingilotSettings,
        silWorld: FloatArray,
    ) {
        val waterPlaneY = -0.07f
        val reflCamY = 2f * waterPlaneY - camY
        val reflCenterY = 2f * waterPlaneY - curCenterY
        Matrix.setLookAtM(
            reflViewMatrix, 0,
            camX, reflCamY, camZ,
            curCenterX, reflCenterY, curCenterZ,
            0f, 1f, 0f,
        )
        Matrix.multiplyMM(reflVpMatrix, 0, projMatrix, 0, reflViewMatrix, 0)
        Matrix.invertM(invReflVpMatrix, 0, reflVpMatrix, 0)
        Matrix.multiplyMM(reflMvpMatrix, 0, reflVpMatrix, 0, modelMatrix, 0)

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, reflFbo)
        GLES30.glViewport(0, 0, reflWidth, reflHeight)
        GLES30.glClearColor(atmo.skyHorizon[0], atmo.skyHorizon[1], atmo.skyHorizon[2], 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        drawSky(timeSec, atmo, s.starDensity, invReflVpMatrix)
        drawShip(
            timeSec, camX, reflCamY, camZ, atmo, s, silWorld, reflMvpMatrix,
            clipBelowWater = true,
            useWaterline = s.showOcean,
        )
        drawSilmarilHalo(silWorld, s.silmarilGlow, timeSec, reflVpMatrix, reflViewMatrix, isHero = false)
    }

    private fun renderBloomAndComposite(silmarilGlow: Float) {
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        GLES30.glDisable(GLES30.GL_BLEND)

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, skyVbo)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 8, 0)

        // Pass A: Bright-pass filter into bloomFboA
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, bloomFboA)
        GLES30.glViewport(0, 0, bloomWidth, bloomHeight)
        GLES30.glUseProgram(brightProgram)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, sceneColorTex)
        GLES30.glUniform1i(GLES30.glGetUniformLocation(brightProgram, "uSceneTex"), 0)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(brightProgram, "uBloomBoost"), 0.85f + 0.65f * silmarilGlow)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)

        // Pass B: Horizontal Gaussian blur bloomTexA -> bloomFboB
        GLES30.glUseProgram(blurProgram)
        val uTexLoc = GLES30.glGetUniformLocation(blurProgram, "uTex")
        val uOffsetLoc = GLES30.glGetUniformLocation(blurProgram, "uTexelOffset")

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, bloomFboB)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, bloomTexA)
        GLES30.glUniform1i(uTexLoc, 0)
        GLES30.glUniform2f(uOffsetLoc, 1.35f / bloomWidth.toFloat(), 0f)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)

        // Pass C: Vertical Gaussian blur bloomTexB -> bloomFboA
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, bloomFboA)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, bloomTexB)
        GLES30.glUniform2f(uOffsetLoc, 0f, 1.35f / bloomHeight.toFloat())
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)

        // Pass D: Final ACES tone-mapped composite to screen FBO 0
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
        GLES30.glViewport(0, 0, width, height)
        GLES30.glUseProgram(compositeProgram)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, sceneColorTex)
        GLES30.glUniform1i(GLES30.glGetUniformLocation(compositeProgram, "uSceneTex"), 0)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, bloomTexA)
        GLES30.glUniform1i(GLES30.glGetUniformLocation(compositeProgram, "uBloomTex"), 1)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)

        GLES30.glDisableVertexAttribArray(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
    }

    private fun drawSky(timeSec: Float, atmo: AtmospherePreset, starDensity: Float, invVp: FloatArray) {
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        GLES30.glUseProgram(skyProgram)

        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(skyProgram, "uInvVP"), 1, false, invVp, 0)
        GLES30.glUniform3fv(GLES30.glGetUniformLocation(skyProgram, "uSkyZenith"), 1, atmo.skyZenith, 0)
        GLES30.glUniform3fv(GLES30.glGetUniformLocation(skyProgram, "uSkyHorizon"), 1, atmo.skyHorizon, 0)
        GLES30.glUniform3fv(GLES30.glGetUniformLocation(skyProgram, "uSunDir"), 1, atmo.sunDir, 0)
        GLES30.glUniform3fv(GLES30.glGetUniformLocation(skyProgram, "uSunColor"), 1, atmo.sunColor, 0)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(skyProgram, "uTime"), timeSec)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(skyProgram, "uStarDensity"), starDensity)
        GLES30.glUniform1f(
            GLES30.glGetUniformLocation(skyProgram, "uAuroraBoost"),
            if (atmo == AtmospherePreset.SKY_VOYAGE) 1f else 0.12f,
        )

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, skyVbo)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 8, 0)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
        GLES30.glDisableVertexAttribArray(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
    }

    private fun drawOcean(
        timeSec: Float,
        camX: Float,
        camY: Float,
        camZ: Float,
        atmo: AtmospherePreset,
        waveIntensity: Float,
        silWorld: FloatArray,
        silGlow: Float,
        hasReflection: Boolean,
    ) {
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glUseProgram(oceanProgram)

        if (hasReflection && reflColorTex != 0) {
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, reflColorTex)
            GLES30.glUniform1i(GLES30.glGetUniformLocation(oceanProgram, "uReflectionMap"), 0)
            GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(oceanProgram, "uReflVP"), 1, false, reflVpMatrix, 0)
            GLES30.glUniform1f(GLES30.glGetUniformLocation(oceanProgram, "uHasReflection"), 1f)
        } else {
            GLES30.glUniform1f(GLES30.glGetUniformLocation(oceanProgram, "uHasReflection"), 0f)
        }

        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(oceanProgram, "uVP"), 1, false, vpMatrix, 0)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(oceanProgram, "uTime"), timeSec)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(oceanProgram, "uWaveIntensity"), waveIntensity)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(oceanProgram, "uCameraPos"), camX, camY, camZ)
        GLES30.glUniform3fv(GLES30.glGetUniformLocation(oceanProgram, "uSunDir"), 1, atmo.sunDir, 0)
        GLES30.glUniform3fv(GLES30.glGetUniformLocation(oceanProgram, "uSunColor"), 1, atmo.sunColor, 0)
        GLES30.glUniform3fv(GLES30.glGetUniformLocation(oceanProgram, "uSkyHorizon"), 1, atmo.skyHorizon, 0)
        GLES30.glUniform3fv(GLES30.glGetUniformLocation(oceanProgram, "uSkyZenith"), 1, atmo.skyZenith, 0)
        GLES30.glUniform3fv(GLES30.glGetUniformLocation(oceanProgram, "uOceanDeep"), 1, atmo.oceanDeep, 0)
        GLES30.glUniform3fv(GLES30.glGetUniformLocation(oceanProgram, "uOceanShallow"), 1, atmo.oceanShallow, 0)
        GLES30.glUniform3fv(GLES30.glGetUniformLocation(oceanProgram, "uFogColor"), 1, atmo.fogColor, 0)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(oceanProgram, "uSilmarilPos"), silWorld[0], silWorld[1], silWorld[2])
        GLES30.glUniform1f(GLES30.glGetUniformLocation(oceanProgram, "uSilmarilGlow"), silGlow)

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, oceanVbo)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, oceanEbo)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 8, 0)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, oceanIndexCount, GLES30.GL_UNSIGNED_INT, 0)
        GLES30.glDisableVertexAttribArray(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    private fun drawShip(
        timeSec: Float,
        camX: Float,
        camY: Float,
        camZ: Float,
        atmo: AtmospherePreset,
        s: VingilotSettings,
        silWorld: FloatArray,
        mvpMat: FloatArray,
        clipBelowWater: Boolean,
        useWaterline: Boolean,
    ) {
        GLES30.glUseProgram(shipProgram)

        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(shipProgram, "uMVP"), 1, false, mvpMat, 0)
        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(shipProgram, "uModel"), 1, false, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(shipProgram, "uLightVP"), 1, false, lightVpMatrix, 0)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(shipProgram, "uTime"), timeSec)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(shipProgram, "uWindStrength"), s.windStrength)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(shipProgram, "uCameraPos"), camX, camY, camZ)
        GLES30.glUniform3fv(GLES30.glGetUniformLocation(shipProgram, "uSunDir"), 1, atmo.sunDir, 0)
        GLES30.glUniform3fv(GLES30.glGetUniformLocation(shipProgram, "uSunColor"), 1, atmo.sunColor, 0)
        GLES30.glUniform3fv(GLES30.glGetUniformLocation(shipProgram, "uAmbientColor"), 1, atmo.ambientColor, 0)
        GLES30.glUniform3fv(GLES30.glGetUniformLocation(shipProgram, "uFogColor"), 1, atmo.fogColor, 0)
        GLES30.glUniform3fv(GLES30.glGetUniformLocation(shipProgram, "uSkyZenith"), 1, atmo.skyZenith, 0)
        GLES30.glUniform3fv(GLES30.glGetUniformLocation(shipProgram, "uSkyHorizon"), 1, atmo.skyHorizon, 0)
        GLES30.glUniform3fv(GLES30.glGetUniformLocation(shipProgram, "uOceanDeep"), 1, atmo.oceanDeep, 0)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(shipProgram, "uSilmarilPos"), silWorld[0], silWorld[1], silWorld[2])
        GLES30.glUniform1f(GLES30.glGetUniformLocation(shipProgram, "uSilmarilGlow"), s.silmarilGlow)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(shipProgram, "uClipBelowWater"), if (clipBelowWater) 1f else 0f)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(shipProgram, "uWetWaterline"), if (useWaterline) 1f else 0f)

        val isWire = renderMode == RenderMode.WIREFRAME
        GLES30.glUniform1f(GLES30.glGetUniformLocation(shipProgram, "uWireframe"), if (isWire) 1f else 0f)

        val uAlbedoLoc = GLES30.glGetUniformLocation(shipProgram, "uAlbedoMap")
        val uNormalLoc = GLES30.glGetUniformLocation(shipProgram, "uNormalMap")
        val uRoughAoLoc = GLES30.glGetUniformLocation(shipProgram, "uRoughAoMap")
        val uShadowLoc = GLES30.glGetUniformLocation(shipProgram, "uShadowMap")
        val uRoughLoc = GLES30.glGetUniformLocation(shipProgram, "uRoughness")
        val uMetalLoc = GLES30.glGetUniformLocation(shipProgram, "uMetallic")
        val uSpecLoc = GLES30.glGetUniformLocation(shipProgram, "uSpecular")
        val uEmissiveLoc = GLES30.glGetUniformLocation(shipProgram, "uEmissiveBoost")
        val uIsSailLoc = GLES30.glGetUniformLocation(shipProgram, "uIsSail")

        if (shadowDepthTex != 0) {
            GLES30.glActiveTexture(GLES30.GL_TEXTURE3)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shadowDepthTex)
            GLES30.glUniform1i(uShadowLoc, 3)
        }

        val stride = SubMesh.FLOATS_PER_VERTEX * 4
        for (glMesh in activeGlMeshes()) {
            val mat = glMesh.subMesh.material
            if (mat.doubleSided || isWire) {
                GLES30.glDisable(GLES30.GL_CULL_FACE)
            } else {
                GLES30.glEnable(GLES30.GL_CULL_FACE)
            }

            val texMat = when (mat) {
                MaterialType.SILMARIL_GEM, MaterialType.LANTERN_GLOW -> MaterialType.SILVER_MITHRIL
                else -> mat
            }
            val texSet = glTextures[texMat]
            if (texSet != null) {
                GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texSet.albedoId)
                GLES30.glUniform1i(uAlbedoLoc, 0)

                GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texSet.normalId)
                GLES30.glUniform1i(uNormalLoc, 1)

                GLES30.glActiveTexture(GLES30.GL_TEXTURE2)
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texSet.roughAoId)
                GLES30.glUniform1i(uRoughAoLoc, 2)
            }

            GLES30.glUniform1f(uRoughLoc, mat.roughness)
            GLES30.glUniform1f(uMetalLoc, mat.metallic)
            GLES30.glUniform1f(uSpecLoc, mat.specular)
            GLES30.glUniform1f(uEmissiveLoc, mat.emissiveBoost)
            GLES30.glUniform1f(uIsSailLoc, if (glMesh.subMesh.isSail) 1f else 0f)

            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, glMesh.vboId)
            GLES30.glEnableVertexAttribArray(0)
            GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
            GLES30.glEnableVertexAttribArray(1)
            GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 12)
            GLES30.glEnableVertexAttribArray(2)
            GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, stride, 24)
            GLES30.glEnableVertexAttribArray(3)
            GLES30.glVertexAttribPointer(3, 3, GLES30.GL_FLOAT, false, stride, 32)
            GLES30.glEnableVertexAttribArray(4)
            GLES30.glVertexAttribPointer(4, 1, GLES30.GL_FLOAT, false, stride, 44)

            if (isWire) {
                GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, glMesh.wireEboId)
                GLES30.glDrawElements(GLES30.GL_LINES, glMesh.subMesh.wireIndices.size, GLES30.GL_UNSIGNED_INT, 0)
            } else {
                GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, glMesh.eboId)
                GLES30.glDrawElements(GLES30.GL_TRIANGLES, glMesh.subMesh.indices.size, GLES30.GL_UNSIGNED_INT, 0)
            }
        }

        for (i in 0..4) GLES30.glDisableVertexAttribArray(i)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, 0)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
    }

    private fun drawSilmarilHalo(
        silWorld: FloatArray,
        silGlow: Float,
        timeSec: Float,
        vpMat: FloatArray,
        vMat: FloatArray,
        isHero: Boolean,
    ) {
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_ONE, GLES30.GL_ONE)
        GLES30.glDepthMask(false)
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        GLES30.glUseProgram(haloProgram)

        val camRight = floatArrayOf(vMat[0], vMat[4], vMat[8])
        val camUp = floatArrayOf(vMat[1], vMat[5], vMat[9])
        val pulse = 0.92f + 0.08f * sin(timeSec * 2.8f)

        val baseSize = if (isHero) 0.26f else 0.85f
        val baseGlow = if (isHero) 0.90f else 0.95f

        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(haloProgram, "uVP"), 1, false, vpMat, 0)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(haloProgram, "uWorldCenter"), silWorld[0], silWorld[1], silWorld[2])
        GLES30.glUniform3fv(GLES30.glGetUniformLocation(haloProgram, "uCamRight"), 1, camRight, 0)
        GLES30.glUniform3fv(GLES30.glGetUniformLocation(haloProgram, "uCamUp"), 1, camUp, 0)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(haloProgram, "uSize"), baseSize * (0.65f + 0.35f * silGlow) * pulse)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(haloProgram, "uGlow"), silGlow * baseGlow)

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, haloVbo)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 8, 0)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)

        val uCenterLoc = GLES30.glGetUniformLocation(haloProgram, "uWorldCenter")
        val uSizeLoc = GLES30.glGetUniformLocation(haloProgram, "uSize")
        val uGlowLoc = GLES30.glGetUniformLocation(haloProgram, "uGlow")
        val lanternWorld = FloatArray(4)
        val lanterns = activeModelData()?.lanternPositions.orEmpty()
        val accentSize = if (isHero) 0.09f else 0.24f
        val accentGlow = if (isHero) 0.28f else 0.44f
        for (i in lanterns.indices) {
            val lp = lanterns[i]
            Matrix.multiplyMV(lanternWorld, 0, modelMatrix, 0, floatArrayOf(lp[0], lp[1], lp[2], 1f), 0)
            val flicker = 0.92f + 0.08f * sin(timeSec * 3.6f + i * 1.7f)
            GLES30.glUniform3f(uCenterLoc, lanternWorld[0], lanternWorld[1], lanternWorld[2])
            GLES30.glUniform1f(uSizeLoc, accentSize * flicker)
            GLES30.glUniform1f(uGlowLoc, accentGlow * flicker)
            GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
        }

        GLES30.glDisableVertexAttribArray(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)

        GLES30.glDepthMask(true)
        GLES30.glDisable(GLES30.GL_BLEND)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
    }

    private fun initShadowFbo() {
        deleteShadowFbo()
        val tex = IntArray(1)
        val fbo = IntArray(1)
        GLES30.glGenTextures(1, tex, 0)
        shadowDepthTex = tex[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shadowDepthTex)
        GLES30.glTexImage2D(
            GLES30.GL_TEXTURE_2D, 0, GLES30.GL_DEPTH_COMPONENT24,
            shadowSize, shadowSize, 0,
            GLES30.GL_DEPTH_COMPONENT, GLES30.GL_UNSIGNED_INT, null,
        )
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_NEAREST)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_NEAREST)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)

        GLES30.glGenFramebuffers(1, fbo, 0)
        shadowFbo = fbo[0]
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, shadowFbo)
        GLES30.glFramebufferTexture2D(
            GLES30.GL_FRAMEBUFFER, GLES30.GL_DEPTH_ATTACHMENT,
            GLES30.GL_TEXTURE_2D, shadowDepthTex, 0,
        )
        GLES30.glDrawBuffers(1, intArrayOf(GLES30.GL_NONE), 0)
        GLES30.glReadBuffer(GLES30.GL_NONE)
        if (GLES30.glCheckFramebufferStatus(GLES30.GL_FRAMEBUFFER) != GLES30.GL_FRAMEBUFFER_COMPLETE) {
            deleteShadowFbo()
        }
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
    }

    private fun ensureOffscreenFbos(w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        deleteScreenSizedFbos()

        fboAllocatedW = w
        fboAllocatedH = h
        reflWidth = (w / 2).coerceAtLeast(1)
        reflHeight = (h / 2).coerceAtLeast(1)
        bloomWidth = (w / 4).coerceAtLeast(1)
        bloomHeight = (h / 4).coerceAtLeast(1)

        val refl = createColorDepthFbo(reflWidth, reflHeight, GLES30.GL_DEPTH_COMPONENT16)
        val scene = createColorDepthFbo(w, h, GLES30.GL_DEPTH_COMPONENT24)
        val bloomA = createColorOnlyFbo(bloomWidth, bloomHeight)
        val bloomB = createColorOnlyFbo(bloomWidth, bloomHeight)

        if (refl != null && scene != null && bloomA != null && bloomB != null) {
            reflFbo = refl[0]; reflColorTex = refl[1]; reflDepthRb = refl[2]
            sceneFbo = scene[0]; sceneColorTex = scene[1]; sceneDepthRb = scene[2]
            bloomFboA = bloomA[0]; bloomTexA = bloomA[1]
            bloomFboB = bloomB[0]; bloomTexB = bloomB[1]
            fbosReady = true
        } else {
            refl?.let { deleteColorDepthIds(it[0], it[1], it[2]) }
            scene?.let { deleteColorDepthIds(it[0], it[1], it[2]) }
            bloomA?.let { deleteColorOnlyIds(it[0], it[1]) }
            bloomB?.let { deleteColorOnlyIds(it[0], it[1]) }
            fbosReady = false
        }
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
    }

    private fun createColorDepthFbo(w: Int, h: Int, depthFmt: Int): IntArray? {
        val tex = IntArray(1)
        val rb = IntArray(1)
        val fbo = IntArray(1)
        GLES30.glGenTextures(1, tex, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex[0])
        GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA8, w, h, 0, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, null)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)

        GLES30.glGenRenderbuffers(1, rb, 0)
        GLES30.glBindRenderbuffer(GLES30.GL_RENDERBUFFER, rb[0])
        GLES30.glRenderbufferStorage(GLES30.GL_RENDERBUFFER, depthFmt, w, h)

        GLES30.glGenFramebuffers(1, fbo, 0)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fbo[0])
        GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_COLOR_ATTACHMENT0, GLES30.GL_TEXTURE_2D, tex[0], 0)
        GLES30.glFramebufferRenderbuffer(GLES30.GL_FRAMEBUFFER, GLES30.GL_DEPTH_ATTACHMENT, GLES30.GL_RENDERBUFFER, rb[0])

        val ok = GLES30.glCheckFramebufferStatus(GLES30.GL_FRAMEBUFFER) == GLES30.GL_FRAMEBUFFER_COMPLETE
        return if (ok) intArrayOf(fbo[0], tex[0], rb[0]) else {
            deleteColorDepthIds(fbo[0], tex[0], rb[0])
            null
        }
    }

    private fun createColorOnlyFbo(w: Int, h: Int): IntArray? {
        val tex = IntArray(1)
        val fbo = IntArray(1)
        GLES30.glGenTextures(1, tex, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex[0])
        GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA8, w, h, 0, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, null)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)

        GLES30.glGenFramebuffers(1, fbo, 0)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fbo[0])
        GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_COLOR_ATTACHMENT0, GLES30.GL_TEXTURE_2D, tex[0], 0)

        val ok = GLES30.glCheckFramebufferStatus(GLES30.GL_FRAMEBUFFER) == GLES30.GL_FRAMEBUFFER_COMPLETE
        return if (ok) intArrayOf(fbo[0], tex[0]) else {
            deleteColorOnlyIds(fbo[0], tex[0])
            null
        }
    }

    private fun deleteShadowFbo() {
        if (shadowFbo != 0) GLES30.glDeleteFramebuffers(1, intArrayOf(shadowFbo), 0)
        if (shadowDepthTex != 0) GLES30.glDeleteTextures(1, intArrayOf(shadowDepthTex), 0)
        shadowFbo = 0
        shadowDepthTex = 0
    }

    private fun deleteScreenSizedFbos() {
        deleteColorDepthIds(reflFbo, reflColorTex, reflDepthRb)
        deleteColorDepthIds(sceneFbo, sceneColorTex, sceneDepthRb)
        deleteColorOnlyIds(bloomFboA, bloomTexA)
        deleteColorOnlyIds(bloomFboB, bloomTexB)
        reflFbo = 0; reflColorTex = 0; reflDepthRb = 0
        sceneFbo = 0; sceneColorTex = 0; sceneDepthRb = 0
        bloomFboA = 0; bloomTexA = 0
        bloomFboB = 0; bloomTexB = 0
        fbosReady = false
    }

    private fun deleteColorDepthIds(fbo: Int, tex: Int, rb: Int) {
        if (fbo != 0) GLES30.glDeleteFramebuffers(1, intArrayOf(fbo), 0)
        if (tex != 0) GLES30.glDeleteTextures(1, intArrayOf(tex), 0)
        if (rb != 0) GLES30.glDeleteRenderbuffers(1, intArrayOf(rb), 0)
    }

    private fun deleteColorOnlyIds(fbo: Int, tex: Int) {
        if (fbo != 0) GLES30.glDeleteFramebuffers(1, intArrayOf(fbo), 0)
        if (tex != 0) GLES30.glDeleteTextures(1, intArrayOf(tex), 0)
    }

    private fun uploadSkyAndHaloBuffers() {
        val quad = floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)
        val bufs = IntArray(2)
        GLES30.glGenBuffers(2, bufs, 0)
        skyVbo = bufs[0]
        haloVbo = bufs[1]
        val fb = floatBufferOf(quad)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, skyVbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, quad.size * 4, fb, GLES30.GL_STATIC_DRAW)
        fb.rewind()
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, haloVbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, quad.size * 4, fb, GLES30.GL_STATIC_DRAW)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
    }

    private fun uploadOceanMesh() {
        val gridN = 64
        val extent = 52f
        val verts = FloatArray(gridN * gridN * 2)
        var ptr = 0
        for (r in 0 until gridN) {
            val z = -extent + (r.toFloat() / (gridN - 1)) * (extent * 2f)
            for (c in 0 until gridN) {
                val x = -extent + (c.toFloat() / (gridN - 1)) * (extent * 2f)
                verts[ptr++] = x
                verts[ptr++] = z
            }
        }
        val idx = IntArray((gridN - 1) * (gridN - 1) * 6)
        var ip = 0
        for (r in 0 until gridN - 1) {
            for (c in 0 until gridN - 1) {
                val a = r * gridN + c
                val b = a + 1
                val d = a + gridN
                val e = d + 1
                idx[ip++] = a; idx[ip++] = d; idx[ip++] = b
                idx[ip++] = b; idx[ip++] = d; idx[ip++] = e
            }
        }
        oceanIndexCount = idx.size
        val bufs = IntArray(2)
        GLES30.glGenBuffers(2, bufs, 0)
        oceanVbo = bufs[0]
        oceanEbo = bufs[1]
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, oceanVbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, verts.size * 4, floatBufferOf(verts), GLES30.GL_STATIC_DRAW)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, oceanEbo)
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, idx.size * 4, intBufferOf(idx), GLES30.GL_STATIC_DRAW)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    private fun uploadVingilotModelAndTextures() {
        val shipModel = VingilotRiggingBuilder.buildCompleteVingilot()
        shipModelData = shipModel
        uploadSubMeshes(shipModel, shipGlMeshes)

        if (!isWallpaper) {
            when (subject) {
                ViewerSubject.HERO_EARENDIL -> ensureHeroUploaded()
                ViewerSubject.SHIP_MINI_VINGILOT -> ensureMiniShipUploaded()
                ViewerSubject.SHIP_VINGILOT -> Unit
            }
        }

        val currentStats = activeModelData()?.stats ?: shipModel.stats
        onStatsReady?.invoke(currentStats)

        uploadFallbackTextures()
        startAsyncTextureLoad()
    }

    private fun uploadSubMeshes(model: VingilotModel, targetList: MutableList<GlSubMesh>) {
        targetList.clear()
        for (sub in model.subMeshes) {
            val ids = IntArray(3)
            GLES30.glGenBuffers(3, ids, 0)
            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, ids[0])
            GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, sub.vertices.size * 4, floatBufferOf(sub.vertices), GLES30.GL_STATIC_DRAW)

            GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, ids[1])
            GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, sub.indices.size * 4, intBufferOf(sub.indices), GLES30.GL_STATIC_DRAW)

            GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, ids[2])
            GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, sub.wireIndices.size * 4, intBufferOf(sub.wireIndices), GLES30.GL_STATIC_DRAW)

            targetList.add(GlSubMesh(sub, ids[0], ids[1], ids[2]))
        }
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    private fun uploadFallbackTextures() {
        glTextures.clear()
        val flatNormal = createSolid2x2Bitmap(android.graphics.Color.rgb(128, 128, 255))
        val flatNormalId = uploadBitmapTexture(flatNormal)
        flatNormal.recycle()

        val flatRoughAo = createSolid2x2Bitmap(android.graphics.Color.rgb(128, 255, 0))
        val flatRoughAoId = uploadBitmapTexture(flatRoughAo)
        flatRoughAo.recycle()

        val fallbackColors = mapOf(
            MaterialType.NIMBRETHIL_WOOD to android.graphics.Color.rgb(232, 228, 220),
            MaterialType.DECK_PLANKS to android.graphics.Color.rgb(192, 180, 162),
            MaterialType.ELVEN_SAIL to android.graphics.Color.rgb(242, 245, 250),
            MaterialType.ELVEN_SAIL_PLAIN to android.graphics.Color.rgb(242, 245, 250),
            MaterialType.GILDED_TRIM to android.graphics.Color.rgb(236, 192, 78),
            MaterialType.SILVER_MITHRIL to android.graphics.Color.rgb(220, 228, 240),
            MaterialType.RIGGING_ROPE to android.graphics.Color.rgb(196, 188, 174),
            MaterialType.EARENDIL_SKIN_HAIR to android.graphics.Color.rgb(225, 192, 165),
            MaterialType.EARENDIL_HAIR to android.graphics.Color.rgb(224, 184, 90),
            MaterialType.EARENDIL_CHAINMAIL to android.graphics.Color.rgb(198, 206, 218),
            MaterialType.EARENDIL_SURCOAT to android.graphics.Color.rgb(22, 54, 118),
            MaterialType.EARENDIL_CLOAK to android.graphics.Color.rgb(176, 186, 202),
            MaterialType.EARENDIL_GEAR to android.graphics.Color.rgb(108, 76, 52),
            MaterialType.EARENDIL_EMERALD to android.graphics.Color.rgb(34, 178, 102),
        )
        for ((mat, color) in fallbackColors) {
            val bmp = createSolid2x2Bitmap(color)
            val albedoId = uploadBitmapTexture(bmp)
            bmp.recycle()
            glTextures[mat] = GlMaterialTextures(albedoId, flatNormalId, flatRoughAoId)
        }
    }

    private fun createSolid2x2Bitmap(color: Int): Bitmap {
        val pixels = IntArray(4) { color }
        return Bitmap.createBitmap(pixels, 2, 2, Bitmap.Config.ARGB_8888)
    }

    private fun startAsyncTextureLoad() {
        released = false
        Thread({
            try {
                Thread.sleep(250)
            } catch (_: InterruptedException) {
                return@Thread
            }
            if (released) return@Thread
            val texMap = runCatching { ProceduralTextureGenerator.loadOrGenerateAll(context) }.getOrNull()
                ?: return@Thread
            if (released) {
                texMap.values.forEach {
                    it.albedo.recycle()
                    it.normal.recycle()
                    it.roughAo.recycle()
                }
            } else {
                pendingTextures = texMap
            }
        }, "VingilotTexLoader").start()
    }

    private fun consumePendingTexturesIfReady() {
        val ready = pendingTextures ?: return
        pendingTextures = null

        val oldIds = HashSet<Int>()
        for (texSet in glTextures.values) {
            oldIds.add(texSet.albedoId)
            oldIds.add(texSet.normalId)
            oldIds.add(texSet.roughAoId)
        }
        if (oldIds.isNotEmpty()) {
            GLES30.glDeleteTextures(oldIds.size, oldIds.toIntArray(), 0)
        }
        glTextures.clear()

        for ((mat, texSet) in ready) {
            val albedoId = uploadBitmapTexture(texSet.albedo)
            val normalId = uploadBitmapTexture(texSet.normal)
            val roughAoId = uploadBitmapTexture(texSet.roughAo)
            glTextures[mat] = GlMaterialTextures(albedoId, normalId, roughAoId)
            texSet.albedo.recycle()
            texSet.normal.recycle()
            texSet.roughAo.recycle()
        }
    }

    private fun uploadBitmapTexture(bmp: Bitmap): Int {
        val ids = IntArray(1)
        GLES30.glGenTextures(1, ids, 0)
        val id = ids[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, id)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_REPEAT)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_REPEAT)
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bmp, 0)
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
        return id
    }

    fun release() {
        released = true
        glReady = false
        pendingTextures?.values?.forEach {
            it.albedo.recycle()
            it.normal.recycle()
            it.roughAo.recycle()
        }
        pendingTextures = null
        for (m in shipGlMeshes) {
            GLES30.glDeleteBuffers(3, intArrayOf(m.vboId, m.eboId, m.wireEboId), 0)
        }
        shipGlMeshes.clear()
        for (m in miniShipGlMeshes) {
            GLES30.glDeleteBuffers(3, intArrayOf(m.vboId, m.eboId, m.wireEboId), 0)
        }
        miniShipGlMeshes.clear()
        for (m in heroGlMeshes) {
            GLES30.glDeleteBuffers(3, intArrayOf(m.vboId, m.eboId, m.wireEboId), 0)
        }
        heroGlMeshes.clear()
        val texIds = HashSet<Int>()
        for (t in glTextures.values) {
            texIds.add(t.albedoId)
            texIds.add(t.normalId)
            texIds.add(t.roughAoId)
        }
        if (texIds.isNotEmpty()) {
            GLES30.glDeleteTextures(texIds.size, texIds.toIntArray(), 0)
        }
        glTextures.clear()
        deleteShadowFbo()
        deleteScreenSizedFbos()
        if (skyVbo != 0) GLES30.glDeleteBuffers(1, intArrayOf(skyVbo), 0)
        if (haloVbo != 0) GLES30.glDeleteBuffers(1, intArrayOf(haloVbo), 0)
        if (oceanVbo != 0) GLES30.glDeleteBuffers(1, intArrayOf(oceanVbo), 0)
        if (oceanEbo != 0) GLES30.glDeleteBuffers(1, intArrayOf(oceanEbo), 0)
        if (shipProgram != 0) GLES30.glDeleteProgram(shipProgram)
        if (oceanProgram != 0) GLES30.glDeleteProgram(oceanProgram)
        if (skyProgram != 0) GLES30.glDeleteProgram(skyProgram)
        if (haloProgram != 0) GLES30.glDeleteProgram(haloProgram)
        if (shadowProgram != 0) GLES30.glDeleteProgram(shadowProgram)
        if (brightProgram != 0) GLES30.glDeleteProgram(brightProgram)
        if (blurProgram != 0) GLES30.glDeleteProgram(blurProgram)
        if (compositeProgram != 0) GLES30.glDeleteProgram(compositeProgram)
    }

    private fun floatBufferOf(data: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
            put(data)
            position(0)
        }

    private fun intBufferOf(data: IntArray): IntBuffer =
        ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder()).asIntBuffer().apply {
            put(data)
            position(0)
        }
}
