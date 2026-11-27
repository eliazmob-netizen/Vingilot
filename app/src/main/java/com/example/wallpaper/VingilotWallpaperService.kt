package com.example.wallpaper

import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.service.wallpaper.WallpaperService
import android.view.MotionEvent
import android.view.SurfaceHolder
import com.example.model.SettingsRepository
import com.example.threed.gl.VingilotRenderer

class VingilotWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = VingilotGLEngine()

    inner class VingilotGLEngine : Engine() {
        private var repo: SettingsRepository? = null
        private var renderer: VingilotRenderer? = null
        private var renderThread: GLWallpaperThread? = null
        private var lastTouchX = 0f

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(true)
            setOffsetNotificationsEnabled(true)
            repo = SettingsRepository(applicationContext)
            renderer = VingilotRenderer(applicationContext, isWallpaper = true).apply {
                settings = repo?.readSettings() ?: settings
            }
        }

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            super.onSurfaceCreated(holder)
            val r = renderer ?: return
            renderThread?.requestExit()
            renderThread = GLWallpaperThread(holder, r, repo).also { it.start() }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            renderThread?.onResize(width, height)
        }

        override fun onVisibilityChanged(visible: Boolean) {
            super.onVisibilityChanged(visible)
            renderThread?.setVisible(visible)
        }

        override fun onOffsetsChanged(
            xOffset: Float,
            yOffset: Float,
            xOffsetStep: Float,
            yOffsetStep: Float,
            xPixelOffset: Int,
            yPixelOffset: Int,
        ) {
            renderer?.setWallpaperParallax(xOffset, yOffset)
        }

        override fun onTouchEvent(event: MotionEvent) {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> lastTouchX = event.x
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.x - lastTouchX
                    lastTouchX = event.x
                    renderer?.orbitBy(-dx * 0.08f, 0f)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    renderer?.endInteraction()
                }
            }
            super.onTouchEvent(event)
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            renderThread?.requestExit()
            renderThread = null
            super.onSurfaceDestroyed(holder)
        }

        override fun onDestroy() {
            renderThread?.requestExit()
            renderThread = null
            repo?.release()
            repo = null
            renderer = null
            super.onDestroy()
        }
    }

    private class GLWallpaperThread(
        private val holder: SurfaceHolder,
        private val renderer: VingilotRenderer,
        private val repo: SettingsRepository?,
    ) : Thread("VingilotWallpaperGL") {

        private val lock = Object()
        private var running = true
        private var visible = true
        private var sizeChanged = true
        private var width = 1
        private var height = 1

        private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
        private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
        private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE

        fun onResize(w: Int, h: Int) {
            synchronized(lock) {
                width = w.coerceAtLeast(1)
                height = h.coerceAtLeast(1)
                sizeChanged = true
                lock.notifyAll()
            }
        }

        fun setVisible(isVisible: Boolean) {
            synchronized(lock) {
                visible = isVisible
                lock.notifyAll()
            }
        }

        fun requestExit() {
            synchronized(lock) {
                running = false
                lock.notifyAll()
            }
            try {
                join(1500)
            } catch (_: InterruptedException) {
            }
        }

        override fun run() {
            if (!initEGL()) return
            renderer.onSurfaceCreated(null, null)

            try {
                while (true) {
                    var w: Int
                    var h: Int
                    var resized: Boolean
                    synchronized(lock) {
                        while (running && !visible) {
                            try {
                                lock.wait()
                            } catch (_: InterruptedException) {
                                break
                            }
                        }
                        if (!running) break
                        w = width
                        h = height
                        resized = sizeChanged
                        sizeChanged = false
                    }

                    if (resized) {
                        renderer.onSurfaceChanged(null, w, h)
                    }
                    repo?.let { renderer.settings = it.readSettings() }
                    renderer.onDrawFrame(null)
                    EGL14.eglSwapBuffers(eglDisplay, eglSurface)
                }
            } finally {
                renderer.release()
                destroyEGL()
            }
        }

        private fun initEGL(): Boolean {
            eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            if (eglDisplay == EGL14.EGL_NO_DISPLAY) return false
            val version = IntArray(2)
            if (!EGL14.eglInitialize(eglDisplay, version, 0, version, 1)) return false

            val configAttribs = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, 0x0040, // EGL_OPENGL_ES3_BIT_KHR
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT,
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_DEPTH_SIZE, 24,
                EGL14.EGL_NONE,
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfigs = IntArray(1)
            if (!EGL14.eglChooseConfig(eglDisplay, configAttribs, 0, configs, 0, 1, numConfigs, 0) || numConfigs[0] == 0) {
                return false
            }
            val cfg = configs[0] ?: return false
            val ctxAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE)
            eglContext = EGL14.eglCreateContext(eglDisplay, cfg, EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
            if (eglContext == EGL14.EGL_NO_CONTEXT) return false

            eglSurface = EGL14.eglCreateWindowSurface(eglDisplay, cfg, holder.surface, intArrayOf(EGL14.EGL_NONE), 0)
            if (eglSurface == EGL14.EGL_NO_SURFACE) return false

            return EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)
        }

        private fun destroyEGL() {
            if (eglDisplay != EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                if (eglSurface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(eglDisplay, eglSurface)
                if (eglContext != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(eglDisplay, eglContext)
                EGL14.eglTerminate(eglDisplay)
            }
            eglDisplay = EGL14.EGL_NO_DISPLAY
            eglContext = EGL14.EGL_NO_CONTEXT
            eglSurface = EGL14.EGL_NO_SURFACE
        }
    }
}
