package com.music.bitchord.ui.player

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import com.music.bitchord.R
import com.music.bitchord.ui.replay.Fonts
import com.music.bitchord.ui.replay.ellipsised
import com.music.bitchord.ui.replay.loadBitmap
import com.music.bitchord.ui.replay.paletteOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

internal enum class LyricsCardThemeMode(val label: String) {
    ALBUM_GRADIENT("Album Gradient"),
    APP_THEME("App Theme"),
    VINYL_DARK("Midnight"),
    PAPER_CREAM("Warm Paper"),
    NEON_MESH("Neon Mesh"),
    CUSTOM_COLOR("Custom Tint"),
}

internal enum class LyricsCardFontStyle(val label: String) {
    SANS("Modern"),
    SERIF("Serif"),
    MONO("Typewriter"),
    BOLD_CAPS("Poster"),
}

internal enum class LyricsCardAlign(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right"),
}

internal enum class LyricsCardAspect(val label: String, val widthPx: Int, val heightPx: Int) {
    PORTRAIT("3:4 Card", 1080, 1440),
    SQUARE("1:1 Square", 1080, 1080),
    STORY("9:16 Story", 1080, 1920),
}

internal data class CustomTextElement(
    val id: String,
    val text: String,
    val xFrac: Float = 0.5f,
    val yFrac: Float = 0.72f,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
    val colorArgb: Int? = null,
    val pillBg: Boolean = true,
)

internal data class StickerElement(
    val id: String,
    val content: String,
    val isBadgeStamp: Boolean = false,
    val xFrac: Float = 0.78f,
    val yFrac: Float = 0.16f,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
    val accentArgb: Int? = null,
)

internal data class LyricsCardCustomization(
    val themeMode: LyricsCardThemeMode = LyricsCardThemeMode.ALBUM_GRADIENT,
    val customBgArgb: Int = 0xFF282040.toInt(),
    val coverShapeName: String = "Squircle",
    val aspect: LyricsCardAspect = LyricsCardAspect.PORTRAIT,
    val showHeader: Boolean = true,
    val showArtwork: Boolean = true,
    val showFooterBrand: Boolean = true,
    val headerX: Float = 0.08f,
    val headerY: Float = 0.06f,
    val headerScale: Float = 1.0f,
    val lyricX: Float = 0.08f,
    val lyricY: Float = 0.24f,
    val lyricScale: Float = 1.0f,
    val lyricAlign: LyricsCardAlign = LyricsCardAlign.LEFT,
    val fontStyle: LyricsCardFontStyle = LyricsCardFontStyle.SANS,
    val quoteMarks: Boolean = false,
    val lyricPillBg: Boolean = false,
    val lyricTextColorArgb: Int? = null,
    val customTexts: List<CustomTextElement> = emptyList(),
    val stickers: List<StickerElement> = emptyList(),
)

internal data class LyricsCardPaletteColors(
    val startArgb: Int,
    val endArgb: Int,
    val glowArgb: Int,
    val inkArgb: Int,
    val subInkArgb: Int,
    val lightSurface: Boolean,
)

internal data class LyricsCardRenderResult(
    val bitmap: Bitmap,
    val topHexColor: String,
    val bottomHexColor: String,
)

internal suspend fun resolveLyricsCardPalette(
    context: Context,
    artworkUrl: String?,
    custom: LyricsCardCustomization,
    playerPrimaryArgb: Int,
    playerSecondaryArgb: Int,
    playerSurfaceArgb: Int,
): LyricsCardPaletteColors = withContext(Dispatchers.Default) {
    val cover = artworkUrl?.let { loadBitmap(context, it) }
    computePaletteColors(cover, custom, playerPrimaryArgb, playerSecondaryArgb, playerSurfaceArgb)
}

private fun computePaletteColors(
    cover: Bitmap?,
    custom: LyricsCardCustomization,
    playerPrimaryArgb: Int,
    playerSecondaryArgb: Int,
    playerSurfaceArgb: Int,
): LyricsCardPaletteColors {
    val extracted = paletteOf(cover)
    val albumLead = vibrantColor(extracted.getOrElse(0) { playerPrimaryArgb })
    val albumAccent = vibrantColor(extracted.getOrElse(1) { albumLead })
    val appPrimary = vibrantColor(playerPrimaryArgb)
    val appSecondary = vibrantColor(playerSecondaryArgb)
    val appIsDark = ColorUtils.calculateLuminance(playerSurfaceArgb) < 0.45

    val startColor: Int
    val endColor: Int
    val glowColor: Int
    when (custom.themeMode) {
        LyricsCardThemeMode.ALBUM_GRADIENT -> {
            startColor = albumLead
            endColor = darkenOrShift(blendColors(albumLead, albumAccent, 0.55f), 0.76f)
            glowColor = extracted.getOrElse(3) { albumAccent }
        }
        LyricsCardThemeMode.APP_THEME -> {
            startColor = if (appIsDark) {
                blendColors(playerSurfaceArgb, appPrimary, 0.24f)
            } else {
                blendColors(0xFFF6F5FA.toInt(), appPrimary, 0.18f)
            }
            endColor = if (appIsDark) {
                blendColors(playerSurfaceArgb, appSecondary, 0.34f)
            } else {
                blendColors(0xFFEDEBF4.toInt(), appSecondary, 0.24f)
            }
            glowColor = appPrimary
        }
        LyricsCardThemeMode.VINYL_DARK -> {
            startColor = 0xFF14141A.toInt()
            endColor = 0xFF0A0A0F.toInt()
            glowColor = albumLead
        }
        LyricsCardThemeMode.PAPER_CREAM -> {
            startColor = 0xFFF7F2E8.toInt()
            endColor = 0xFFEAE1CF.toInt()
            glowColor = blendColors(albumLead, 0xFFD9B896.toInt(), 0.5f)
        }
        LyricsCardThemeMode.NEON_MESH -> {
            startColor = blendColors(0xFF181136.toInt(), albumLead, 0.45f)
            endColor = blendColors(0xFF0B1F3A.toInt(), appSecondary, 0.45f)
            glowColor = 0xFFE879F9.toInt()
        }
        LyricsCardThemeMode.CUSTOM_COLOR -> {
            startColor = custom.customBgArgb
            endColor = darkenOrShift(custom.customBgArgb, 0.72f)
            glowColor = ColorUtils.blendARGB(custom.customBgArgb, Color.WHITE, 0.28f)
        }
    }

    val midLum = ColorUtils.calculateLuminance(blendColors(startColor, endColor, 0.5f))
    val isLight = midLum > 0.50
    val autoInk = if (isLight) 0xFF141418.toInt() else Color.WHITE
    return LyricsCardPaletteColors(
        startArgb = startColor,
        endArgb = endColor,
        glowArgb = glowColor,
        inkArgb = custom.lyricTextColorArgb ?: autoInk,
        subInkArgb = ColorUtils.setAlphaComponent(custom.lyricTextColorArgb ?: autoInk, 200),
        lightSurface = isLight,
    )
}

/**
 * Renders the customizable Hush Lyrics Card Studio composition into a crisp PNG-ready [Bitmap]
 * matching the live Studio coordinates and elements 1:1.
 */
internal suspend fun renderLyricsShareCardWithColors(
    context: Context,
    card: LyricsShareRequest,
    story: Boolean = false,
    custom: LyricsCardCustomization = LyricsCardCustomization(),
    playerPrimaryArgb: Int = 0xFF0077C8.toInt(),
    playerSecondaryArgb: Int = 0xFF5A48D8.toInt(),
    playerSurfaceArgb: Int = 0xFF191B24.toInt(),
): LyricsCardRenderResult = withContext(Dispatchers.Default) {
    val type = Fonts(context)
    val cover = card.artworkUrl?.let { loadBitmap(context, it) }
    val palette = computePaletteColors(cover, custom, playerPrimaryArgb, playerSecondaryArgb, playerSurfaceArgb)

    val outW = if (story) STORY_H.let { CARD_W } else custom.aspect.widthPx
    val outH = if (story) STORY_H else custom.aspect.heightPx
    val cardRect = if (story && custom.aspect != LyricsCardAspect.STORY) {
        val inset = STORY_CARD_INSET
        val cardW = outW - inset * 2f
        val cardH = (cardW * (custom.aspect.heightPx.toFloat() / custom.aspect.widthPx.toFloat()))
            .coerceAtMost(outH - STORY_CARD_TOP_MIN * 1.4f)
        val top = (outH - cardH) / 2f
        RectF(inset, top, inset + cardW, top + cardH)
    } else {
        RectF(0f, 0f, outW.toFloat(), outH.toFloat())
    }

    val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    if (story && custom.aspect != LyricsCardAspect.STORY) {
        val storyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, outW.toFloat(), outH.toFloat(),
                intArrayOf(darkenOrShift(palette.startArgb, 0.88f), palette.endArgb, darkenOrShift(palette.endArgb, 0.72f)),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, outW.toFloat(), outH.toFloat(), storyPaint)
        val storyGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                outW * 0.25f, outH * 0.24f, outW * 0.85f,
                intArrayOf(ColorUtils.setAlphaComponent(palette.glowArgb, 118), ColorUtils.setAlphaComponent(palette.glowArgb, 0)),
                floatArrayOf(0f, 1f), Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, outW.toFloat(), outH.toFloat(), storyGlow)
    }

    val squirclePath = continuousRoundRectPath(cardRect, radius = 64f)
    if (story && custom.aspect != LyricsCardAspect.STORY) {
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x48000000
            setShadowLayer(44f, 0f, 22f, 0x66000000)
        }
        canvas.drawPath(squirclePath, shadowPaint)
    }

    canvas.save()
    canvas.clipPath(squirclePath)

    // Background surface
    val surfacePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            cardRect.left, cardRect.top, cardRect.right, cardRect.bottom,
            intArrayOf(palette.startArgb, palette.endArgb),
            floatArrayOf(0f, 1f), Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(cardRect, surfacePaint)

    val bloomPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            cardRect.right - cardRect.width() * 0.16f,
            cardRect.top + cardRect.height() * 0.20f,
            cardRect.width() * 0.76f,
            intArrayOf(ColorUtils.setAlphaComponent(palette.glowArgb, 96), ColorUtils.setAlphaComponent(palette.glowArgb, 0)),
            floatArrayOf(0f, 1f), Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(cardRect, bloomPaint)

    val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = ColorUtils.setAlphaComponent(palette.inkArgb, 36)
    }
    canvas.drawPath(squirclePath, rimPaint)

    val cw = cardRect.width()
    val ch = cardRect.height()

    // 1. Free-positioned Track Header (Artwork + Song Title + Artist)
    if (custom.showHeader) {
        val hs = custom.headerScale.coerceIn(0.6f, 1.6f)
        val hx = cardRect.left + cw * custom.headerX.coerceIn(0.02f, 0.85f)
        val hy = cardRect.top + ch * custom.headerY.coerceIn(0.02f, 0.88f)
        val coverPx = SMALL_COVER_SIZE * hs
        var textStartX = hx
        if (custom.showArtwork) {
            val coverRect = RectF(hx, hy, hx + coverPx, hy + coverPx)
            drawShapedCover(canvas, cover, coverRect, custom.coverShapeName, palette.inkArgb)
            textStartX = coverRect.right + 22f * hs
        }
        val metaRoom = (cardRect.right - cw * 0.06f - textStartX).coerceAtLeast(120f)
        val titlePaint = type.body(34f * hs, palette.inkArgb, bold = true)
        val artistPaint = type.body(26f * hs, palette.subInkArgb, bold = false)
        canvas.drawText(ellipsised(card.song.title, titlePaint, metaRoom), textStartX, hy + 44f * hs, titlePaint)
        canvas.drawText(ellipsised(card.song.artist, artistPaint, metaRoom), textStartX, hy + 82f * hs, artistPaint)
    }

    // 2. Free-positioned, Styled & Aligned Lyrics Block
    val rawLines = card.lines.ifEmpty {
        listOf(LyricsShareLine(text = card.song.title, subText = card.song.artist))
    }
    val safeLines = if (custom.quoteMarks) {
        rawLines.mapIndexed { idx, line ->
            when {
                line.isGap -> line
                idx == 0 && rawLines.size == 1 -> line.copy(text = "“${line.text}”")
                idx == 0 -> line.copy(text = "“${line.text}")
                idx == rawLines.lastIndex -> line.copy(text = "${line.text}”")
                else -> line
            }
        }
    } else rawLines

    val lx = cardRect.left + cw * custom.lyricX.coerceIn(0.03f, 0.88f)
    val ly = cardRect.top + ch * custom.lyricY.coerceIn(0.04f, 0.88f)
    val availWidth = when (custom.lyricAlign) {
        LyricsCardAlign.LEFT -> (cardRect.right - cw * 0.06f - lx).coerceAtLeast(cw * 0.45f)
        LyricsCardAlign.CENTER -> cw * 0.84f
        LyricsCardAlign.RIGHT -> (lx - (cardRect.left + cw * 0.06f)).takeIf { it > cw * 0.45f } ?: (cw * 0.84f)
    }
    val baseFontSize = (46f * custom.lyricScale).coerceIn(24f, 84f)
    val primaryPaint = styledPaintForFont(type, custom.fontStyle, baseFontSize, palette.inkArgb, isSub = false)
    val subSize = (baseFontSize * SUB_RATIO).coerceAtLeast(22f)
    val secondaryPaint = styledPaintForFont(type, custom.fontStyle, subSize, palette.subInkArgb, isSub = true)
    val gapPaint = type.body(baseFontSize * 0.65f, ColorUtils.setAlphaComponent(palette.inkArgb, 132))

    val plan = buildStyledPlan(
        lines = safeLines,
        primary = primaryPaint,
        secondary = secondaryPaint,
        gapPaint = gapPaint,
        primarySize = baseFontSize,
        subSize = subSize,
        width = availWidth,
    )

    if (custom.lyricPillBg) {
        val blockLeft = when (custom.lyricAlign) {
            LyricsCardAlign.LEFT -> lx - 24f
            LyricsCardAlign.CENTER -> (cardRect.left + cw * custom.lyricX) - availWidth / 2f
            LyricsCardAlign.RIGHT -> lx - availWidth - 24f
        }.coerceAtLeast(cardRect.left + 20f)
        val blockRight = (blockLeft + availWidth + 48f).coerceAtMost(cardRect.right - 20f)
        val blockRect = RectF(blockLeft, ly - 22f, blockRight, ly + plan.content + 26f)
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (palette.lightSurface) 0x22000000 else 0x2AFFFFFF
        }
        canvas.drawPath(continuousRoundRectPath(blockRect, 36f), pillPaint)
    }

    var drawY = ly
    for (row in plan.rows) {
        val baseline = drawY + row.gapBefore - row.paint.ascent() +
            if (row.isGap) row.paint.textSize * GAP_MARKER_OFFSET else 0f
        val lineW = row.paint.measureText(row.text)
        val drawX = when (custom.lyricAlign) {
            LyricsCardAlign.LEFT -> lx
            LyricsCardAlign.CENTER -> (cardRect.left + cw * custom.lyricX) - lineW / 2f
            LyricsCardAlign.RIGHT -> (cardRect.left + cw * custom.lyricX) - lineW
        }
        canvas.drawText(row.text, drawX, baseline, row.paint)
        drawY += row.gapBefore + row.height
    }

    // 3. Freeform Custom Text Notes
    custom.customTexts.forEach { item ->
        val cx = cardRect.left + cw * item.xFrac.coerceIn(0.05f, 0.95f)
        val cy = cardRect.top + ch * item.yFrac.coerceIn(0.05f, 0.95f)
        val ts = 34f * item.scale.coerceIn(0.6f, 2.2f)
        val textColor = item.colorArgb ?: palette.inkArgb
        val tPaint = styledPaintForFont(type, custom.fontStyle, ts, textColor, isSub = false)
        val tw = tPaint.measureText(item.text)
        val th = tPaint.descent() - tPaint.ascent()
        canvas.save()
        canvas.rotate(item.rotationDeg, cx, cy)
        if (item.pillBg) {
            val padX = 22f * item.scale
            val padY = 14f * item.scale
            val bgRect = RectF(cx - tw / 2f - padX, cy - th / 2f - padY, cx + tw / 2f + padX, cy + th / 2f + padY)
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (palette.lightSurface) 0xCCFFFFFF.toInt() else 0xB8141418.toInt()
            }
            canvas.drawRoundRect(bgRect, bgRect.height() / 2f, bgRect.height() / 2f, pillPaint)
        }
        val baseline = cy - (tPaint.ascent() + tPaint.descent()) / 2f
        canvas.drawText(item.text, cx - tw / 2f, baseline, tPaint)
        canvas.restore()
    }

    // 4. Draggable Stickers & Stamp Badges
    custom.stickers.forEach { st ->
        val sx = cardRect.left + cw * st.xFrac.coerceIn(0.05f, 0.95f)
        val sy = cardRect.top + ch * st.yFrac.coerceIn(0.05f, 0.95f)
        canvas.save()
        canvas.rotate(st.rotationDeg, sx, sy)
        if (st.isBadgeStamp) {
            val stampPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 24f * st.scale.coerceIn(0.6f, 2.2f)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                letterSpacing = 0.08f
                color = palette.inkArgb
            }
            val tw = stampPaint.measureText(st.content)
            val th = stampPaint.descent() - stampPaint.ascent()
            val padX = 22f * st.scale
            val padY = 12f * st.scale
            val pill = RectF(sx - tw / 2f - padX, sy - th / 2f - padY, sx + tw / 2f + padX, sy + th / 2f + padY)
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ColorUtils.setAlphaComponent(st.accentArgb ?: palette.glowArgb, 210)
            }
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = ColorUtils.setAlphaComponent(Color.WHITE, 140)
            }
            canvas.drawRoundRect(pill, pill.height() / 2f, pill.height() / 2f, fill)
            canvas.drawRoundRect(pill, pill.height() / 2f, pill.height() / 2f, stroke)
            stampPaint.color = Color.WHITE
            canvas.drawText(st.content, sx - tw / 2f, sy - (stampPaint.ascent() + stampPaint.descent()) / 2f, stampPaint)
        } else {
            val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 86f * st.scale.coerceIn(0.5f, 2.4f)
                textAlign = Paint.Align.CENTER
            }
            val baseline = sy - (emojiPaint.ascent() + emojiPaint.descent()) / 2f
            canvas.drawText(st.content, sx, baseline, emojiPaint)
        }
        canvas.restore()
    }

    // 5. Optional Hush Watermark Footer
    if (custom.showFooterBrand) {
        val footerX = cardRect.left + cw * 0.07f
        val footerBottom = cardRect.bottom - cw * 0.055f
        val logoTop = footerBottom - BRAND_LOGO_SIZE
        val logo = runCatching {
            ResourcesCompat.getDrawable(context.resources, R.drawable.ic_hush_transparent_logo, null)
        }.getOrNull()
        if (logo != null) {
            logo.mutate().setTint(palette.inkArgb)
            logo.setBounds(
                footerX.toInt(),
                logoTop.toInt(),
                (footerX + BRAND_LOGO_SIZE).toInt(),
                (logoTop + BRAND_LOGO_SIZE).toInt(),
            )
            logo.draw(canvas)
        }
        val brandPaint = type.body(30f, ColorUtils.setAlphaComponent(palette.inkArgb, 232), bold = true)
        canvas.drawText(BRAND, footerX + BRAND_LOGO_SIZE + 14f, logoTop + BRAND_LOGO_SIZE * 0.74f, brandPaint)
    }

    canvas.restore()

    LyricsCardRenderResult(
        bitmap = bitmap,
        topHexColor = toHexColor(palette.startArgb),
        bottomHexColor = toHexColor(palette.endArgb),
    )
}

private fun styledPaintForFont(
    type: Fonts,
    style: LyricsCardFontStyle,
    size: Float,
    colorArgb: Int,
    isSub: Boolean,
): Paint {
    val base = if (isSub) type.body(size, colorArgb, bold = false) else type.heading(size, colorArgb)
    return base.apply {
        typeface = when (style) {
            LyricsCardFontStyle.SANS -> Typeface.create(Typeface.SANS_SERIF, if (isSub) Typeface.NORMAL else Typeface.BOLD)
            LyricsCardFontStyle.SERIF -> Typeface.create(Typeface.SERIF, if (isSub) Typeface.ITALIC else Typeface.BOLD)
            LyricsCardFontStyle.MONO -> Typeface.create(Typeface.MONOSPACE, if (isSub) Typeface.NORMAL else Typeface.BOLD)
            LyricsCardFontStyle.BOLD_CAPS -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        letterSpacing = when (style) {
            LyricsCardFontStyle.BOLD_CAPS -> 0.04f
            LyricsCardFontStyle.MONO -> 0.01f
            else -> if (isSub) SUB_TRACKING else TRACKING
        }
    }
}

private fun buildStyledPlan(
    lines: List<LyricsShareLine>,
    primary: Paint,
    secondary: Paint,
    gapPaint: Paint,
    primarySize: Float,
    subSize: Float,
    width: Float,
): Plan {
    val rows = mutableListOf<Row>()
    lines.forEachIndexed { index, line ->
        if (line.isGap) {
            val mh = gapPaint.descent() - gapPaint.ascent()
            rows += Row("(...)", gapPaint, mh, 0f, isGap = true)
            return@forEachIndexed
        }
        var firstOfLine = true
        fun add(text: String, paint: Paint, height: Float) {
            val gap = when {
                rows.isEmpty() -> 0f
                firstOfLine && index > 0 -> primarySize * 0.42f
                else -> 0f
            }
            rows += Row(text, paint, height, gap)
            firstOfLine = false
        }
        wrap(line.text, primary, width).forEach { add(it, primary, primarySize * LEAD) }
        val sub = line.subText
        if (!sub.isNullOrBlank() && sub != line.text) {
            wrap(sub, secondary, width).forEach { add(it, secondary, subSize * SUB_LEAD) }
        }
    }
    return Plan(rows, -primary.ascent())
}

/**
 * Draws an Apple-style continuous corner squircle into an [android.graphics.Path]
 * matching Compose `ContinuousCornerShape(smoothing = 0.607f)`.
 */
private fun continuousRoundRectPath(
    rect: RectF,
    radius: Float,
    smoothing: Float = 0.607f,
): Path {
    val path = Path()
    val w = rect.width()
    val h = rect.height()
    val r = radius.coerceAtMost(min(w, h) / 2f)
    if (r <= 0f) {
        path.addRect(rect, Path.Direction.CW)
        return path
    }
    val l = rect.left
    val t = rect.top
    val ri = rect.right
    val b = rect.bottom

    val smoothH = (smoothing * ((w - 2 * r) / (2 * r)).coerceAtLeast(0f).coerceAtMost(1f)).coerceIn(0f, smoothing)
    val smoothV = (smoothing * ((h - 2 * r) / (2 * r)).coerceAtLeast(0f).coerceAtMost(1f)).coerceIn(0f, smoothing)
    val s = min(smoothH, smoothV).coerceAtLeast(0.25f)

    val turn = Math.toRadians(45.0 * s)
    val edge = (1f + s) * r
    val arcAlong = r - r * sin(turn).toFloat()
    val arcDepth = r * (1f - cos(turn).toFloat())
    val c = r * (tan(turn / 2.0) * cos(turn)).toFloat()
    val kb = (edge - arcAlong - c) / 3f
    val ka = 2f * kb

    fun corner(
        cx: Float,
        cy: Float,
        ix: Float,
        iy: Float,
        ox: Float,
        oy: Float,
    ) {
        val centerX = cx - ix * r + ox * r
        val centerY = cy - iy * r + oy * r
        path.lineTo(cx - ix * edge, cy - iy * edge)
        val asx = cx - ix * arcAlong + ox * arcDepth
        val asy = cy - iy * arcAlong + oy * arcDepth
        path.cubicTo(
            cx - ix * (edge - ka), cy - iy * (edge - ka),
            cx - ix * (edge - ka - kb), cy - iy * (edge - ka - kb),
            asx, asy,
        )
        val aex = cx + ox * arcAlong - ix * arcDepth
        val aey = cy + oy * arcAlong - iy * arcDepth
        val startAngle = Math.toDegrees(atan2((asy - centerY).toDouble(), (asx - centerX).toDouble())).toFloat()
        val sweep = 90f - 90f * s
        path.arcTo(RectF(centerX - r, centerY - r, centerX + r, centerY + r), startAngle, sweep, false)
        path.cubicTo(
            cx + ox * (edge - ka - kb), cy + oy * (edge - ka - kb),
            cx + ox * (edge - ka), cy + oy * (edge - ka),
            cx + ox * edge, cy + oy * edge,
        )
    }

    path.moveTo(l + edge, t)
    corner(ri, t, 1f, 0f, 0f, 1f)
    corner(ri, b, 0f, 1f, -1f, 0f)
    corner(l, b, -1f, 0f, 0f, -1f)
    corner(l, t, 0f, -1f, 1f, 0f)
    path.close()
    return path
}

private fun drawShapedCover(
    canvas: Canvas,
    cover: Bitmap?,
    rect: RectF,
    shapeName: String,
    fallbackTint: Int,
) {
    val clip = clipPathForShape(shapeName, rect)
    canvas.save()
    canvas.clipPath(clip)
    if (cover != null) {
        val srcSize = min(cover.width, cover.height)
        val sx = (cover.width - srcSize) / 2
        val sy = (cover.height - srcSize) / 2
        val srcRect = android.graphics.Rect(sx, sy, sx + srcSize, sy + srcSize)
        canvas.drawBitmap(cover, srcRect, rect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    } else {
        val fallbackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(fallbackTint, 36)
        }
        canvas.drawRect(rect, fallbackPaint)
    }
    canvas.restore()
}

private fun clipPathForShape(shapeName: String, rect: RectF): Path {
    val path = Path()
    val w = rect.width()
    val h = rect.height()
    val cx = rect.centerX()
    val cy = rect.centerY()
    val r = min(w, h) / 2f

    when (shapeName) {
        "Squircle" -> return continuousRoundRectPath(rect, w * 0.26f)
        "Rounded" -> path.addRoundRect(rect, w * 0.14f, h * 0.14f, Path.Direction.CW)
        "Circle" -> path.addOval(rect, Path.Direction.CW)
        "Pill" -> path.addRoundRect(rect, r, r, Path.Direction.CW)
        "Puffy" -> {
            val rBig = w * 0.36f
            val rSmall = w * 0.16f
            path.addRoundRect(
                rect,
                floatArrayOf(rBig, rBig, rSmall, rSmall, rBig, rBig, rSmall, rSmall),
                Path.Direction.CW,
            )
        }
        "Heart" -> {
            path.moveTo(rect.left + w * 0.5f, rect.top + h * 0.88f)
            path.cubicTo(
                rect.left + w * 0.14f, rect.top + h * 0.65f,
                rect.left + w * 0.04f, rect.top + h * 0.42f,
                rect.left + w * 0.06f, rect.top + h * 0.28f,
            )
            path.cubicTo(
                rect.left + w * 0.08f, rect.top + h * 0.12f,
                rect.left + w * 0.24f, rect.top + h * 0.07f,
                rect.left + w * 0.37f, rect.top + h * 0.12f,
            )
            path.cubicTo(
                rect.left + w * 0.44f, rect.top + h * 0.15f,
                rect.left + w * 0.48f, rect.top + h * 0.21f,
                rect.left + w * 0.50f, rect.top + h * 0.25f,
            )
            path.cubicTo(
                rect.left + w * 0.52f, rect.top + h * 0.21f,
                rect.left + w * 0.56f, rect.top + h * 0.15f,
                rect.left + w * 0.63f, rect.top + h * 0.12f,
            )
            path.cubicTo(
                rect.left + w * 0.76f, rect.top + h * 0.07f,
                rect.left + w * 0.92f, rect.top + h * 0.12f,
                rect.left + w * 0.94f, rect.top + h * 0.28f,
            )
            path.cubicTo(
                rect.left + w * 0.96f, rect.top + h * 0.42f,
                rect.left + w * 0.86f, rect.top + h * 0.65f,
                rect.left + w * 0.50f, rect.top + h * 0.88f,
            )
            path.close()
        }
        "8-Leaf Clover", "Wavy Octagon" -> addFlowerPath(path, cx, cy, r, lobes = 8, innerRatio = 0.82f)
        "Flower", "12-Lobe Scallop" -> addFlowerPath(path, cx, cy, r, lobes = 12, innerRatio = 0.85f)
        "Sunny", "Sunny Radiance" -> addFlowerPath(path, cx, cy, r, lobes = 16, innerRatio = 0.88f)
        "4-Sided Cookie", "4-Lobe Clover" -> addFlowerPath(path, cx, cy, r, lobes = 4, innerRatio = 0.76f)
        "Starburst" -> addFlowerPath(path, cx, cy, r, lobes = 6, innerRatio = 0.70f)
        "Hexagon" -> addPolygonPath(path, cx, cy, r, sides = 6)
        "Gem", "Diamond" -> addPolygonPath(path, cx, cy, r, sides = 4)
        else -> return continuousRoundRectPath(rect, w * 0.24f)
    }
    return path
}

private fun addFlowerPath(path: Path, cx: Float, cy: Float, radius: Float, lobes: Int, innerRatio: Float) {
    val steps = lobes * 14
    for (i in 0..steps) {
        val theta = (2.0 * PI * i) / steps
        val wave = 0.5f * (1f + cos(lobes * theta).toFloat())
        val rad = radius * (innerRatio + (1f - innerRatio) * wave)
        val x = cx + rad * cos(theta).toFloat()
        val y = cy + rad * sin(theta).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
}

private fun addPolygonPath(path: Path, cx: Float, cy: Float, radius: Float, sides: Int) {
    val startAngle = -PI / 2.0
    for (i in 0 until sides) {
        val theta = startAngle + (2.0 * PI * i) / sides
        val x = cx + radius * cos(theta).toFloat()
        val y = cy + radius * sin(theta).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
}

private fun toHexColor(argb: Int): String = String.format("#%06X", argb and 0x00FFFFFF)

private fun vibrantColor(color: Int): Int {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(color, hsl)
    hsl[1] = hsl[1].coerceIn(0.45f, 0.90f)
    hsl[2] = hsl[2].coerceIn(0.28f, 0.54f)
    return ColorUtils.HSLToColor(hsl)
}

private fun darkenOrShift(color: Int, factor: Float): Int {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(color, hsl)
    hsl[2] = (hsl[2] * factor).coerceIn(0.14f, 0.72f)
    return ColorUtils.HSLToColor(hsl)
}

private fun blendColors(c1: Int, c2: Int, ratio: Float): Int = ColorUtils.blendARGB(c1, c2, ratio.coerceIn(0f, 1f))

private class Row(
    val text: String,
    val paint: Paint,
    val height: Float,
    val gapBefore: Float,
    val isGap: Boolean = false,
)

private class Plan(val rows: List<Row>, val ascent: Float) {
    val content: Float
        get() = ascent + rows.fold(0f) { total, row -> total + row.gapBefore + row.height }
}

private fun fittestPlan(
    type: Fonts,
    lines: List<LyricsShareLine>,
    room: Float,
    width: Float,
    inkColor: Int,
    subInkColor: Int,
    gapColor: Int,
): Plan {
    for (size in FIT_LADDER) {
        val plan = planAt(type, lines, size, width, inkColor, subInkColor, gapColor)
        if (plan.content <= room) return plan
    }
    return planAt(type, lines, FIT_LADDER.last(), width, inkColor, subInkColor, gapColor)
}

private fun planAt(
    type: Fonts,
    lines: List<LyricsShareLine>,
    size: Float,
    width: Float,
    inkColor: Int,
    subInkColor: Int,
    gapColor: Int,
): Plan {
    val primary = type.heading(size, inkColor).apply { letterSpacing = TRACKING }
    val subSize = (size * SUB_RATIO).coerceAtLeast(SUB_FLOOR)
    val secondary = type.body(subSize, subInkColor, bold = false).apply { letterSpacing = SUB_TRACKING }

    val rows = mutableListOf<Row>()
    lines.forEachIndexed { index, line ->
        if (line.isGap) {
            val marker = type.body(size * 0.65f, gapColor)
            val markerHeight = marker.descent() - marker.ascent()
            rows += Row("(...)", marker, markerHeight, 0f, isGap = true)
            return@forEachIndexed
        }
        var firstOfLine = true
        fun add(text: String, paint: Paint, height: Float) {
            val gap = when {
                rows.isEmpty() -> 0f
                firstOfLine && index > 0 -> size * 0.42f
                else -> 0f
            }
            rows += Row(text, paint, height, gap)
            firstOfLine = false
        }
        wrap(line.text, primary, width).forEach { add(it, primary, size * LEAD) }
        val sub = line.subText
        if (!sub.isNullOrBlank() && sub != line.text) {
            wrap(sub, secondary, width).forEach { add(it, secondary, subSize * SUB_LEAD) }
        }
    }
    return Plan(rows, -primary.ascent())
}

private fun wrap(text: String, paint: Paint, width: Float): List<String> {
    val source = text.trim()
    if (source.isEmpty()) return listOf("")

    val out = mutableListOf<String>()
    var rest = source
    while (rest.isNotEmpty()) {
        val fit = paint.breakText(rest, true, width, null)
        if (fit <= 0) {
            out += rest
            break
        }
        val space = rest.lastIndexOf(' ', fit - 1)
        val take = if (space > 0 && fit < rest.length) space else fit
        if (take <= 0) {
            out += rest
            break
        }
        out += rest.substring(0, take).trimEnd()
        rest = rest.substring(take).trimStart()
    }
    return out.filter { it.isNotEmpty() }.ifEmpty { listOf("") }
}

private const val CARD_W = 1080
private const val STORY_H = 1920
private const val MAX_CARD_H = 1920f
private const val STORY_CARD_INSET = 86f
private const val STORY_CARD_TOP_MIN = 210f

private const val CARD_MARGIN = 64f
private const val SMALL_COVER_SIZE = 108f
private const val BRAND_LOGO_SIZE = 44f
private const val BRAND = "Hush Music"

private const val SUB_FLOOR = 24f
private const val GAP_MARKER_OFFSET = 0.18f

private val FIT_LADDER = floatArrayOf(72f, 64f, 56f, 50f, 44f, 38f, 34f, 30f)

private const val TRACKING = -0.65f / 34f
private const val SUB_TRACKING = -0.5f / 20f
private const val LEAD = 40f / 34f
private const val SUB_LEAD = 25f / 20f
private const val SUB_RATIO = 20f / 34f
