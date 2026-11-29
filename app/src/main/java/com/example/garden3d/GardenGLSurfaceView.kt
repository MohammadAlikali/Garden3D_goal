package com.example.garden3d

import android.content.Context
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.util.Log
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.TextureView
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.models.GardenPlantNode
import com.example.models.GardenSceneState
import com.example.models.GraphicsProfile
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLContext
import javax.microedition.khronos.egl.EGLDisplay
import javax.microedition.khronos.egl.EGLSurface

@Composable
fun Garden3DViewport(
  sceneState: GardenSceneState,
  selectedGoalId: Long?,
  cameraResetSignal: Int,
  focusPlantSignal: Pair<Int, GardenPlantNode?>,
  onSelectPlant: (GardenPlantNode?) -> Unit,
  onRendererError: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val lifecycleOwner = LocalLifecycleOwner.current
  var glViewRef by remember { mutableStateOf<GardenGLTextureView?>(null) }

  LaunchedEffect(sceneState, selectedGoalId) {
    glViewRef?.let { view ->
      view.renderer.selectedGoalId = selectedGoalId
      view.renderer.updateSceneState(sceneState)
      view.updateRenderConfig(sceneState.reducedMotion, sceneState.graphicsProfile)
    }
  }

  LaunchedEffect(cameraResetSignal) {
    if (cameraResetSignal > 0) {
      glViewRef?.renderer?.resetCamera()
    }
  }

  LaunchedEffect(focusPlantSignal) {
    val node = focusPlantSignal.second
    if (focusPlantSignal.first > 0 && node != null) {
      glViewRef?.renderer?.focusOn(node.worldX, node.worldZ)
    }
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> glViewRef?.onResume()
        Lifecycle.Event.ON_PAUSE -> glViewRef?.onPause()
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      glViewRef?.onPause()
    }
  }

  AndroidView(
    modifier = modifier,
    factory = { ctx ->
      GardenGLTextureView(
        context = ctx,
        onSelectPlant = onSelectPlant,
        onRenderFailure = onRendererError,
      ).also { view ->
        view.renderer.selectedGoalId = selectedGoalId
        view.renderer.updateSceneState(sceneState)
        view.updateRenderConfig(sceneState.reducedMotion, sceneState.graphicsProfile)
        glViewRef = view
      }
    },
  )
}

/**
 * TextureView-backed OpenGL ES 2.0 viewport.
 * Renders directly inside Jetpack Compose's hardware-composited view layer (avoiding
 * SurfaceView hole-punch/clipping issues inside NavHost & streaming emulators).
 */
class GardenGLTextureView(
  context: Context,
  private val onSelectPlant: (GardenPlantNode?) -> Unit,
  private val onRenderFailure: () -> Unit,
) : TextureView(context), TextureView.SurfaceTextureListener {

  val renderer: GardenGLRenderer = GardenGLRenderer(
    onRenderFailure = { post { onRenderFailure() } },
    onRequestRender = { requestRender() },
  )

  private val scaleDetector: ScaleGestureDetector
  private val gestureDetector: GestureDetector
  private var lastTwoFingerX = 0f
  private var lastTwoFingerY = 0f
  private var isPanning = false

  private var renderThread: GLRenderThread? = null
  @Volatile private var reducedMotion = false
  @Volatile private var targetFrameMs = 20L

  init {
    isOpaque = true
    surfaceTextureListener = this

    scaleDetector = ScaleGestureDetector(
      context,
      object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
          renderer.zoomBy(detector.scaleFactor)
          return true
        }
      },
    )

    gestureDetector = GestureDetector(
      context,
      object : GestureDetector.SimpleOnGestureListener() {
        override fun onSingleTapUp(e: MotionEvent): Boolean {
          val picked = renderer.pickPlantAt(e.x, e.y)
          onSelectPlant(picked)
          return true
        }

        override fun onScroll(
          e1: MotionEvent?,
          e2: MotionEvent,
          distanceX: Float,
          distanceY: Float,
        ): Boolean {
          if (e2.pointerCount == 1 && !scaleDetector.isInProgress) {
            renderer.orbitBy(-distanceX * 0.0065f, distanceY * 0.0055f)
            return true
          }
          return false
        }
      },
    )
  }

  fun updateRenderConfig(reducedMotion: Boolean, profile: GraphicsProfile) {
    this.reducedMotion = reducedMotion
    this.targetFrameMs = when (profile) {
      GraphicsProfile.LOW -> 33L
      GraphicsProfile.MEDIUM, GraphicsProfile.AUTO -> 22L
      GraphicsProfile.HIGH -> 16L
    }
    renderThread?.setRenderPolicy(reducedMotion, targetFrameMs)
  }

  fun requestRender() {
    renderThread?.notifyInteraction()
  }

  fun onPause() {
    renderThread?.setPaused(true)
  }

  fun onResume() {
    renderThread?.setPaused(false)
  }

  override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
    Log.i(GardenShaders.TAG, "TextureView surface available: ${width}x${height}")
    renderThread?.shutdown()
    val thread = GLRenderThread(
      surfaceTexture = surface,
      initialWidth = width,
      initialHeight = height,
      renderer = renderer,
      reducedMotion = reducedMotion,
      targetFrameMs = targetFrameMs,
      onFatalError = { post { onRenderFailure() } },
    )
    renderThread = thread
    thread.start()
  }

  override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
    renderThread?.onResize(width, height)
  }

  override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
    Log.i(GardenShaders.TAG, "TextureView surface destroyed")
    renderThread?.shutdown()
    renderThread = null
    return true
  }

  override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit

  override fun onDetachedFromWindow() {
    renderThread?.shutdown()
    renderThread = null
    super.onDetachedFromWindow()
  }

  override fun onTouchEvent(event: MotionEvent): Boolean {
    renderThread?.notifyInteraction()
    scaleDetector.onTouchEvent(event)
    gestureDetector.onTouchEvent(event)

    if (event.pointerCount >= 2) {
      val cx = (event.getX(0) + event.getX(1)) * 0.5f
      val cy = (event.getY(0) + event.getY(1)) * 0.5f
      when (event.actionMasked) {
        MotionEvent.ACTION_POINTER_DOWN -> {
          lastTwoFingerX = cx
          lastTwoFingerY = cy
          isPanning = true
        }
        MotionEvent.ACTION_MOVE -> {
          if (isPanning) {
            renderer.panBy(cx - lastTwoFingerX, cy - lastTwoFingerY)
            lastTwoFingerX = cx
            lastTwoFingerY = cy
          }
        }
        MotionEvent.ACTION_POINTER_UP -> isPanning = false
      }
    } else {
      isPanning = false
    }
    return true
  }
}

private class GLRenderThread(
  private val surfaceTexture: SurfaceTexture,
  initialWidth: Int,
  initialHeight: Int,
  private val renderer: GardenGLRenderer,
  @Volatile private var reducedMotion: Boolean,
  @Volatile private var targetFrameMs: Long,
  private val onFatalError: () -> Unit,
) : Thread("LifeGardenGLThread") {

  private val lock = Any()
  private var width = initialWidth.coerceAtLeast(1)
  private var height = initialHeight.coerceAtLeast(1)
  private var sizeChanged = true
  private var paused = false
  private var shouldExit = false
  private var renderRequested = true
  @Volatile private var lastInteractionMs = System.currentTimeMillis()

  fun setPaused(pause: Boolean) {
    synchronized(lock) {
      paused = pause
      if (!pause) {
        lastInteractionMs = System.currentTimeMillis()
        renderRequested = true
      }
      (lock as java.lang.Object).notifyAll()
    }
  }

  fun setRenderPolicy(reduced: Boolean, frameMs: Long) {
    synchronized(lock) {
      reducedMotion = reduced
      targetFrameMs = frameMs
      lastInteractionMs = System.currentTimeMillis()
      renderRequested = true
      (lock as java.lang.Object).notifyAll()
    }
  }

  fun onResize(w: Int, h: Int) {
    synchronized(lock) {
      width = w.coerceAtLeast(1)
      height = h.coerceAtLeast(1)
      sizeChanged = true
      lastInteractionMs = System.currentTimeMillis()
      renderRequested = true
      (lock as java.lang.Object).notifyAll()
    }
  }

  fun requestRender() {
    synchronized(lock) {
      renderRequested = true
      (lock as java.lang.Object).notifyAll()
    }
  }

  fun notifyInteraction() {
    lastInteractionMs = System.currentTimeMillis()
    requestRender()
  }

  fun shutdown() {
    synchronized(lock) {
      shouldExit = true
      (lock as java.lang.Object).notifyAll()
    }
    try {
      join(500)
    } catch (_: InterruptedException) {
      currentThread().interrupt()
    }
  }

  override fun run() {
    val egl = EGLContext.getEGL() as? EGL10
    if (egl == null) {
      Log.e(GardenShaders.TAG, "EGL10 unavailable")
      onFatalError()
      return
    }

    val display: EGLDisplay = egl.eglGetDisplay(EGL10.EGL_DEFAULT_DISPLAY)
    if (display == EGL10.EGL_NO_DISPLAY) {
      Log.e(GardenShaders.TAG, "eglGetDisplay failed")
      onFatalError()
      return
    }

    val version = IntArray(2)
    if (!egl.eglInitialize(display, version)) {
      Log.e(GardenShaders.TAG, "eglInitialize failed: 0x${egl.eglGetError().toString(16)}")
      onFatalError()
      return
    }

    val config = chooseEglConfig(egl, display)
    if (config == null) {
      Log.e(GardenShaders.TAG, "No compatible ES2 EGLConfig found")
      egl.eglTerminate(display)
      onFatalError()
      return
    }

    val contextAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL10.EGL_NONE)
    val eglContext = egl.eglCreateContext(display, config, EGL10.EGL_NO_CONTEXT, contextAttribs)
    if (eglContext == null || eglContext == EGL10.EGL_NO_CONTEXT) {
      Log.e(GardenShaders.TAG, "eglCreateContext ES2 failed: 0x${egl.eglGetError().toString(16)}")
      egl.eglTerminate(display)
      onFatalError()
      return
    }

    var eglSurface: EGLSurface? = null
    try {
      eglSurface = egl.eglCreateWindowSurface(display, config, surfaceTexture, null)
      if (eglSurface == null || eglSurface == EGL10.EGL_NO_SURFACE) {
        Log.e(GardenShaders.TAG, "eglCreateWindowSurface failed: 0x${egl.eglGetError().toString(16)}")
        onFatalError()
        return
      }

      if (!egl.eglMakeCurrent(display, eglSurface, eglSurface, eglContext)) {
        Log.e(GardenShaders.TAG, "eglMakeCurrent failed: 0x${egl.eglGetError().toString(16)}")
        onFatalError()
        return
      }

      renderer.onSurfaceCreated()

      while (true) {
        var curW: Int
        var curH: Int
        var resized: Boolean
        synchronized(lock) {
          while (!shouldExit && (paused || (reducedMotion && !renderRequested && !sizeChanged && renderer.isCameraSettled()))) {
            (lock as java.lang.Object).wait()
          }
          if (shouldExit) break
          curW = width
          curH = height
          resized = sizeChanged
          sizeChanged = false
          renderRequested = false
        }

        if (resized) {
          renderer.onSurfaceChanged(curW, curH)
        }

        val frameStartMs = System.currentTimeMillis()
        renderer.onDrawFrame()
        if (!egl.eglSwapBuffers(display, eglSurface)) {
          val err = egl.eglGetError()
          if (err == EGL10.EGL_BAD_SURFACE || err == EGL14.EGL_CONTEXT_LOST) {
            Log.e(GardenShaders.TAG, "EGL surface/context lost: 0x${err.toString(16)}")
            break
          }
        }

        if (!reducedMotion) {
          val elapsed = System.currentTimeMillis() - frameStartMs
          val isIdleCalm = renderer.isCameraSettled() &&
            renderer.isCalmWeather() &&
            (frameStartMs - lastInteractionMs) > 2_500L
          val desiredIntervalMs = if (isIdleCalm) maxOf(targetFrameMs, 66L) else targetFrameMs
          val sleepMs = (desiredIntervalMs - elapsed).coerceAtLeast(1L)
          synchronized(lock) {
            if (!shouldExit && !renderRequested && !sizeChanged) {
              (lock as java.lang.Object).wait(sleepMs)
            }
          }
        } else if (!renderer.isCameraSettled()) {
          val elapsed = System.currentTimeMillis() - frameStartMs
          val sleepMs = (targetFrameMs - elapsed).coerceAtLeast(1L)
          synchronized(lock) {
            if (!shouldExit && !renderRequested && !sizeChanged) {
              (lock as java.lang.Object).wait(sleepMs)
            }
          }
        }
      }
    } catch (_: InterruptedException) {
      currentThread().interrupt()
    } catch (t: Throwable) {
      Log.e(GardenShaders.TAG, "Unhandled GLRenderThread error", t)
      onFatalError()
    } finally {
      runCatching { renderer.releaseGlResources() }
      egl.eglMakeCurrent(display, EGL10.EGL_NO_SURFACE, EGL10.EGL_NO_SURFACE, EGL10.EGL_NO_CONTEXT)
      if (eglSurface != null && eglSurface != EGL10.EGL_NO_SURFACE) {
        egl.eglDestroySurface(display, eglSurface)
      }
      egl.eglDestroyContext(display, eglContext)
      egl.eglTerminate(display)
      Log.i(GardenShaders.TAG, "EGL teardown complete")
    }
  }

  private fun chooseEglConfig(egl: EGL10, display: EGLDisplay): EGLConfig? {
    val attempts = listOf(
      intArrayOf(
        EGL10.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
        EGL10.EGL_SURFACE_TYPE, EGL10.EGL_WINDOW_BIT,
        EGL10.EGL_RED_SIZE, 8,
        EGL10.EGL_GREEN_SIZE, 8,
        EGL10.EGL_BLUE_SIZE, 8,
        EGL10.EGL_ALPHA_SIZE, 8,
        EGL10.EGL_DEPTH_SIZE, 16,
        EGL10.EGL_NONE,
      ),
      intArrayOf(
        EGL10.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
        EGL10.EGL_SURFACE_TYPE, EGL10.EGL_WINDOW_BIT,
        EGL10.EGL_RED_SIZE, 5,
        EGL10.EGL_GREEN_SIZE, 6,
        EGL10.EGL_BLUE_SIZE, 5,
        EGL10.EGL_DEPTH_SIZE, 16,
        EGL10.EGL_NONE,
      ),
      intArrayOf(
        EGL10.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
        EGL10.EGL_DEPTH_SIZE, 16,
        EGL10.EGL_NONE,
      ),
    )

    val numConfig = IntArray(1)
    for (spec in attempts) {
      val configs = arrayOfNulls<EGLConfig>(1)
      if (egl.eglChooseConfig(display, spec, configs, 1, numConfig) && numConfig[0] > 0) {
        val chosen = configs[0] ?: continue
        val r = getAttr(egl, display, chosen, EGL10.EGL_RED_SIZE)
        val g = getAttr(egl, display, chosen, EGL10.EGL_GREEN_SIZE)
        val b = getAttr(egl, display, chosen, EGL10.EGL_BLUE_SIZE)
        val a = getAttr(egl, display, chosen, EGL10.EGL_ALPHA_SIZE)
        val d = getAttr(egl, display, chosen, EGL10.EGL_DEPTH_SIZE)
        val s = getAttr(egl, display, chosen, EGL10.EGL_STENCIL_SIZE)
        Log.i(GardenShaders.TAG, "Chosen EGLConfig: RGBA=($r,$g,$b,$a) Depth=$d Stencil=$s")
        return chosen
      }
    }
    return null
  }

  private fun getAttr(egl: EGL10, display: EGLDisplay, config: EGLConfig, attr: Int): Int {
    val v = IntArray(1)
    return if (egl.eglGetConfigAttrib(display, config, attr, v)) v[0] else -1
  }
}
