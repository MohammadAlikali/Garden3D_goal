package com.example.garden3d

import android.opengl.GLES20
import android.util.Log

object GardenShaders {
  const val TAG = "LifeGarden3D"

  fun createProgram(
    name: String,
    vsSource: String,
    fsSource: String,
    attribBindings: List<Pair<Int, String>>,
  ): Int {
    val vs = compileShader(name, GLES20.GL_VERTEX_SHADER, vsSource)
    if (vs == 0) return 0
    val fs = compileShader(name, GLES20.GL_FRAGMENT_SHADER, fsSource)
    if (fs == 0) {
      GLES20.glDeleteShader(vs)
      return 0
    }
    val prog = GLES20.glCreateProgram()
    if (prog == 0) {
      Log.e(TAG, "[$name] glCreateProgram failed: glError=${GLES20.glGetError()}")
      GLES20.glDeleteShader(vs)
      GLES20.glDeleteShader(fs)
      return 0
    }
    GLES20.glAttachShader(prog, vs)
    GLES20.glAttachShader(prog, fs)
    for ((index, attrName) in attribBindings) {
      GLES20.glBindAttribLocation(prog, index, attrName)
    }
    GLES20.glLinkProgram(prog)
    val linkStatus = IntArray(1)
    GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, linkStatus, 0)
    val log = GLES20.glGetProgramInfoLog(prog)
    if (linkStatus[0] == GLES20.GL_FALSE) {
      Log.e(TAG, "[$name] Program link FAILED: $log")
      GLES20.glDeleteProgram(prog)
      GLES20.glDeleteShader(vs)
      GLES20.glDeleteShader(fs)
      return 0
    }
    if (log.isNotBlank()) {
      Log.i(TAG, "[$name] Program link log: $log")
    }
    GLES20.glDeleteShader(vs)
    GLES20.glDeleteShader(fs)
    checkGlError("$name.createProgram")
    return prog
  }

  private fun compileShader(name: String, type: Int, src: String): Int {
    val typeLabel = if (type == GLES20.GL_VERTEX_SHADER) "VS" else "FS"
    val shader = GLES20.glCreateShader(type)
    if (shader == 0) {
      Log.e(TAG, "[$name-$typeLabel] glCreateShader failed: glError=${GLES20.glGetError()}")
      return 0
    }
    GLES20.glShaderSource(shader, src)
    GLES20.glCompileShader(shader)
    val status = IntArray(1)
    GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
    val log = GLES20.glGetShaderInfoLog(shader)
    if (status[0] == GLES20.GL_FALSE) {
      Log.e(TAG, "[$name-$typeLabel] Shader compile FAILED: $log")
      GLES20.glDeleteShader(shader)
      return 0
    }
    if (log.isNotBlank()) {
      Log.i(TAG, "[$name-$typeLabel] Shader compile log: $log")
    }
    return shader
  }

  fun checkGlError(contextLabel: String): Int {
    var lastErr = GLES20.GL_NO_ERROR
    while (true) {
      val err = GLES20.glGetError()
      if (err == GLES20.GL_NO_ERROR) break
      lastErr = err
      Log.e(TAG, "GL error at $contextLabel: 0x${err.toString(16)}")
    }
    return lastErr
  }

  fun worldVertexShader(fragHighpSupported: Boolean): String {
    val timeDecl = if (fragHighpSupported) "uniform highp float uTime;" else "uniform mediump float uTime;"
    return """
      precision highp float;
      attribute vec3 aPos;
      attribute vec3 aNormal;
      attribute vec3 aColor;
      attribute float aSway;

      uniform mat4 uMvp;
      uniform mat4 uModel;
      $timeDecl
      uniform float uWindStrength;
      uniform float uAnimMode;
      uniform float uAnimPhase;

      varying vec3 vNormal;
      varying vec3 vColor;
      varying vec3 vWorldPos;
      varying float vSway;

      void main() {
        vec3 pos = aPos;
        if (uAnimMode > 2.5) {
          // Water gentle wave undulation
          float wave = sin(pos.x * 1.7 + uTime * 2.1) * cos(pos.z * 1.4 - uTime * 1.7);
          pos.y += wave * 0.022 * aSway;
        } else if (uAnimMode > 1.5) {
          // Fish sinuous tail motion
          pos.x += sin(uTime * 8.5 + uAnimPhase + pos.z * 8.0) * 0.065 * aSway;
        } else if (uAnimMode > 0.5) {
          // Bird / butterfly wing flap
          pos.y += sin(uTime * 13.0 + uAnimPhase) * 0.16 * aSway;
        } else if (aSway > 0.01) {
          // Botanical wind sway
          float wave = sin(uTime * 1.85 + pos.x * 0.85 + pos.z * 0.72 + uAnimPhase);
          float gust = cos(uTime * 1.35 + pos.z * 0.9 - pos.x * 0.4);
          pos.x += wave * 0.085 * aSway * uWindStrength;
          pos.z += gust * 0.055 * aSway * uWindStrength;
        }

        vec4 worldPos = uModel * vec4(pos, 1.0);
        vWorldPos = worldPos.xyz;
        mat3 normalMat = mat3(uModel[0].xyz, uModel[1].xyz, uModel[2].xyz);
        vNormal = normalMat * aNormal;
        vColor = aColor;
        vSway = aSway;
        gl_Position = uMvp * vec4(pos, 1.0);
      }
    """
  }

  fun worldFragmentShader(fragHighpSupported: Boolean): String {
    val precDecl = if (fragHighpSupported) "precision highp float;" else "precision mediump float;"
    val timeDecl = if (fragHighpSupported) "uniform highp float uTime;" else "uniform mediump float uTime;"
    return """
      $precDecl

      varying vec3 vNormal;
      varying vec3 vColor;
      varying vec3 vWorldPos;
      varying float vSway;

      uniform vec3 uCameraPos;
      uniform vec3 uSunDir;
      uniform vec3 uSunColor;
      uniform vec3 uAmbSkyColor;
      uniform vec3 uAmbGroundColor;
      uniform vec3 uSkyHorizon;
      uniform vec3 uFogColor;
      uniform float uFogDensity;
      $timeDecl
      uniform float uWaterMode;
      uniform float uHighlight;
      uniform vec3 uHighlightColor;
      uniform float uUnlitMix;
      uniform float uAlpha;

      void main() {
        vec3 n = normalize(vNormal);
        vec3 sun = normalize(uSunDir);
        vec3 viewDir = normalize(uCameraPos - vWorldPos);
        vec3 base = vColor;
        float outAlpha = uAlpha;

        if (uWaterMode > 0.5) {
          // Multi-octave flowing stream & pond ripples
          float r1 = sin(vWorldPos.x * 3.8 + uTime * 1.8) * cos(vWorldPos.z * 3.2 - uTime * 2.3);
          float r2 = sin(vWorldPos.x * 7.2 - vWorldPos.z * 5.4 + uTime * 2.9);
          vec3 rippleN = normalize(vec3(r1 * 0.14 + r2 * 0.06, 1.0, r2 * 0.12 - r1 * 0.08));

          float fresnel = pow(1.0 - max(dot(rippleN, viewDir), 0.0), 3.0);
          vec3 reflectSky = mix(base, uSkyHorizon * 1.05, clamp(fresnel * 0.78 + 0.12, 0.0, 0.88));

          vec3 halfVec = normalize(sun + viewDir);
          float spec = pow(max(dot(rippleN, halfVec), 0.0), 36.0);
          float diffWater = max(dot(rippleN, sun), 0.35);

          vec3 waterLit = reflectSky * (uAmbSkyColor * 0.9 + uSunColor * diffWater * 0.75);
          waterLit += uSunColor * spec * 0.65;
          // Subtle foam shimmer along shallow edges (where vSway is lower)
          float edgeHint = clamp((0.55 - vSway) * 1.4, 0.0, 1.0);
          waterLit += vec3(0.14, 0.18, 0.20) * edgeHint * (0.5 + 0.5 * r2);

          float distW = length(vWorldPos - uCameraPos);
          float fogW = clamp(1.0 - exp(-distW * uFogDensity), 0.0, 0.90);
          gl_FragColor = vec4(mix(waterLit, uFogColor, fogW), mix(0.88, 0.74, vSway));
          return;
        }

        float hemi = n.y * 0.5 + 0.5;
        vec3 ambient = mix(uAmbGroundColor, uAmbSkyColor, hemi);
        float ndotl = max(dot(n, sun), 0.0);
        // Soft wrap diffuse for organic foliage warmth
        float wrapDiff = max((dot(n, sun) + 0.28) / 1.28, 0.0);
        float diff = mix(ndotl, wrapDiff, 0.45);

        vec3 lit = base * (ambient + uSunColor * diff * 0.92);
        lit = mix(lit, base, clamp(uUnlitMix, 0.0, 1.0));
        lit += uHighlightColor * uHighlight;

        float dist = length(vWorldPos - uCameraPos);
        float fogFactor = 1.0 - exp(-dist * uFogDensity);
        fogFactor = clamp(fogFactor, 0.0, 0.90);
        vec3 finalRgb = mix(lit, uFogColor, fogFactor);
        gl_FragColor = vec4(finalRgb, outAlpha);
      }
    """
  }

  fun isFragmentHighpSupported(): Boolean {
    val range = IntArray(2)
    val precision = IntArray(1)
    GLES20.glGetShaderPrecisionFormat(GLES20.GL_FRAGMENT_SHADER, GLES20.GL_HIGH_FLOAT, range, 0, precision, 0)
    return precision[0] > 0
  }

  const val SKY_VERTEX_SHADER = """
    attribute vec3 aPos;
    attribute vec3 aColor;

    uniform mat4 uMvp;
    varying vec3 vDir;
    varying float vHeightFactor;

    void main() {
      vDir = normalize(aPos);
      vHeightFactor = aColor.r;
      gl_Position = uMvp * vec4(aPos, 1.0);
    }
  """

  const val SKY_FRAGMENT_SHADER = """
    precision mediump float;

    varying vec3 vDir;
    varying float vHeightFactor;

    uniform vec3 uSkyZenith;
    uniform vec3 uSkyHorizon;
    uniform vec3 uSunDir;
    uniform vec3 uSunColor;
    uniform float uSunAlpha;

    void main() {
      float h = clamp(vHeightFactor, 0.0, 1.0);
      float curve = pow(h, 0.68);
      vec3 sky = mix(uSkyHorizon, uSkyZenith, curve);

      vec3 sun = normalize(uSunDir);
      float sunAlign = max(dot(normalize(vDir), sun), 0.0);
      float halo = pow(sunAlign, 10.0) * 0.35 * uSunAlpha;
      float core = pow(sunAlign, 120.0) * 0.75 * uSunAlpha;
      sky += uSunColor * (halo + core);

      gl_FragColor = vec4(clamp(sky, 0.0, 1.0), 1.0);
    }
  """

  const val PARTICLE_VERTEX_SHADER = """
    attribute vec3 aPos;

    uniform mat4 uVp;
    uniform float uPointSize;

    void main() {
      vec4 clip = uVp * vec4(aPos, 1.0);
      gl_Position = clip;
      float depthScale = clamp(14.0 / max(clip.w, 2.5), 0.55, 2.4);
      gl_PointSize = uPointSize * depthScale;
    }
  """

  const val PARTICLE_FRAGMENT_SHADER = """
    precision mediump float;

    uniform vec4 uColor;
    uniform float uShapeMode;

    void main() {
      vec2 uv = gl_PointCoord - vec2(0.5, 0.5);
      float alpha = 0.0;
      if (uShapeMode > 1.5) {
        // Drifting petal / autumn leaf oval
        float d = length(vec2(uv.x * 1.15, uv.y * 1.65));
        alpha = smoothstep(0.5, 0.15, d);
      } else if (uShapeMode > 0.5) {
        // Wind-angled rain streak
        float streakX = abs(uv.x + uv.y * 0.22);
        alpha = smoothstep(0.14, 0.03, streakX) * smoothstep(0.5, 0.1, abs(uv.y));
      } else {
        // Soft circular snowflake / star / firefly glow
        float d = length(uv);
        alpha = smoothstep(0.5, 0.08, d);
      }
      if (alpha < 0.02) discard;
      gl_FragColor = vec4(uColor.rgb, uColor.a * alpha);
    }
  """
}
