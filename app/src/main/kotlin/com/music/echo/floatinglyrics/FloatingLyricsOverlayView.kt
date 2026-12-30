package echo.music.iad1tya.floatinglyrics

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Outline
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextUtils
import android.text.style.ForegroundColorSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewOutlineProvider
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import echo.music.iad1tya.R
import echo.music.iad1tya.lyrics.floating.FloatingLyricsAlign
import echo.music.iad1tya.lyrics.floating.FloatingLyricsConfig
import echo.music.iad1tya.lyrics.floating.FloatingLyricsDragPhysics
import echo.music.iad1tya.lyrics.floating.FloatingLyricsRenderState
import echo.music.iad1tya.lyrics.floating.FloatingLyricsResolver
import echo.music.iad1tya.lyrics.floating.FloatingLyricsStyle
import echo.music.iad1tya.ui.component.LENS_MAX_DP
import echo.music.iad1tya.ui.component.backdrop.internal.RoundedRectRefractionShaderString
import echo.music.iad1tya.ui.component.backdrop.internal.RoundedRectRefractionWithDispersionShaderString
import echo.music.iad1tya.ui.component.glassSaturation
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot

/**
 * Pure-Android-View Floating Lyrics overlay with:
 * - Song-themed Liquid Glass optical surface (reusing Echo Music's AGSL highlight shaders on API 33+
 *   plus internally blurred song artwork backing on API 31+ — no full-screen blur artifacts)
 * - Fluid water / bouncy rubber drag physics with velocity tilt, squash-stretch, and spring settle
 * - Multi-line context display (1–5 configurable lines)
 * - Balanced centered controls pill with Previous/Next *lyric sentence* navigation
 */
@SuppressLint("ViewConstructor")
class FloatingLyricsOverlayView(
  context: Context,
  private val onDragDelta: (dx: Float, dy: Float) -> Unit,
  private val onDragEnd: (velocityX: Float, velocityY: Float) -> Unit,
  private val onPrevClick: () -> Unit,
  private val onPlayPauseClick: () -> Unit,
  private val onNextClick: () -> Unit,
  private val onLockClick: () -> Unit,
  private val onOpenAppClick: () -> Unit,
  private val onHideClick: () -> Unit,
) : FrameLayout(context) {

  private val density = context.resources.displayMetrics.density
  private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
  private val mainHandler = Handler(Looper.getMainLooper())

  private val cardFrame: FrameLayout
  private val glassArtBackdrop: ImageView
  private val glassLayerView: View
  private val glassDrawable = FloatingLyricsGlassDrawable()
  private val cardContainer: LinearLayout
  private val contentRow: LinearLayout
  private val albumArtView: ImageView
  private val textColumn: LinearLayout
  private val badgeView: TextView
  private val beforeLinesContainer: LinearLayout
  private val primaryTextView: TextView
  private val secondaryTextView: TextView
  private val afterLinesContainer: LinearLayout
  private val progressBar: ProgressBar
  private val controlsPillContainer: FrameLayout
  private val controlsRow: LinearLayout
  private val prevBtn: ImageButton
  private val playPauseBtn: ImageButton
  private val nextBtn: ImageButton
  private val lockBtn: ImageButton
  private val openBtn: ImageButton
  private val hideBtn: ImageButton

  private val badgeDrawable = GradientDrawable()
  private val progressBgDrawable = GradientDrawable()
  private val progressFillDrawable = GradientDrawable()
  private val controlsPillDrawable = GradientDrawable()

  private var controlsExpanded = false
  private var currentConfig = FloatingLyricsConfig()
  private var lastPrimaryText: String = ""
  private var lastSecondaryText: String? = null
  private var lastBeforeLines: List<String> = emptyList()
  private var lastAfterLines: List<String> = emptyList()
  private var lastStyle: FloatingLyricsStyle? = null
  private var lastCornerRadiusDp: Float = -1f
  private var lastOpticalKey: String = ""
  private var lastArtBitmap: Bitmap? = null
  private var refractionShader: Any? = null
  private var refractionDispersionShader: Any? = null

  private var downRawX = 0f
  private var downRawY = 0f
  private var lastRawX = 0f
  private var lastRawY = 0f
  private var isDragging = false
  private var velocityTracker: VelocityTracker? = null
  private var springAnimator: ValueAnimator? = null
  private var shimmerAnimator: ValueAnimator? = null
  private var shimmerPhaseRad: Float = 0f
  private var currentTiltAngle: Float = 0f

  private val collapseRunnable = Runnable {
    setControlsExpanded(false)
  }

  /**
   * Custom FrameLayout that prevents backdrop layers ([glassArtBackdrop], [glassLayerView])
   * from inflating the overlay window height when measured with WRAP_CONTENT (classic Android
   * ImageView + MATCH_PARENT trap that can expand an overlay across the whole screen!).
   */
  private inner class OverlayCardFrameLayout(context: Context) : FrameLayout(context) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
      val contentChild = cardContainer
      measureChildWithMargins(contentChild, widthMeasureSpec, 0, heightMeasureSpec, 0)
      val measuredW =
        resolveSize(
          contentChild.measuredWidth + paddingLeft + paddingRight,
          widthMeasureSpec,
        )
      val maxAllowedH =
        (context.resources.displayMetrics.heightPixels * 0.45f).toInt().coerceAtLeast(dp(120))
      val rawContentH = contentChild.measuredHeight + paddingTop + paddingBottom
      val measuredH = resolveSize(rawContentH.coerceAtMost(maxAllowedH), heightMeasureSpec)

      val exactW = MeasureSpec.makeMeasureSpec((measuredW - paddingLeft - paddingRight).coerceAtLeast(0), MeasureSpec.EXACTLY)
      val exactH = MeasureSpec.makeMeasureSpec((measuredH - paddingTop - paddingBottom).coerceAtLeast(0), MeasureSpec.EXACTLY)

      glassArtBackdrop.measure(exactW, exactH)
      glassLayerView.measure(exactW, exactH)
      if (progressBar.visibility != View.GONE) {
        progressBar.measure(exactW, MeasureSpec.makeMeasureSpec(dp(3), MeasureSpec.EXACTLY))
      }
      setMeasuredDimension(measuredW, measuredH)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
      super.onSizeChanged(w, h, oldw, oldh)
      if (w > 1 && h > 1) {
        post { applyOpticalRenderEffect(w, h) }
      }
    }
  }

  init {
    clipChildren = false
    clipToPadding = false
    // Breathing room so water tilt / rubber bounce never clips at the WindowManager surface edge
    setPadding(dp(6), dp(6), dp(6), dp(6))

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      refractionShader = runCatching { RuntimeShader(RoundedRectRefractionShaderString) }.getOrNull()
      refractionDispersionShader =
        runCatching { RuntimeShader(RoundedRectRefractionWithDispersionShaderString) }.getOrNull()
    }

    val roundedOutline =
      object : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) {
          val r = currentCornerRadiusPx(view.height.toFloat())
          outline.setRoundRect(0, 0, view.width, view.height, r)
        }
      }

    cardFrame =
      OverlayCardFrameLayout(context).apply {
        clipChildren = true
        clipToPadding = true
        clipToOutline = true
        outlineProvider = roundedOutline
      }

    glassArtBackdrop =
      ImageView(context).apply {
        scaleType = ImageView.ScaleType.CENTER_CROP
        clipToOutline = true
        outlineProvider = roundedOutline
        alpha = 0.88f
        visibility = View.GONE
      }

    glassLayerView =
      View(context).apply {
        background = glassDrawable
      }

    cardContainer =
      LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(12), dp(8), dp(12), dp(8))
      }

    contentRow =
      LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
      }

    albumArtView =
      ImageView(context).apply {
        scaleType = ImageView.ScaleType.CENTER_CROP
        clipToOutline = true
        outlineProvider =
          object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
              val r =
                if (currentConfig.style == FloatingLyricsStyle.CAPSULE) view.height / 2f
                else dpF(9f)
              outline.setRoundRect(0, 0, view.width, view.height, r)
            }
          }
        setImageResource(R.drawable.ic_widget_lyrics_pill)
        val lp = LinearLayout.LayoutParams(dp(38), dp(38)).apply { marginEnd = dp(10) }
        layoutParams = lp
      }

    textColumn =
      LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
      }

    badgeView =
      TextView(context).apply {
        background = badgeDrawable
        setPadding(dp(6), dp(1), dp(6), dp(1))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        letterSpacing = 0.05f
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        visibility = View.GONE
        layoutParams =
          LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(2)
          }
      }

    beforeLinesContainer =
      LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        visibility = View.GONE
      }

    primaryTextView =
      TextView(context).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
        includeFontPadding = false
      }

    secondaryTextView =
      TextView(context).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
        includeFontPadding = false
        visibility = View.GONE
        layoutParams =
          LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(2)
          }
      }

    afterLinesContainer =
      LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        visibility = View.GONE
      }

    textColumn.addView(badgeView)
    textColumn.addView(beforeLinesContainer)
    textColumn.addView(primaryTextView)
    textColumn.addView(secondaryTextView)
    textColumn.addView(afterLinesContainer)

    contentRow.addView(albumArtView)
    contentRow.addView(textColumn)

    progressBar =
      ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
        max = 1000
        visibility = View.GONE
        layoutParams =
          LayoutParams(LayoutParams.MATCH_PARENT, dp(3)).apply {
            gravity = Gravity.BOTTOM
          }
        progressDrawable =
          android.graphics.drawable.LayerDrawable(
              arrayOf(
                progressBgDrawable,
                android.graphics.drawable.ClipDrawable(
                  progressFillDrawable,
                  Gravity.START,
                  android.graphics.drawable.ClipDrawable.HORIZONTAL,
                ),
              ),
            )
            .apply {
              setId(0, android.R.id.background)
              setId(1, android.R.id.progress)
            }
      }

    // Centered, balanced pill bar so icons stay dead-center and legible over busy apps behind
    controlsPillContainer =
      FrameLayout(context).apply {
        background = controlsPillDrawable
        visibility = View.GONE
        layoutParams =
          LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(8)
          }
        setPadding(dp(4), dp(2), dp(4), dp(2))
      }

    controlsRow =
      LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
      }

    prevBtn = makeControlButton(R.drawable.ic_nav_chevron_left, "Previous lyric sentence") {
      resetCollapseTimer()
      onPrevClick()
    }
    playPauseBtn = makeControlButton(R.drawable.pause, "Play or Pause") {
      resetCollapseTimer()
      onPlayPauseClick()
    }
    nextBtn = makeControlButton(R.drawable.ic_nav_chevron_right, "Next lyric sentence") {
      resetCollapseTimer()
      onNextClick()
    }
    lockBtn = makeControlButton(R.drawable.lock, "Lock touch pass-through") {
      setControlsExpanded(false)
      onLockClick()
    }
    openBtn = makeControlButton(R.drawable.arrow_top_left, "Open Echo Music") {
      setControlsExpanded(false)
      onOpenAppClick()
    }
    hideBtn = makeControlButton(R.drawable.visibility_off, "Hide floating lyrics") {
      setControlsExpanded(false)
      onHideClick()
    }

    listOf(prevBtn, playPauseBtn, nextBtn, lockBtn, openBtn, hideBtn).forEach { btn ->
      controlsRow.addView(btn)
    }
    controlsPillContainer.addView(controlsRow)

    cardContainer.addView(contentRow)
    cardContainer.addView(controlsPillContainer)

    cardFrame.addView(glassArtBackdrop, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    cardFrame.addView(glassLayerView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    cardFrame.addView(cardContainer, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    cardFrame.addView(progressBar)

    addView(cardFrame, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
  }

  private fun currentCornerRadiusPx(heightPx: Float): Float =
    if (currentConfig.style == FloatingLyricsStyle.CAPSULE) {
      if (heightPx > 0f) heightPx / 2f else dpF(28f)
    } else {
      dpF(currentConfig.cornerRadiusDp)
    }

  private fun makeControlButton(iconRes: Int, contentDesc: String, onClick: () -> Unit): ImageButton =
    ImageButton(context).apply {
      setImageResource(iconRes)
      contentDescription = contentDesc
      scaleType = ImageView.ScaleType.FIT_CENTER
      setPadding(dp(7), dp(7), dp(7), dp(7))
      val outValue = TypedValue()
      context.theme.resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, outValue, true)
      if (outValue.resourceId != 0) setBackgroundResource(outValue.resourceId) else background = null
      // Equal weight across the full pill keeps icons symmetrically centered on all widths
      layoutParams = LinearLayout.LayoutParams(0, dp(34), 1f)
      setOnClickListener { onClick() }
    }

  fun setAlbumArt(bitmap: Bitmap?) {
    if (bitmap === lastArtBitmap) return
    lastArtBitmap = bitmap
    if (bitmap != null) {
      albumArtView.setImageBitmap(bitmap)
      glassArtBackdrop.setImageBitmap(bitmap)
    } else {
      albumArtView.setImageResource(R.drawable.ic_widget_lyrics_pill)
      glassArtBackdrop.setImageDrawable(null)
    }
  }

  fun render(state: FloatingLyricsRenderState) {
    val cfg = state.config
    currentConfig = cfg
    val isMinimal = cfg.style == FloatingLyricsStyle.MINIMAL_TEXT
    val isCapsule = cfg.style == FloatingLyricsStyle.CAPSULE
    val useGlass = cfg.liquidGlassEnabled && (!isMinimal || controlsExpanded)

    // Surface / Liquid Glass styling
    if (isMinimal && !controlsExpanded) {
      glassLayerView.visibility = View.GONE
      glassArtBackdrop.visibility = View.GONE
      cardContainer.setPadding(dp(8), dp(4), dp(8), dp(4))
      cardFrame.elevation = 0f
    } else {
      glassLayerView.visibility = View.VISIBLE
      val effectiveAlpha = if (isMinimal) 0.78f else cfg.bgOpacity.coerceIn(0f, 1f)
      val radiusDp = if (isCapsule) 28f else cfg.cornerRadiusDp
      glassDrawable.configure(
        baseColor = state.backgroundColor,
        accentColor = state.accentColor,
        textColor = state.textColor,
        opacity = effectiveAlpha,
        cornerRadiusPx = dpF(radiusDp),
        strokeWidthPx = dpF(1.2f),
        glassEnabled = useGlass,
        tintStrength = cfg.glassTintStrength,
        highlightIntensity = cfg.glassHighlightIntensity,
        chromaticEnabled = cfg.glassChromaticAberration,
        depthEnabled = cfg.glassDepthEffect,
        shimmerEnabled = cfg.glassShimmer,
      )
      // Real Echo Music Liquid Glass optical backdrop (Vibrancy + Blur + AGSL Lens Refraction/Dispersion)
      // Strictly scoped inside cardFrame so other apps behind the overlay are never blurred.
      val showArtBacking = useGlass && lastArtBitmap != null
      glassArtBackdrop.visibility = if (showArtBacking) View.VISIBLE else View.GONE
      if (showArtBacking) {
        glassArtBackdrop.alpha = (0.58f + 0.30f * (1f - effectiveAlpha)).coerceIn(0.48f, 0.90f)
        if (cardFrame.width > 1 && cardFrame.height > 1) {
          applyOpticalRenderEffect(cardFrame.width, cardFrame.height)
        }
      } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        glassArtBackdrop.setRenderEffect(null)
        lastOpticalKey = ""
      }
      val padH = if (isCapsule) dp(14) else dp(13)
      val padV = if (isCapsule) dp(8) else dp(10)
      cardContainer.setPadding(padH, padV, padH, padV)
      cardFrame.elevation = if (effectiveAlpha > 0.08f || showArtBacking) dpF(8f) else 0f
    }

    if (lastStyle != cfg.style || lastCornerRadiusDp != cfg.cornerRadiusDp) {
      cardFrame.invalidateOutline()
      albumArtView.invalidateOutline()
      glassArtBackdrop.invalidateOutline()
    }
    lastStyle = cfg.style
    lastCornerRadiusDp = cfg.cornerRadiusDp

    // Manage continuous water shimmer animation only while needed
    updateShimmerAnimation(useGlass && cfg.glassShimmer && isAttachedToWindow)

    // Album art thumbnail
    val showArt = cfg.showAlbumArt && !isMinimal
    albumArtView.visibility = if (showArt) View.VISIBLE else View.GONE
    if (showArt) {
      val sizeDp = if (isCapsule) 28 else 38
      val lp = albumArtView.layoutParams as LinearLayout.LayoutParams
      if (lp.width != dp(sizeDp) || lp.height != dp(sizeDp)) {
        lp.width = dp(sizeDp)
        lp.height = dp(sizeDp)
        albumArtView.layoutParams = lp
      }
    }

    // Alignment
    val gravity =
      when (cfg.textAlign) {
        FloatingLyricsAlign.LEFT -> Gravity.START
        FloatingLyricsAlign.CENTER -> Gravity.CENTER_HORIZONTAL
        FloatingLyricsAlign.RIGHT -> Gravity.END
      }
    val textAlignment =
      when (cfg.textAlign) {
        FloatingLyricsAlign.LEFT -> View.TEXT_ALIGNMENT_VIEW_START
        FloatingLyricsAlign.CENTER -> View.TEXT_ALIGNMENT_CENTER
        FloatingLyricsAlign.RIGHT -> View.TEXT_ALIGNMENT_VIEW_END
      }
    textColumn.gravity = gravity
    beforeLinesContainer.gravity = gravity
    afterLinesContainer.gravity = gravity
    primaryTextView.gravity = gravity
    primaryTextView.textAlignment = textAlignment
    secondaryTextView.gravity = gravity
    secondaryTextView.textAlignment = textAlignment

    // Text size & shadow
    val effectiveSp = if (isCapsule) (cfg.textSizeSp - 1.5f).coerceAtLeast(11f) else cfg.textSizeSp
    val secondarySp = (effectiveSp - 2.5f).coerceAtLeast(10f)
    val contextSp = (effectiveSp - 3f).coerceAtLeast(9.5f)
    primaryTextView.setTextSize(TypedValue.COMPLEX_UNIT_SP, effectiveSp)
    primaryTextView.maxLines = if (isCapsule && cfg.lineCount <= 2) 1 else 2
    secondaryTextView.setTextSize(TypedValue.COMPLEX_UNIT_SP, secondarySp)
    secondaryTextView.maxLines = if (isCapsule) 1 else 2

    val shadowColor =
      if (ColorUtils.calculateLuminance(state.textColor) > 0.4) 0xCC000000.toInt()
      else 0xBBFFFFFF.toInt()
    val useShadow = cfg.textShadow || isMinimal
    val shadowRadius = if (isMinimal) dpF(5f) else dpF(2.8f)

    if (useShadow) {
      primaryTextView.setShadowLayer(shadowRadius, 0f, dpF(1f), shadowColor)
      secondaryTextView.setShadowLayer(shadowRadius * 0.8f, 0f, dpF(1f), shadowColor)
    } else {
      primaryTextView.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
      secondaryTextView.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
    }

    // Badge (compact pill with live dot so Shadowing feels unified with the Liquid Glass overlay)
    val badge = state.content.badgeText?.takeIf(String::isNotBlank)
    if (badge != null && !isCapsule) {
      badgeView.text = "● $badge"
      badgeView.setTextColor(state.accentColor)
      badgeDrawable.cornerRadius = dpF(10f)
      badgeDrawable.setColor(ColorUtils.setAlphaComponent(state.accentColor, 34))
      badgeDrawable.setStroke(dp(1), ColorUtils.setAlphaComponent(state.accentColor, 82))
      badgeView.visibility = View.VISIBLE
    } else {
      badgeView.visibility = View.GONE
    }

    // Extra context lines BEFORE current line
    val beforeLines = state.content.extraLinesBefore
    if (beforeLines != lastBeforeLines) {
      rebuildContextLines(
        container = beforeLinesContainer,
        lines = beforeLines,
        textColor = ColorUtils.setAlphaComponent(state.textColor, 145),
        textSizeSp = contextSp,
        gravity = gravity,
        textAlignment = textAlignment,
        useShadow = useShadow,
        shadowRadius = shadowRadius * 0.7f,
        shadowColor = shadowColor,
        bottomMarginDp = 2,
        topMarginDp = 0,
      )
      lastBeforeLines = beforeLines
    } else {
      styleContextLines(beforeLinesContainer, ColorUtils.setAlphaComponent(state.textColor, 145), contextSp, gravity, textAlignment)
    }

    // Primary text with optional word karaoke highlight
    val primaryRaw = state.content.primaryText
    val textChanged = primaryRaw != lastPrimaryText
    val karaokeSpan =
      if (cfg.wordKaraoke && !state.content.isShadowing) {
        FloatingLyricsResolver.computeWordKaraoke(
          fullText = primaryRaw,
          words = state.content.words,
          positionSec = state.content.karaokePositionSec,
        )
      } else {
        null
      }

    if (karaokeSpan != null && primaryRaw.isNotEmpty()) {
      val dimBase = ColorUtils.setAlphaComponent(state.textColor, 185)
      val sb = SpannableStringBuilder(primaryRaw)
      sb.setSpan(ForegroundColorSpan(dimBase), 0, primaryRaw.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
      val completedEnd = karaokeSpan.highlightedCharCount.coerceIn(0, primaryRaw.length)
      if (completedEnd > 0) {
        sb.setSpan(
          ForegroundColorSpan(state.accentColor),
          0,
          completedEnd,
          Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
        )
      }
      val activeStart = karaokeSpan.activeWordStart.coerceIn(0, primaryRaw.length)
      val activeEnd = karaokeSpan.activeWordEnd.coerceIn(activeStart, primaryRaw.length)
      if (activeEnd > activeStart) {
        val activeColor =
          ColorUtils.blendARGB(dimBase, state.accentColor, karaokeSpan.activeWordFraction)
        sb.setSpan(
          ForegroundColorSpan(activeColor),
          activeStart,
          activeEnd,
          Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
        )
      }
      primaryTextView.text = sb
    } else {
      primaryTextView.setTextColor(state.textColor)
      if (textChanged || primaryTextView.text.toString() != primaryRaw) {
        primaryTextView.text = primaryRaw
      }
    }

    if (textChanged && lastPrimaryText.isNotEmpty()) {
      primaryTextView.animate().cancel()
      primaryTextView.alpha = 0.35f
      primaryTextView.animate().alpha(1f).setDuration(180L).start()
    }
    lastPrimaryText = primaryRaw

    // Secondary line
    val secondaryRaw = state.content.secondaryText?.takeIf(String::isNotBlank)
    if (secondaryRaw != null) {
      secondaryTextView.setTextColor(state.secondaryTextColor)
      if (secondaryRaw != lastSecondaryText) {
        secondaryTextView.text = secondaryRaw
        secondaryTextView.animate().cancel()
        secondaryTextView.alpha = 0.4f
        secondaryTextView.animate().alpha(1f).setDuration(180L).start()
        lastSecondaryText = secondaryRaw
      }
      secondaryTextView.visibility = View.VISIBLE
    } else {
      secondaryTextView.visibility = View.GONE
      lastSecondaryText = null
    }

    // Extra context lines AFTER secondary line
    val afterLines = state.content.extraLinesAfter
    if (afterLines != lastAfterLines) {
      rebuildContextLines(
        container = afterLinesContainer,
        lines = afterLines,
        textColor = ColorUtils.setAlphaComponent(state.textColor, 145),
        textSizeSp = contextSp,
        gravity = gravity,
        textAlignment = textAlignment,
        useShadow = useShadow,
        shadowRadius = shadowRadius * 0.7f,
        shadowColor = shadowColor,
        bottomMarginDp = 0,
        topMarginDp = 2,
      )
      lastAfterLines = afterLines
    } else {
      styleContextLines(afterLinesContainer, ColorUtils.setAlphaComponent(state.textColor, 145), contextSp, gravity, textAlignment)
    }

    // Progress bar (Shadowing clip / speak countdown)
    val frac = state.content.progressFraction
    if (frac != null) {
      progressBgDrawable.cornerRadius = dpF(2f)
      progressBgDrawable.setColor(ColorUtils.setAlphaComponent(state.textColor, 50))
      progressFillDrawable.cornerRadius = dpF(2f)
      progressFillDrawable.setColor(state.accentColor)
      progressBar.progress = (frac.coerceIn(0f, 1f) * 1000f).toInt()
      progressBar.visibility = View.VISIBLE
    } else {
      progressBar.visibility = View.GONE
    }

    // Balanced centered controls pill styling (high contrast over underlying text)
    val pillBgBase =
      if (ColorUtils.calculateLuminance(state.textColor) > 0.4) 0xFF0A0A10.toInt()
      else 0xFFFFFFFF.toInt()
    controlsPillDrawable.cornerRadius = dpF(18f)
    controlsPillDrawable.setColor(ColorUtils.setAlphaComponent(pillBgBase, 148))
    controlsPillDrawable.setStroke(dp(1), ColorUtils.setAlphaComponent(state.textColor, 40))

    playPauseBtn.setImageResource(if (state.isPlaying) R.drawable.pause else R.drawable.play)
    lockBtn.setImageResource(if (cfg.locked) R.drawable.lock_open else R.drawable.lock)
    listOf(prevBtn, playPauseBtn, nextBtn, lockBtn, openBtn, hideBtn).forEach { btn ->
      btn.setColorFilter(state.textColor)
    }

    if (cfg.locked && controlsExpanded) {
      setControlsExpanded(false)
    }
  }

  private fun rebuildContextLines(
    container: LinearLayout,
    lines: List<String>,
    textColor: Int,
    textSizeSp: Float,
    gravity: Int,
    textAlignment: Int,
    useShadow: Boolean,
    shadowRadius: Float,
    shadowColor: Int,
    bottomMarginDp: Int,
    topMarginDp: Int,
  ) {
    container.removeAllViews()
    if (lines.isEmpty()) {
      container.visibility = View.GONE
      return
    }
    container.visibility = View.VISIBLE
    for (line in lines) {
      val tv =
        TextView(context).apply {
          text = line
          setTextColor(textColor)
          setTextSize(TypedValue.COMPLEX_UNIT_SP, textSizeSp)
          this.gravity = gravity
          this.textAlignment = textAlignment
          maxLines = 1
          ellipsize = TextUtils.TruncateAt.END
          includeFontPadding = false
          if (useShadow) setShadowLayer(shadowRadius, 0f, dpF(0.8f), shadowColor)
          layoutParams =
            LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
              if (topMarginDp > 0) topMargin = dp(topMarginDp)
              if (bottomMarginDp > 0) bottomMargin = dp(bottomMarginDp)
            }
        }
      container.addView(tv)
    }
  }

  private fun styleContextLines(
    container: LinearLayout,
    textColor: Int,
    textSizeSp: Float,
    gravity: Int,
    textAlignment: Int,
  ) {
    for (i in 0 until container.childCount) {
      val tv = container.getChildAt(i) as? TextView ?: continue
      tv.setTextColor(textColor)
      tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSizeSp)
      tv.gravity = gravity
      tv.textAlignment = textAlignment
    }
  }

  private fun updateShimmerAnimation(shouldRun: Boolean) {
    if (!shouldRun) {
      shimmerAnimator?.cancel()
      shimmerAnimator = null
      return
    }
    if (shimmerAnimator?.isRunning == true) return
    shimmerAnimator =
      ValueAnimator.ofFloat(0f, (2.0 * PI).toFloat()).apply {
        duration = 6_000L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener { anim ->
          shimmerPhaseRad = anim.animatedValue as Float
          glassDrawable.setDynamicLight(shimmerPhaseRad, 45f + currentTiltAngle * 10f)
        }
        start()
      }
  }

  private fun setControlsExpanded(expanded: Boolean) {
    controlsExpanded = expanded
    controlsPillContainer.visibility = if (expanded) View.VISIBLE else View.GONE
    mainHandler.removeCallbacks(collapseRunnable)
    if (expanded) {
      mainHandler.postDelayed(collapseRunnable, 4_500L)
      if (currentConfig.style == FloatingLyricsStyle.MINIMAL_TEXT) {
        glassLayerView.visibility = View.VISIBLE
      }
    } else if (currentConfig.style == FloatingLyricsStyle.MINIMAL_TEXT) {
      glassLayerView.visibility = View.GONE
    }
  }

  private fun resetCollapseTimer() {
    mainHandler.removeCallbacks(collapseRunnable)
    if (controlsExpanded) {
      mainHandler.postDelayed(collapseRunnable, 4_500L)
    }
  }

  private fun physicsParams(): Triple<Float, Float, Float> =
    when (currentConfig.dragPhysics) {
      FloatingLyricsDragPhysics.BOUNCY_RUBBER -> Triple(1.35f, 0.42f, 18f) // (intensity, damping, omega)
      FloatingLyricsDragPhysics.FLUID_WATER -> Triple(0.95f, 0.56f, 13f)
      FloatingLyricsDragPhysics.CRISP -> Triple(0.22f, 0.92f, 22f)
    }

  private fun applyDragPhysics(vx: Float, vy: Float) {
    val (intensity, _, _) = physicsParams()
    if (intensity <= 0.25f) return
    val speed = hypot(vx, vy)
    val tilt = (vx / 2600f).coerceIn(-1f, 1f) * 4.5f * intensity
    val stretch = (speed / 3800f).coerceIn(0f, 1f) * 0.065f * intensity
    val verticalSquash = (vy / 3200f).coerceIn(-1f, 1f) * 0.03f * intensity

    currentTiltAngle = tilt
    cardFrame.rotation = tilt
    cardFrame.scaleX = (1f + stretch - abs(verticalSquash) * 0.4f).coerceIn(0.92f, 1.12f)
    cardFrame.scaleY = (1f - stretch * 0.65f + abs(verticalSquash) * 0.5f).coerceIn(0.90f, 1.10f)
    glassDrawable.setDynamicLight(shimmerPhaseRad, 45f + tilt * 8f)
  }

  private fun settleSpringPhysics(vx: Float, vy: Float) {
    springAnimator?.cancel()
    val (intensity, zeta, omega) = physicsParams()
    val startRot = cardFrame.rotation
    val startSx = cardFrame.scaleX
    val startSy = cardFrame.scaleY
    val startTy = (vy / 4200f).coerceIn(-1f, 1f) * dpF(8f * intensity)

    if (abs(startRot) < 0.05f && abs(startSx - 1f) < 0.002f && abs(startSy - 1f) < 0.002f && abs(startTy) < 0.5f) {
      cardFrame.rotation = 0f
      cardFrame.scaleX = 1f
      cardFrame.scaleY = 1f
      cardFrame.translationY = 0f
      return
    }

    val omegaD = omega * kotlin.math.sqrt((1f - zeta * zeta).coerceAtLeast(0.05f))
    val durationMs = if (currentConfig.dragPhysics == FloatingLyricsDragPhysics.CRISP) 220L else 620L
    val rotBoost = (vx / 6000f).coerceIn(-0.4f, 0.4f) * intensity

    springAnimator =
      ValueAnimator.ofFloat(0f, 1f).apply {
        duration = durationMs
        interpolator = LinearInterpolator()
        addUpdateListener { anim ->
          val t = (anim.animatedValue as Float) * (durationMs / 1000f)
          val decay = exp(-zeta * omega * t)
          val wave = decay * cos((omegaD * t).toDouble()).toFloat()
          val rot = (startRot + rotBoost * 8f) * wave
          cardFrame.rotation = rot
          cardFrame.scaleX = 1f + (startSx - 1f) * wave
          cardFrame.scaleY = 1f + (startSy - 1f) * wave
          cardFrame.translationY = startTy * wave
          currentTiltAngle = rot
          glassDrawable.setDynamicLight(shimmerPhaseRad, 45f + rot * 8f)
        }
        start()
      }
  }

  override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
    if (currentConfig.locked) return false
    when (ev.actionMasked) {
      MotionEvent.ACTION_DOWN -> {
        springAnimator?.cancel()
        downRawX = ev.rawX
        downRawY = ev.rawY
        lastRawX = ev.rawX
        lastRawY = ev.rawY
        isDragging = false
        velocityTracker?.recycle()
        velocityTracker = VelocityTracker.obtain().apply { addMovement(ev) }
      }
      MotionEvent.ACTION_MOVE -> {
        velocityTracker?.addMovement(ev)
        val dxTotal = abs(ev.rawX - downRawX)
        val dyTotal = abs(ev.rawY - downRawY)
        if (dxTotal > touchSlop || dyTotal > touchSlop) {
          isDragging = true
          return true
        }
      }
    }
    return false
  }

  @SuppressLint("ClickableViewAccessibility")
  override fun onTouchEvent(event: MotionEvent): Boolean {
    if (currentConfig.locked) return false
    when (event.actionMasked) {
      MotionEvent.ACTION_DOWN -> {
        springAnimator?.cancel()
        downRawX = event.rawX
        downRawY = event.rawY
        lastRawX = event.rawX
        lastRawY = event.rawY
        isDragging = false
        velocityTracker?.recycle()
        velocityTracker = VelocityTracker.obtain().apply { addMovement(event) }
        return true
      }
      MotionEvent.ACTION_MOVE -> {
        velocityTracker?.addMovement(event)
        velocityTracker?.computeCurrentVelocity(1000)
        val vx = velocityTracker?.xVelocity ?: 0f
        val vy = velocityTracker?.yVelocity ?: 0f
        val dx = event.rawX - lastRawX
        val dy = event.rawY - lastRawY
        if (!isDragging && (abs(event.rawX - downRawX) > touchSlop || abs(event.rawY - downRawY) > touchSlop)) {
          isDragging = true
        }
        if (isDragging) {
          onDragDelta(dx, dy)
          applyDragPhysics(vx, vy)
        }
        lastRawX = event.rawX
        lastRawY = event.rawY
        return true
      }
      MotionEvent.ACTION_UP -> {
        velocityTracker?.addMovement(event)
        velocityTracker?.computeCurrentVelocity(1000)
        val vx = velocityTracker?.xVelocity ?: 0f
        val vy = velocityTracker?.yVelocity ?: 0f
        velocityTracker?.recycle()
        velocityTracker = null
        if (isDragging) {
          settleSpringPhysics(vx, vy)
          onDragEnd(vx, vy)
        } else if (currentConfig.showControlsOnTap) {
          setControlsExpanded(!controlsExpanded)
          // Gentle water pulse on tap
          settleSpringPhysics(0f, -650f)
        }
        isDragging = false
        return true
      }
      MotionEvent.ACTION_CANCEL -> {
        velocityTracker?.recycle()
        velocityTracker = null
        if (isDragging) {
          settleSpringPhysics(0f, 0f)
          onDragEnd(0f, 0f)
        }
        isDragging = false
        return true
      }
    }
    return super.onTouchEvent(event)
  }

  override fun onAttachedToWindow() {
    super.onAttachedToWindow()
    updateShimmerAnimation(currentConfig.liquidGlassEnabled && currentConfig.glassShimmer && currentConfig.style != FloatingLyricsStyle.MINIMAL_TEXT)
  }

  override fun onDetachedFromWindow() {
    mainHandler.removeCallbacks(collapseRunnable)
    springAnimator?.cancel()
    springAnimator = null
    shimmerAnimator?.cancel()
    shimmerAnimator = null
    velocityTracker?.recycle()
    velocityTracker = null
    super.onDetachedFromWindow()
  }

  /**
   * Chains Echo Music's real Liquid Glass RenderEffect pipeline directly onto [glassArtBackdrop]:
   * Vibrancy (saturation) -> Blur (exact dp, 0 = crystal clear) -> AGSL Lens Refraction
   * (with optional 7-band chromatic dispersion & depth effect on API 33+).
   */
  private fun applyOpticalRenderEffect(w: Int, h: Int) {
    if (w <= 1 || h <= 1) return
    val cfg = currentConfig
    val useGlass = cfg.liquidGlassEnabled && (cfg.style != FloatingLyricsStyle.MINIMAL_TEXT || controlsExpanded)
    if (!useGlass || lastArtBitmap == null) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        glassArtBackdrop.setRenderEffect(null)
      } else {
        glassArtBackdrop.colorFilter = null
      }
      lastOpticalKey = ""
      return
    }

    val radiusPx = currentCornerRadiusPx(h.toFloat()).coerceIn(0f, minOf(w, h) / 2f)
    val saturation = glassSaturation(cfg.glassVibrancy)
    val blurDp = cfg.glassBlurRadiusDp.coerceIn(0f, 36f)
    val lensHeightFrac = cfg.glassLensHeight.coerceIn(0f, 1f)
    val lensAmountFrac = cfg.glassLensAmount.coerceIn(0f, 1f)
    val key =
      "$w|$h|${radiusPx.toInt()}|${"%.2f".format(saturation)}|${"%.1f".format(blurDp)}|${"%.2f".format(lensHeightFrac)}|${"%.2f".format(lensAmountFrac)}|${cfg.glassChromaticAberration}|${cfg.glassDepthEffect}"
    if (key == lastOpticalKey) return
    lastOpticalKey = key

    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
      glassArtBackdrop.colorFilter =
        if (abs(saturation - 1f) > 0.01f) {
          ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(saturation) })
        } else {
          null
        }
      return
    }

    glassArtBackdrop.colorFilter = null
    var effect: RenderEffect? = null

    if (abs(saturation - 1f) > 0.01f) {
      val cm = ColorMatrix().apply { setSaturation(saturation) }
      effect = RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(cm))
    }

    val blurPx = dpF(blurDp)
    if (blurPx > 0.5f) {
      val blurEffect = RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
      effect = if (effect != null) RenderEffect.createChainEffect(blurEffect, effect) else blurEffect
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && lensHeightFrac > 0.01f && lensAmountFrac > 0.01f) {
      val shaderObj =
        if (cfg.glassChromaticAberration) refractionDispersionShader ?: refractionShader
        else refractionShader
      if (shaderObj is RuntimeShader) {
        val wf = w.toFloat()
        val hf = h.toFloat()
        val maxHalf = minOf(wf, hf) * 0.5f
        val refractionHeightPx = dpF(lensHeightFrac * LENS_MAX_DP).coerceIn(1f, maxHalf)
        val refractionAmountPx = dpF(lensAmountFrac * LENS_MAX_DP).coerceIn(0f, maxHalf * 1.4f)
        val lensEffect =
          runCatching {
            shaderObj.setFloatUniform("size", wf, hf)
            shaderObj.setFloatUniform("offset", 0f, 0f)
            shaderObj.setFloatUniform("cornerRadii", radiusPx, radiusPx, radiusPx, radiusPx)
            shaderObj.setFloatUniform("refractionHeight", refractionHeightPx)
            shaderObj.setFloatUniform("refractionAmount", -refractionAmountPx)
            shaderObj.setFloatUniform("depthEffect", if (cfg.glassDepthEffect) 1f else 0f)
            if (cfg.glassChromaticAberration && shaderObj === refractionDispersionShader) {
              shaderObj.setFloatUniform("chromaticAberration", 1f)
            }
            RenderEffect.createRuntimeShaderEffect(shaderObj, "content")
          }.getOrNull()
        if (lensEffect != null) {
          effect = if (effect != null) RenderEffect.createChainEffect(lensEffect, effect) else lensEffect
        }
      }
    }

    glassArtBackdrop.setRenderEffect(effect)
  }

  private fun dp(value: Int): Int = (value * density).toInt()
  private fun dpF(value: Float): Float = value * density
}
