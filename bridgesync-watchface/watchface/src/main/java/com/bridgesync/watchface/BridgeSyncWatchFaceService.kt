package com.bridgesync.watchface

import android.content.Context
import android.graphics.*
import android.view.SurfaceHolder
import androidx.wear.watchface.*
import androidx.wear.watchface.complications.ComplicationSlotBounds
import androidx.wear.watchface.complications.DefaultComplicationDataSourcePolicy
import androidx.wear.watchface.complications.SystemDataSources
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.rendering.CanvasComplicationDrawable
import androidx.wear.watchface.complications.rendering.ComplicationDrawable
import androidx.wear.watchface.style.CurrentUserStyleRepository
import androidx.wear.watchface.style.UserStyleSchema
import androidx.wear.watchface.style.UserStyleSetting
import androidx.wear.watchface.style.WatchFaceLayer
import java.time.ZonedDateTime
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * BridgeSync Custom Watch Face
 * 
 * A modern, minimalist watch face designed for BridgeSync users.
 * Features:
 * - Clean digital/analog hybrid design
 * - 4 complication slots for BridgeSync data
 * - Customizable accent colors
 * - Ambient mode support
 * - Always-on display optimization
 */
class BridgeSyncWatchFaceService : WatchFaceService() {

    override suspend fun createWatchFace(
        surfaceHolder: SurfaceHolder,
        watchState: WatchState,
        complicationSlotsManager: ComplicationSlotsManager,
        currentUserStyleRepository: CurrentUserStyleRepository
    ): WatchFace {
        val renderer = BridgeSyncCanvasRenderer(
            context = applicationContext,
            surfaceHolder = surfaceHolder,
            watchState = watchState,
            complicationSlotsManager = complicationSlotsManager,
            currentUserStyleRepository = currentUserStyleRepository,
            canvasType = CanvasType.HARDWARE
        )

        return WatchFace(
            watchFaceType = WatchFaceType.ANALOG,
            renderer = renderer
        )
    }

    override fun createUserStyleSchema(): UserStyleSchema {
        return UserStyleSchema(
            listOf(
                // Accent color option
                UserStyleSetting.ListUserStyleSetting(
                    UserStyleSetting.Id(COLOR_STYLE_SETTING),
                    applicationContext.resources,
                    R.string.style_color,
                    R.string.style_color,
                    null,
                    listOf(
                        UserStyleSetting.ListUserStyleSetting.ListOption(
                            UserStyleSetting.Option.Id(COLOR_CYAN),
                            applicationContext.resources,
                            R.string.style_color_cyan,
                            R.string.style_color_cyan,
                            null
                        ),
                        UserStyleSetting.ListUserStyleSetting.ListOption(
                            UserStyleSetting.Option.Id(COLOR_BLUE),
                            applicationContext.resources,
                            R.string.style_color_blue,
                            R.string.style_color_blue,
                            null
                        ),
                        UserStyleSetting.ListUserStyleSetting.ListOption(
                            UserStyleSetting.Option.Id(COLOR_GREEN),
                            applicationContext.resources,
                            R.string.style_color_green,
                            R.string.style_color_green,
                            null
                        ),
                        UserStyleSetting.ListUserStyleSetting.ListOption(
                            UserStyleSetting.Option.Id(COLOR_ORANGE),
                            applicationContext.resources,
                            R.string.style_color_orange,
                            R.string.style_color_orange,
                            null
                        ),
                        UserStyleSetting.ListUserStyleSetting.ListOption(
                            UserStyleSetting.Option.Id(COLOR_PINK),
                            applicationContext.resources,
                            R.string.style_color_pink,
                            R.string.style_color_pink,
                            null
                        )
                    ),
                    listOf(WatchFaceLayer.BASE, WatchFaceLayer.COMPLICATIONS)
                )
            )
        )
    }

    override fun createComplicationSlotsManager(
        currentUserStyleRepository: CurrentUserStyleRepository
    ): ComplicationSlotsManager {
        val defaultCanvasComplicationFactory = CanvasComplicationFactory { watchState, invalidateCallback ->
            CanvasComplicationDrawable(
                ComplicationDrawable.getDrawable(applicationContext, R.drawable.complication_drawable)!!,
                watchState,
                invalidateCallback
            )
        }

        // Top complication (12 o'clock position) - ideal for connection status
        val topComplication = ComplicationSlot.createRoundRectComplicationSlotBuilder(
            id = COMPLICATION_TOP_ID,
            canvasComplicationFactory = defaultCanvasComplicationFactory,
            supportedTypes = listOf(
                ComplicationType.SHORT_TEXT,
                ComplicationType.MONOCHROMATIC_IMAGE,
                ComplicationType.SMALL_IMAGE,
                ComplicationType.RANGED_VALUE
            ),
            defaultDataSourcePolicy = DefaultComplicationDataSourcePolicy(
                SystemDataSources.DATA_SOURCE_DATE,
                ComplicationType.SHORT_TEXT
            ),
            bounds = ComplicationSlotBounds(
                RectF(0.35f, 0.1f, 0.65f, 0.3f)
            )
        ).build()

        // Left complication (9 o'clock position) - ideal for heart rate
        val leftComplication = ComplicationSlot.createRoundRectComplicationSlotBuilder(
            id = COMPLICATION_LEFT_ID,
            canvasComplicationFactory = defaultCanvasComplicationFactory,
            supportedTypes = listOf(
                ComplicationType.SHORT_TEXT,
                ComplicationType.MONOCHROMATIC_IMAGE,
                ComplicationType.SMALL_IMAGE,
                ComplicationType.RANGED_VALUE
            ),
            defaultDataSourcePolicy = DefaultComplicationDataSourcePolicy(
                SystemDataSources.DATA_SOURCE_WATCH_BATTERY,
                ComplicationType.SHORT_TEXT
            ),
            bounds = ComplicationSlotBounds(
                RectF(0.05f, 0.4f, 0.3f, 0.6f)
            )
        ).build()

        // Right complication (3 o'clock position) - ideal for steps
        val rightComplication = ComplicationSlot.createRoundRectComplicationSlotBuilder(
            id = COMPLICATION_RIGHT_ID,
            canvasComplicationFactory = defaultCanvasComplicationFactory,
            supportedTypes = listOf(
                ComplicationType.SHORT_TEXT,
                ComplicationType.MONOCHROMATIC_IMAGE,
                ComplicationType.SMALL_IMAGE,
                ComplicationType.RANGED_VALUE
            ),
            defaultDataSourcePolicy = DefaultComplicationDataSourcePolicy(
                SystemDataSources.DATA_SOURCE_STEP_COUNT,
                ComplicationType.SHORT_TEXT
            ),
            bounds = ComplicationSlotBounds(
                RectF(0.7f, 0.4f, 0.95f, 0.6f)
            )
        ).build()

        // Bottom complication (6 o'clock position) - ideal for additional data
        val bottomComplication = ComplicationSlot.createRoundRectComplicationSlotBuilder(
            id = COMPLICATION_BOTTOM_ID,
            canvasComplicationFactory = defaultCanvasComplicationFactory,
            supportedTypes = listOf(
                ComplicationType.SHORT_TEXT,
                ComplicationType.LONG_TEXT,
                ComplicationType.MONOCHROMATIC_IMAGE,
                ComplicationType.SMALL_IMAGE,
                ComplicationType.RANGED_VALUE
            ),
            defaultDataSourcePolicy = DefaultComplicationDataSourcePolicy(
                SystemDataSources.DATA_SOURCE_HEART_RATE,
                ComplicationType.SHORT_TEXT
            ),
            bounds = ComplicationSlotBounds(
                RectF(0.35f, 0.7f, 0.65f, 0.9f)
            )
        ).build()

        return ComplicationSlotsManager(
            listOf(topComplication, leftComplication, rightComplication, bottomComplication),
            currentUserStyleRepository
        )
    }

    companion object {
        const val COLOR_STYLE_SETTING = "color_style_setting"
        const val COLOR_CYAN = "color_cyan"
        const val COLOR_BLUE = "color_blue"
        const val COLOR_GREEN = "color_green"
        const val COLOR_ORANGE = "color_orange"
        const val COLOR_PINK = "color_pink"

        const val COMPLICATION_TOP_ID = 100
        const val COMPLICATION_LEFT_ID = 101
        const val COMPLICATION_RIGHT_ID = 102
        const val COMPLICATION_BOTTOM_ID = 103
    }
}

/**
 * Canvas Renderer for BridgeSync Watch Face
 */
private class BridgeSyncCanvasRenderer(
    private val context: Context,
    surfaceHolder: SurfaceHolder,
    watchState: WatchState,
    private val complicationSlotsManager: ComplicationSlotsManager,
    currentUserStyleRepository: CurrentUserStyleRepository,
    canvasType: Int
) : Renderer.CanvasRenderer2<BridgeSyncCanvasRenderer.BridgeSyncSharedAssets>(
    surfaceHolder = surfaceHolder,
    currentUserStyleRepository = currentUserStyleRepository,
    watchState = watchState,
    canvasType = canvasType,
    interactiveDrawModeUpdateDelayMillis = 16L, // ~60fps
    clearWithBackgroundTintBeforeRenderingHighlightLayer = false
) {

    class BridgeSyncSharedAssets : SharedAssets {
        override fun onDestroy() {}
    }

    // Colors
    private var accentColor = Color.parseColor("#4FC3F7") // Default cyan
    private val backgroundColor = Color.parseColor("#1A1A2E")
    private val backgroundColorAmbient = Color.BLACK
    private val hourHandColor = Color.WHITE
    private val minuteHandColor = Color.WHITE
    private val secondHandColor get() = accentColor
    private val tickColor = Color.parseColor("#333344")

    // Paints
    private val backgroundPaint = Paint().apply {
        color = backgroundColor
        isAntiAlias = true
    }

    private val outerRingPaint = Paint().apply {
        color = accentColor
        style = Paint.Style.STROKE
        strokeWidth = 4f
        isAntiAlias = true
    }

    private val hourHandPaint = Paint().apply {
        color = hourHandColor
        strokeWidth = 8f
        strokeCap = Paint.Cap.ROUND
        isAntiAlias = true
        style = Paint.Style.STROKE
    }

    private val minuteHandPaint = Paint().apply {
        color = minuteHandColor
        strokeWidth = 5f
        strokeCap = Paint.Cap.ROUND
        isAntiAlias = true
        style = Paint.Style.STROKE
    }

    private val secondHandPaint = Paint().apply {
        color = secondHandColor
        strokeWidth = 2f
        strokeCap = Paint.Cap.ROUND
        isAntiAlias = true
        style = Paint.Style.STROKE
    }

    private val centerDotPaint = Paint().apply {
        color = accentColor
        isAntiAlias = true
    }

    private val tickPaint = Paint().apply {
        color = tickColor
        strokeWidth = 2f
        strokeCap = Paint.Cap.ROUND
        isAntiAlias = true
        style = Paint.Style.STROKE
    }

    private val majorTickPaint = Paint().apply {
        color = Color.WHITE
        strokeWidth = 3f
        strokeCap = Paint.Cap.ROUND
        isAntiAlias = true
        style = Paint.Style.STROKE
    }

    private val digitalTimePaint = Paint().apply {
        color = Color.WHITE
        textSize = 48f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        isAntiAlias = true
    }

    private val datePaint = Paint().apply {
        color = Color.parseColor("#888888")
        textSize = 24f
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
    }

    init {
        // Listen for style changes
        currentUserStyleRepository.addUserStyleChangeListener { userStyle ->
            userStyle[UserStyleSetting.Id(BridgeSyncWatchFaceService.COLOR_STYLE_SETTING)]?.let { option ->
                accentColor = when (option.id.value.toString()) {
                    BridgeSyncWatchFaceService.COLOR_CYAN -> Color.parseColor("#4FC3F7")
                    BridgeSyncWatchFaceService.COLOR_BLUE -> Color.parseColor("#2196F3")
                    BridgeSyncWatchFaceService.COLOR_GREEN -> Color.parseColor("#4CAF50")
                    BridgeSyncWatchFaceService.COLOR_ORANGE -> Color.parseColor("#FF9800")
                    BridgeSyncWatchFaceService.COLOR_PINK -> Color.parseColor("#E91E63")
                    else -> Color.parseColor("#4FC3F7")
                }
                updateColors()
            }
        }
    }

    private fun updateColors() {
        outerRingPaint.color = accentColor
        secondHandPaint.color = accentColor
        centerDotPaint.color = accentColor
    }

    override suspend fun createSharedAssets(): BridgeSyncSharedAssets {
        return BridgeSyncSharedAssets()
    }

    override fun renderHighlightLayer(
        canvas: Canvas,
        bounds: Rect,
        zonedDateTime: ZonedDateTime,
        sharedAssets: BridgeSyncSharedAssets
    ) {
        canvas.drawColor(renderParameters.highlightLayer!!.backgroundTint)

        for ((_, complicationSlot) in complicationSlotsManager.complicationSlots) {
            if (complicationSlot.enabled) {
                complicationSlot.renderHighlightLayer(canvas, zonedDateTime, renderParameters)
            }
        }
    }

    override fun render(
        canvas: Canvas,
        bounds: Rect,
        zonedDateTime: ZonedDateTime,
        sharedAssets: BridgeSyncSharedAssets
    ) {
        val centerX = bounds.exactCenterX()
        val centerY = bounds.exactCenterY()
        val radius = min(bounds.width(), bounds.height()) / 2f

        val isAmbient = renderParameters.drawMode == DrawMode.AMBIENT

        // Draw background
        backgroundPaint.color = if (isAmbient) backgroundColorAmbient else backgroundColor
        canvas.drawCircle(centerX, centerY, radius, backgroundPaint)

        // Draw outer ring (not in ambient to save battery)
        if (!isAmbient) {
            canvas.drawCircle(centerX, centerY, radius - 6f, outerRingPaint)
        }

        // Draw tick marks
        drawTickMarks(canvas, centerX, centerY, radius, isAmbient)

        // Draw complications
        for ((_, complicationSlot) in complicationSlotsManager.complicationSlots) {
            if (complicationSlot.enabled) {
                complicationSlot.render(canvas, zonedDateTime, renderParameters)
            }
        }

        // Draw hands
        drawHands(canvas, centerX, centerY, radius, zonedDateTime, isAmbient)

        // Draw center dot
        val centerDotRadius = if (isAmbient) 4f else 8f
        centerDotPaint.color = if (isAmbient) Color.WHITE else accentColor
        canvas.drawCircle(centerX, centerY, centerDotRadius, centerDotPaint)
    }

    private fun drawTickMarks(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        radius: Float,
        isAmbient: Boolean
    ) {
        val outerRadius = radius - 12f
        val innerRadius = radius - 24f
        val minorInnerRadius = radius - 18f

        for (i in 0 until 60) {
            val angle = Math.toRadians((i * 6 - 90).toDouble())
            val cos = cos(angle).toFloat()
            val sin = sin(angle).toFloat()

            val isMajor = i % 5 == 0

            val inner = if (isMajor) innerRadius else minorInnerRadius
            val paint = if (isMajor) majorTickPaint else tickPaint

            // Skip minor ticks in ambient mode
            if (isAmbient && !isMajor) continue

            canvas.drawLine(
                centerX + cos * inner,
                centerY + sin * inner,
                centerX + cos * outerRadius,
                centerY + sin * outerRadius,
                paint
            )
        }
    }

    private fun drawHands(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        radius: Float,
        zonedDateTime: ZonedDateTime,
        isAmbient: Boolean
    ) {
        val hours = zonedDateTime.hour % 12
        val minutes = zonedDateTime.minute
        val seconds = zonedDateTime.second

        // Hour hand
        val hourAngle = Math.toRadians(
            (hours * 30 + minutes * 0.5 - 90).toDouble()
        )
        val hourHandLength = radius * 0.5f
        drawHand(canvas, centerX, centerY, hourAngle, hourHandLength, hourHandPaint)

        // Minute hand
        val minuteAngle = Math.toRadians((minutes * 6 - 90).toDouble())
        val minuteHandLength = radius * 0.7f
        drawHand(canvas, centerX, centerY, minuteAngle, minuteHandLength, minuteHandPaint)

        // Second hand (not in ambient mode)
        if (!isAmbient) {
            val secondAngle = Math.toRadians((seconds * 6 - 90).toDouble())
            val secondHandLength = radius * 0.8f
            secondHandPaint.color = accentColor
            drawHand(canvas, centerX, centerY, secondAngle, secondHandLength, secondHandPaint)
        }
    }

    private fun drawHand(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        angle: Double,
        length: Float,
        paint: Paint
    ) {
        val cos = cos(angle).toFloat()
        val sin = sin(angle).toFloat()

        canvas.drawLine(
            centerX,
            centerY,
            centerX + cos * length,
            centerY + sin * length,
            paint
        )
    }
}
