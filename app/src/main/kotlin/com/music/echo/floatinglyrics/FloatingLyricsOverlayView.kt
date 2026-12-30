package echo.music.iad1tya.floatinglyrics

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextUtils
import android.text.style.ForegroundColorSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewOutlineProvider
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
import echo.music.iad1tya.lyrics.floating.FloatingLyricsRenderState
import echo.music.iad1tya.lyrics.floating.FloatingLyricsResolver
import echo.music.iad1tya.lyrics.floating.FloatingLyricsStyle
import kotlin.math.abs

/**
 * Lightweight pure-Android-View overlay renderer for Floating Lyrics.
 * Zero Compose overhead in background Service, 60–120fps WindowManager dragging,
 * smooth word-by-word karaoke highlighting, Dynamic-Island capsule style,
 * transparent minimal text mode, and expandable tap controls.
 */
@SuppressLint("ViewConstructor")
class FloatingLyricsOverlayView(
  context: Context,
  private val onDragDelta: (dx: Float, dy: Float) -> Unit,
  private val onDragEnd: () -> Unit,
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

  private val cardContainer: LinearLayout
  private val contentRow: LinearLayout
  private val albumArtView: ImageView
  private val textColumn: LinearLayout
  private val badgeView: TextView
  private val primaryTextView: TextView
  private val secondaryTextView: TextView
  private val progressBar: ProgressBar
  private val controlsRow: LinearLayout
  private val prevBtn: ImageButton
  private val playPauseBtn: ImageButton
  private val nextBtn: ImageButton
  private val lockBtn: ImageButton
  private val openBtn: ImageButton
  private val hideBtn: ImageButton

  private val cardDrawable = GradientDrawable()
  private val badgeDrawable = GradientDrawable()
  private val progressBgDrawable = GradientDrawable()
  private val progressFillDrawable = GradientDrawable()

  private var controlsExpanded = false
  private var currentConfig = FloatingLyricsConfig()
  private var lastPrimaryText: String = ""
  private var lastSecondaryText: String? = null
  private var lastStyle: FloatingLyricsStyle? = null
  private var lastCornerRadiusDp: Float = -1f
  private var lastArtBitmap: Bitmap? = null

  private var downRawX = 0f
  private var downRawY = 0f
  private var lastRawX = 0f
  private var lastRawY = 0f
  private var isDragging = false

  private val collapseRunnable = Runnable {
    setControlsExpanded(false)
  }

  init {
    clipChildren = false
    clipToPadding = false

    cardContainer =
      LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        background = cardDrawable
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
              val r = if (currentConfig.style == FloatingLyricsStyle.CAPSULE) view.height / 2f else dp(8).toFloat()
              outline.setRoundRect(0, 0, view.width, view.height, r)
            }
          }
        setImageResource(R.drawable.ic_widget_lyrics_pill)
        val lp = LinearLayout.LayoutParams(dp(36), dp(36)).apply { marginEnd = dp(10) }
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
        val lp =
          LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(2)
          }
        layoutParams = lp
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
        val lp =
          LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(2)
          }
        layoutParams = lp
      }

    textColumn.addView(badgeView)
    textColumn.addView(primaryTextView)
    textColumn.addView(secondaryTextView)

    contentRow.addView(albumArtView)
    contentRow.addView(textColumn)

    progressBar =
      ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
        max = 1000
        visibility = View.GONE
        val lp =
          LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(3)).apply {
            topMargin = dp(6)
          }
        layoutParams = lp
        progressDrawable =
          android.graphics.drawable.LayerDrawable(
              arrayOf(progressBgDrawable, android.graphics.drawable.ClipDrawable(progressFillDrawable, Gravity.START, android.graphics.drawable.ClipDrawable.HORIZONTAL)),
            )
            .apply {
              setId(0, android.R.id.background)
              setId(1, android.R.id.progress)
            }
      }

    controlsRow =
      LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
        visibility = View.GONE
        val lp =
          LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(6)
          }
        layoutParams = lp
      }

    prevBtn = makeControlButton(R.drawable.skip_previous, "Previous") {
      resetCollapseTimer()
      onPrevClick()
    }
    playPauseBtn = makeControlButton(R.drawable.pause, "Play or Pause") {
      resetCollapseTimer()
      onPlayPauseClick()
    }
    nextBtn = makeControlButton(R.drawable.skip_next, "Next") {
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

    cardContainer.addView(contentRow)
    cardContainer.addView(progressBar)
    cardContainer.addView(controlsRow)

    addView(cardContainer, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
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
      layoutParams = LinearLayout.LayoutParams(dp(34), dp(34)).apply {
        marginStart = dp(2)
        marginEnd = dp(2)
      }
      setOnClickListener { onClick() }
    }

  fun setAlbumArt(bitmap: Bitmap?) {
    if (bitmap === lastArtBitmap) return
    lastArtBitmap = bitmap
    if (bitmap != null) {
      albumArtView.setImageBitmap(bitmap)
    } else {
      albumArtView.setImageResource(R.drawable.ic_widget_lyrics_pill)
    }
  }

  fun render(state: FloatingLyricsRenderState) {
    val cfg = state.config
    currentConfig = cfg
    val isMinimal = cfg.style == FloatingLyricsStyle.MINIMAL_TEXT
    val isCapsule = cfg.style == FloatingLyricsStyle.CAPSULE

    // Card background & border
    if (isMinimal && !controlsExpanded) {
      cardDrawable.setColor(Color.TRANSPARENT)
      cardDrawable.setStroke(0, Color.TRANSPARENT)
      cardContainer.setPadding(dp(8), dp(4), dp(8), dp(4))
      cardContainer.elevation = 0f
    } else {
      val effectiveAlpha =
        if (isMinimal) 200 else (cfg.bgOpacity.coerceIn(0f, 1f) * 255f).toInt()
      val bgWithAlpha = ColorUtils.setAlphaComponent(state.backgroundColor, effectiveAlpha)
      cardDrawable.setColor(bgWithAlpha)
      val radiusDp = if (isCapsule) 28f else cfg.cornerRadiusDp
      cardDrawable.cornerRadius = dpF(radiusDp)
      val strokeColor = ColorUtils.setAlphaComponent(state.textColor, if (isCapsule) 42 else 28)
      cardDrawable.setStroke(if (effectiveAlpha > 15) dp(1) else 0, strokeColor)
      val padH = if (isCapsule) dp(14) else dp(12)
      val padV = if (isCapsule) dp(7) else dp(9)
      cardContainer.setPadding(padH, padV, padH, padV)
      cardContainer.elevation = if (effectiveAlpha > 15) dpF(6f) else 0f
    }

    // Album art visibility & shape
    val showArt = cfg.showAlbumArt && !isMinimal
    albumArtView.visibility = if (showArt) View.VISIBLE else View.GONE
    if (showArt) {
      val sizeDp = if (isCapsule) 28 else 36
      val lp = albumArtView.layoutParams as LinearLayout.LayoutParams
      if (lp.width != dp(sizeDp) || lp.height != dp(sizeDp)) {
        lp.width = dp(sizeDp)
        lp.height = dp(sizeDp)
        albumArtView.layoutParams = lp
      }
      if (lastStyle != cfg.style || lastCornerRadiusDp != cfg.cornerRadiusDp) {
        albumArtView.invalidateOutline()
      }
    }
    lastStyle = cfg.style
    lastCornerRadiusDp = cfg.cornerRadiusDp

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
    primaryTextView.gravity = gravity
    primaryTextView.textAlignment = textAlignment
    secondaryTextView.gravity = gravity
    secondaryTextView.textAlignment = textAlignment

    // Text size & shadow
    val effectiveSp = if (isCapsule) (cfg.textSizeSp - 1.5f).coerceAtLeast(11f) else cfg.textSizeSp
    primaryTextView.setTextSize(TypedValue.COMPLEX_UNIT_SP, effectiveSp)
    primaryTextView.maxLines = if (isCapsule) 1 else 2
    secondaryTextView.setTextSize(
      TypedValue.COMPLEX_UNIT_SP,
      (effectiveSp - 2.5f).coerceAtLeast(10f),
    )
    secondaryTextView.maxLines = if (isCapsule) 1 else 2

    if (cfg.textShadow || isMinimal) {
      val shadowColor = if (ColorUtils.calculateLuminance(state.textColor) > 0.4) 0xCC000000.toInt() else 0xAAFFFFFF.toInt()
      val radius = if (isMinimal) dpF(5f) else dpF(2.5f)
      primaryTextView.setShadowLayer(radius, 0f, dpF(1f), shadowColor)
      secondaryTextView.setShadowLayer(radius * 0.8f, 0f, dpF(1f), shadowColor)
    } else {
      primaryTextView.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
      secondaryTextView.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
    }

    // Badge
    val badge = state.content.badgeText?.takeIf(String::isNotBlank)
    if (badge != null) {
      badgeView.text = badge
      badgeView.setTextColor(state.accentColor)
      badgeDrawable.cornerRadius = dpF(8f)
      badgeDrawable.setColor(ColorUtils.setAlphaComponent(state.accentColor, 38))
      badgeDrawable.setStroke(dp(1), ColorUtils.setAlphaComponent(state.accentColor, 85))
      badgeView.visibility = View.VISIBLE
    } else {
      badgeView.visibility = View.GONE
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

    // Progress bar (Shadowing clip / speak countdown)
    val frac = state.content.progressFraction
    if (frac != null) {
      progressBgDrawable.cornerRadius = dpF(2f)
      progressBgDrawable.setColor(ColorUtils.setAlphaComponent(state.textColor, 48))
      progressFillDrawable.cornerRadius = dpF(2f)
      progressFillDrawable.setColor(state.accentColor)
      progressBar.progress = (frac.coerceIn(0f, 1f) * 1000f).toInt()
      progressBar.visibility = View.VISIBLE
    } else {
      progressBar.visibility = View.GONE
    }

    // Controls icons tint & play/pause icon
    playPauseBtn.setImageResource(if (state.isPlaying) R.drawable.pause else R.drawable.play)
    lockBtn.setImageResource(if (cfg.locked) R.drawable.lock_open else R.drawable.lock)
    listOf(prevBtn, playPauseBtn, nextBtn, lockBtn, openBtn, hideBtn).forEach { btn ->
      btn.setColorFilter(state.textColor)
    }

    if (cfg.locked && controlsExpanded) {
      setControlsExpanded(false)
    }
  }

  private fun setControlsExpanded(expanded: Boolean) {
    controlsExpanded = expanded
    controlsRow.visibility = if (expanded) View.VISIBLE else View.GONE
    mainHandler.removeCallbacks(collapseRunnable)
    if (expanded) {
      mainHandler.postDelayed(collapseRunnable, 4_500L)
    }
  }

  private fun resetCollapseTimer() {
    mainHandler.removeCallbacks(collapseRunnable)
    if (controlsExpanded) {
      mainHandler.postDelayed(collapseRunnable, 4_500L)
    }
  }

  override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
    if (currentConfig.locked) return false
    when (ev.actionMasked) {
      MotionEvent.ACTION_DOWN -> {
        downRawX = ev.rawX
        downRawY = ev.rawY
        lastRawX = ev.rawX
        lastRawY = ev.rawY
        isDragging = false
      }
      MotionEvent.ACTION_MOVE -> {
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
        downRawX = event.rawX
        downRawY = event.rawY
        lastRawX = event.rawX
        lastRawY = event.rawY
        isDragging = false
        return true
      }
      MotionEvent.ACTION_MOVE -> {
        val dx = event.rawX - lastRawX
        val dy = event.rawY - lastRawY
        if (!isDragging && (abs(event.rawX - downRawX) > touchSlop || abs(event.rawY - downRawY) > touchSlop)) {
          isDragging = true
        }
        if (isDragging) {
          onDragDelta(dx, dy)
        }
        lastRawX = event.rawX
        lastRawY = event.rawY
        return true
      }
      MotionEvent.ACTION_UP -> {
        if (isDragging) {
          onDragEnd()
        } else if (currentConfig.showControlsOnTap) {
          setControlsExpanded(!controlsExpanded)
        }
        isDragging = false
        return true
      }
      MotionEvent.ACTION_CANCEL -> {
        if (isDragging) onDragEnd()
        isDragging = false
        return true
      }
    }
    return super.onTouchEvent(event)
  }

  override fun onDetachedFromWindow() {
    mainHandler.removeCallbacks(collapseRunnable)
    super.onDetachedFromWindow()
  }

  private fun dp(value: Int): Int = (value * density).toInt()
  private fun dpF(value: Float): Float = value * density
}
