package echo.music.iad1tya.floatinglyrics

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.core.graphics.ColorUtils
import echo.music.iad1tya.ui.component.backdrop.internal.AmbientHighlightShaderString
import echo.music.iad1tya.ui.component.backdrop.internal.DefaultHighlightShaderString
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom Liquid Glass surface drawable for the Floating Lyrics overlay, reusing Echo Music's
 * vendored AGSL highlight shaders ([DefaultHighlightShaderString], [AmbientHighlightShaderString])
 * on Android 13+ (API 33+) with graceful Canvas fallback on older versions.
 *
 * Designed so the overlay feels like a convex droplet of song-themed water floating above apps:
 * translucent base tint, flowing caustic sheen, top meniscus specular arc, depth inner shadow,
 * and optional chromatic prism edge dispersion.
 */
class FloatingLyricsGlassDrawable : Drawable() {

  private val boundsF = RectF()
  private val clipPath = Path()

  private val basePaint = Paint(Paint.ANTI_ALIAS_FLAG)
  private val causticPaint = Paint(Paint.ANTI_ALIAS_FLAG)
  private val depthPaint = Paint(Paint.ANTI_ALIAS_FLAG)
  private val meniscusPaint = Paint(Paint.ANTI_ALIAS_FLAG)
  private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
  private val chromaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
  private val shaderHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

  private var baseColor: Int = 0xFF141418.toInt()
  private var accentColor: Int = 0xFF8AB4F8.toInt()
  private var textColor: Int = Color.WHITE
  private var opacity: Float = 0.62f
  private var cornerRadiusPx: Float = 44f
  private var strokeWidthPx: Float = 2.5f
  private var glassEnabled: Boolean = true
  private var tintStrength: Float = 0.58f
  private var highlightIntensity: Float = 0.68f
  private var chromaticEnabled: Boolean = true
  private var depthEnabled: Boolean = true
  private var shimmerEnabled: Boolean = true
  private var shimmerPhaseRad: Float = 0f
  private var highlightAngleDeg: Float = 45f

  private var defaultHighlightShader: Any? = null
  private var ambientHighlightShader: Any? = null

  init {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      defaultHighlightShader = runCatching { RuntimeShader(DefaultHighlightShaderString) }.getOrNull()
      ambientHighlightShader = runCatching { RuntimeShader(AmbientHighlightShaderString) }.getOrNull()
    }
  }

  fun configure(
    baseColor: Int,
    accentColor: Int,
    textColor: Int,
    opacity: Float,
    cornerRadiusPx: Float,
    strokeWidthPx: Float,
    glassEnabled: Boolean,
    tintStrength: Float,
    highlightIntensity: Float,
    chromaticEnabled: Boolean,
    depthEnabled: Boolean,
    shimmerEnabled: Boolean,
  ) {
    this.baseColor = baseColor
    this.accentColor = accentColor
    this.textColor = textColor
    this.opacity = opacity.coerceIn(0f, 1f)
    this.cornerRadiusPx = cornerRadiusPx.coerceAtLeast(0f)
    this.strokeWidthPx = strokeWidthPx.coerceAtLeast(1f)
    this.glassEnabled = glassEnabled
    this.tintStrength = tintStrength.coerceIn(0f, 1f)
    this.highlightIntensity = highlightIntensity.coerceIn(0f, 1f)
    this.chromaticEnabled = chromaticEnabled
    this.depthEnabled = depthEnabled
    this.shimmerEnabled = shimmerEnabled
    invalidateSelf()
  }

  fun setDynamicLight(shimmerPhaseRad: Float, highlightAngleDeg: Float) {
    this.shimmerPhaseRad = shimmerPhaseRad
    this.highlightAngleDeg = highlightAngleDeg
    invalidateSelf()
  }

  override fun onBoundsChange(bounds: Rect) {
    super.onBoundsChange(bounds)
    boundsF.set(bounds)
    clipPath.reset()
    clipPath.addRoundRect(boundsF, cornerRadiusPx, cornerRadiusPx, Path.Direction.CW)
  }

  override fun draw(canvas: Canvas) {
    val w = boundsF.width()
    val h = boundsF.height()
    if (w <= 1f || h <= 1f) return

    val r = cornerRadiusPx.coerceAtMost(minOf(w, h) / 2f)
    clipPath.reset()
    clipPath.addRoundRect(boundsF, r, r, Path.Direction.CW)

    if (!glassEnabled) {
      val a = (opacity * 255f).toInt().coerceIn(0, 255)
      basePaint.shader = null
      basePaint.color = ColorUtils.setAlphaComponent(baseColor, a)
      canvas.drawRoundRect(boundsF, r, r, basePaint)
      if (a > 15) {
        rimPaint.shader = null
        rimPaint.strokeWidth = strokeWidthPx * 0.7f
        rimPaint.color = ColorUtils.setAlphaComponent(textColor, 34)
        val inset = rimPaint.strokeWidth / 2f
        canvas.drawRoundRect(
          boundsF.left + inset,
          boundsF.top + inset,
          boundsF.right - inset,
          boundsF.bottom - inset,
          (r - inset).coerceAtLeast(0f),
          (r - inset).coerceAtLeast(0f),
          rimPaint,
        )
      }
      return
    }

    // 1. Clear translucent water-glass tint so refracted album artwork & dispersion stay vivid
    val waterNeutral = if (ColorUtils.calculateLuminance(baseColor) > 0.55) 0xFFEAF3FF.toInt() else 0xFF0E141E.toInt()
    val blendedTint = ColorUtils.blendARGB(waterNeutral, baseColor, tintStrength)
    val topAlpha = (opacity * 145f).toInt().coerceIn(10, 210)
    val midAlpha = (opacity * 96f).toInt().coerceIn(8, 185)
    val bottomAlpha = (opacity * 165f).toInt().coerceIn(14, 225)

    val topLit = ColorUtils.blendARGB(blendedTint, Color.WHITE, 0.28f * highlightIntensity)
    val bottomDeep = ColorUtils.blendARGB(blendedTint, Color.BLACK, 0.18f)

    canvas.save()
    canvas.clipPath(clipPath)

    basePaint.shader =
      LinearGradient(
        0f,
        0f,
        w * 0.35f,
        h,
        intArrayOf(
          ColorUtils.setAlphaComponent(topLit, topAlpha),
          ColorUtils.setAlphaComponent(blendedTint, midAlpha),
          ColorUtils.setAlphaComponent(bottomDeep, bottomAlpha),
        ),
        floatArrayOf(0f, 0.48f, 1f),
        Shader.TileMode.CLAMP,
      )
    canvas.drawRect(boundsF, basePaint)

    // Soft radial readability veil centered behind lyrics so edges remain crystal-clear for lens refraction
    val veilAlpha = (opacity * 78f + 16f).toInt().coerceIn(12, 92)
    causticPaint.shader =
      RadialGradient(
        w * 0.5f,
        h * 0.5f,
        maxOf(w * 0.48f, h * 0.9f),
        intArrayOf(
          ColorUtils.setAlphaComponent(waterNeutral, veilAlpha),
          Color.TRANSPARENT,
        ),
        floatArrayOf(0f, 1f),
        Shader.TileMode.CLAMP,
      )
    canvas.drawRect(boundsF, causticPaint)

    // 2. Flowing water caustic / specular light pocket reacting to drag angle & gentle drift
    val waveX =
      if (shimmerEnabled) {
        w * (0.5f + 0.36f * sin(shimmerPhaseRad.toDouble()).toFloat())
      } else {
        w * 0.38f
      }
    val waveY =
      if (shimmerEnabled) {
        h * (0.24f + 0.16f * cos((shimmerPhaseRad * 0.7f).toDouble()).toFloat())
      } else {
        h * 0.2f
      }
    val causticRadius = maxOf(w * 0.46f, h * 1.25f)
    val causticAlpha = (96f * highlightIntensity).toInt().coerceIn(0, 128)
    val causticColor = ColorUtils.blendARGB(Color.WHITE, accentColor, 0.26f)
    causticPaint.shader =
      RadialGradient(
        waveX,
        waveY,
        causticRadius,
        intArrayOf(
          ColorUtils.setAlphaComponent(causticColor, causticAlpha),
          ColorUtils.setAlphaComponent(accentColor, (causticAlpha * 0.28f).toInt()),
          Color.TRANSPARENT,
        ),
        floatArrayOf(0f, 0.42f, 1f),
        Shader.TileMode.CLAMP,
      )
    canvas.drawRect(boundsF, causticPaint)

    // 3. Convex droplet inner top meniscus sheen + crisp gloss lip
    val meniscusH = (h * 0.42f).coerceAtLeast(14f)
    meniscusPaint.shader =
      LinearGradient(
        0f,
        0f,
        0f,
        meniscusH,
        intArrayOf(
          ColorUtils.setAlphaComponent(Color.WHITE, (108f * highlightIntensity).toInt().coerceIn(0, 128)),
          ColorUtils.setAlphaComponent(Color.WHITE, (24f * highlightIntensity).toInt().coerceIn(0, 36)),
          Color.TRANSPARENT,
        ),
        floatArrayOf(0f, 0.34f, 1f),
        Shader.TileMode.CLAMP,
      )
    canvas.drawRect(boundsF.left, boundsF.top, boundsF.right, boundsF.top + meniscusH, meniscusPaint)

    // 4. Water depth bottom inner shadow & subtle counter-reflection lip
    if (depthEnabled) {
      val depthH = (h * 0.36f).coerceAtLeast(12f)
      depthPaint.shader =
        LinearGradient(
          0f,
          boundsF.bottom - depthH,
          0f,
          boundsF.bottom,
          intArrayOf(
            Color.TRANSPARENT,
            ColorUtils.setAlphaComponent(Color.BLACK, 52),
          ),
          floatArrayOf(0f, 1f),
          Shader.TileMode.CLAMP,
        )
      canvas.drawRect(boundsF.left, boundsF.bottom - depthH, boundsF.right, boundsF.bottom, depthPaint)
    }

    canvas.restore()

    // 5. Optional Chromatic Aberration prism rim (cyan/ice top-left -> rose/warm bottom-right)
    if (chromaticEnabled) {
      val inset = strokeWidthPx * 0.85f
      chromaPaint.strokeWidth = strokeWidthPx * 1.15f
      chromaPaint.shader =
        LinearGradient(
          0f,
          0f,
          w,
          h,
          intArrayOf(
            ColorUtils.setAlphaComponent(0xFF7BE3FF.toInt(), (138f * highlightIntensity).toInt()),
            ColorUtils.setAlphaComponent(Color.WHITE, (36f * highlightIntensity).toInt()),
            ColorUtils.setAlphaComponent(0xFFFF9EC7.toInt(), (115f * highlightIntensity).toInt()),
          ),
          floatArrayOf(0f, 0.5f, 1f),
          Shader.TileMode.CLAMP,
        )
      canvas.drawRoundRect(
        boundsF.left + inset,
        boundsF.top + inset,
        boundsF.right - inset,
        boundsF.bottom - inset,
        (r - inset).coerceAtLeast(0f),
        (r - inset).coerceAtLeast(0f),
        chromaPaint,
      )
    }

    // 6. Specular rounded-rect rim using Echo Music's vendored AGSL shaders on Android 13+
    val rimInset = strokeWidthPx * 0.45f
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && defaultHighlightShader is RuntimeShader) {
      val shader = defaultHighlightShader as RuntimeShader
      val rad = (highlightAngleDeg * PI / 180.0).toFloat()
      shader.setFloatUniform("size", w, h)
      shader.setFloatUniform("cornerRadii", r, r, r, r)
      shader.setColorUniform("color", ColorUtils.setAlphaComponent(Color.WHITE, (235f * highlightIntensity).toInt().coerceIn(0, 255)))
      shader.setFloatUniform("angle", rad)
      shader.setFloatUniform("falloff", 1.35f)
      shaderHighlightPaint.shader = shader
      shaderHighlightPaint.strokeWidth = strokeWidthPx * 1.15f
      canvas.drawRoundRect(
        boundsF.left + rimInset,
        boundsF.top + rimInset,
        boundsF.right - rimInset,
        boundsF.bottom - rimInset,
        (r - rimInset).coerceAtLeast(0f),
        (r - rimInset).coerceAtLeast(0f),
        shaderHighlightPaint,
      )

      if (depthEnabled && ambientHighlightShader is RuntimeShader) {
        val amb = ambientHighlightShader as RuntimeShader
        amb.setFloatUniform("size", w, h)
        amb.setFloatUniform("cornerRadii", r, r, r, r)
        amb.setFloatUniform("angle", rad)
        amb.setFloatUniform("falloff", 1.1f)
        shaderHighlightPaint.shader = amb
        shaderHighlightPaint.strokeWidth = strokeWidthPx * 0.65f
        canvas.drawRoundRect(
          boundsF.left + rimInset * 1.6f,
          boundsF.top + rimInset * 1.6f,
          boundsF.right - rimInset * 1.6f,
          boundsF.bottom - rimInset * 1.6f,
          (r - rimInset * 1.6f).coerceAtLeast(0f),
          (r - rimInset * 1.6f).coerceAtLeast(0f),
          shaderHighlightPaint,
        )
      }
    } else {
      // Fallback gradient rim for API 26–32
      rimPaint.strokeWidth = strokeWidthPx * 0.85f
      rimPaint.shader =
        LinearGradient(
          0f,
          0f,
          w,
          h,
          intArrayOf(
            ColorUtils.setAlphaComponent(Color.WHITE, (185f * highlightIntensity).toInt()),
            ColorUtils.setAlphaComponent(Color.WHITE, (28f * highlightIntensity).toInt()),
            ColorUtils.setAlphaComponent(Color.WHITE, (130f * highlightIntensity).toInt()),
          ),
          floatArrayOf(0f, 0.52f, 1f),
          Shader.TileMode.CLAMP,
        )
      canvas.drawRoundRect(
        boundsF.left + rimInset,
        boundsF.top + rimInset,
        boundsF.right - rimInset,
        boundsF.bottom - rimInset,
        (r - rimInset).coerceAtLeast(0f),
        (r - rimInset).coerceAtLeast(0f),
        rimPaint,
      )
    }
  }

  override fun setAlpha(alpha: Int) {
    basePaint.alpha = alpha
    invalidateSelf()
  }

  override fun setColorFilter(colorFilter: ColorFilter?) {
    basePaint.colorFilter = colorFilter
    invalidateSelf()
  }

  @Deprecated("Deprecated in Java")
  override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
