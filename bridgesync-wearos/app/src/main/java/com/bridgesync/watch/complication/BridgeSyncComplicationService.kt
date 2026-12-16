package com.bridgesync.watch.complication

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import androidx.wear.watchface.complications.data.*
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import com.bridgesync.watch.MainActivity
import com.bridgesync.watch.R
import com.bridgesync.watch.data.ble.BleManager
import com.bridgesync.watch.data.health.HealthServicesManager
import com.bridgesync.watch.domain.model.ConnectionState
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Complication Data Source Service for BridgeSync
 * 
 * Provides complication data that can be displayed on any watch face:
 * - Connection status (connected/disconnected)
 * - Heart rate
 * - Steps count
 * - Tap to open BridgeSync app
 * 
 * Users can add these complications to their favorite watch faces.
 */
@AndroidEntryPoint
class BridgeSyncComplicationService : SuspendingComplicationDataSourceService() {

    @Inject
    lateinit var bleManager: BleManager

    @Inject
    lateinit var healthServicesManager: HealthServicesManager

    override fun getPreviewData(type: ComplicationType): ComplicationData? {
        return when (type) {
            ComplicationType.SHORT_TEXT -> createShortTextPreview()
            ComplicationType.LONG_TEXT -> createLongTextPreview()
            ComplicationType.RANGED_VALUE -> createRangedValuePreview()
            ComplicationType.MONOCHROMATIC_IMAGE -> createIconPreview()
            ComplicationType.SMALL_IMAGE -> createSmallImagePreview()
            else -> null
        }
    }

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? {
        val tapIntent = createTapIntent()

        return when (request.complicationType) {
            ComplicationType.SHORT_TEXT -> createShortTextComplication(tapIntent)
            ComplicationType.LONG_TEXT -> createLongTextComplication(tapIntent)
            ComplicationType.RANGED_VALUE -> createRangedValueComplication(tapIntent)
            ComplicationType.MONOCHROMATIC_IMAGE -> createIconComplication(tapIntent)
            ComplicationType.SMALL_IMAGE -> createSmallImageComplication(tapIntent)
            else -> null
        }
    }

    // ========================================
    // Short Text Complication (Connection Status)
    // ========================================

    private fun createShortTextComplication(tapIntent: PendingIntent): ShortTextComplicationData {
        val isConnected = bleManager.connectionState.value is ConnectionState.Connected
        val healthSnapshot = healthServicesManager.currentSnapshot.value

        return ShortTextComplicationData.Builder(
            text = if (isConnected) {
                PlainComplicationText.Builder("●").build()
            } else {
                PlainComplicationText.Builder("○").build()
            },
            contentDescription = PlainComplicationText.Builder(
                if (isConnected) "BridgeSync: Connected" else "BridgeSync: Disconnected"
            ).build()
        )
            .setTitle(PlainComplicationText.Builder("Sync").build())
            .setMonochromaticImage(
                MonochromaticImage.Builder(
                    Icon.createWithResource(this, R.drawable.ic_complication_sync)
                ).build()
            )
            .setTapAction(tapIntent)
            .build()
    }

    private fun createShortTextPreview(): ShortTextComplicationData {
        return ShortTextComplicationData.Builder(
            text = PlainComplicationText.Builder("●").build(),
            contentDescription = PlainComplicationText.Builder("BridgeSync: Connected").build()
        )
            .setTitle(PlainComplicationText.Builder("Sync").build())
            .build()
    }

    // ========================================
    // Long Text Complication (Detailed Status)
    // ========================================

    private fun createLongTextComplication(tapIntent: PendingIntent): LongTextComplicationData {
        val connectionState = bleManager.connectionState.value
        val healthSnapshot = healthServicesManager.currentSnapshot.value

        val statusText = when (connectionState) {
            is ConnectionState.Connected -> "Connected to ${connectionState.deviceName ?: "iPhone"}"
            is ConnectionState.Connecting -> "Connecting..."
            is ConnectionState.Reconnecting -> "Reconnecting..."
            else -> "Tap to connect"
        }

        val titleText = if (connectionState is ConnectionState.Connected) {
            "❤️ ${healthSnapshot.heartRate ?: "--"} • 👟 ${healthSnapshot.steps}"
        } else {
            "BridgeSync"
        }

        return LongTextComplicationData.Builder(
            text = PlainComplicationText.Builder(statusText).build(),
            contentDescription = PlainComplicationText.Builder(statusText).build()
        )
            .setTitle(PlainComplicationText.Builder(titleText).build())
            .setMonochromaticImage(
                MonochromaticImage.Builder(
                    Icon.createWithResource(this, R.drawable.ic_complication_sync)
                ).build()
            )
            .setTapAction(tapIntent)
            .build()
    }

    private fun createLongTextPreview(): LongTextComplicationData {
        return LongTextComplicationData.Builder(
            text = PlainComplicationText.Builder("Connected to iPhone").build(),
            contentDescription = PlainComplicationText.Builder("BridgeSync status").build()
        )
            .setTitle(PlainComplicationText.Builder("❤️ 72 • 👟 5,432").build())
            .build()
    }

    // ========================================
    // Ranged Value Complication (Steps Progress)
    // ========================================

    private fun createRangedValueComplication(tapIntent: PendingIntent): RangedValueComplicationData {
        val healthSnapshot = healthServicesManager.currentSnapshot.value
        val steps = healthSnapshot.steps.toFloat()
        val goal = 10000f // Default step goal

        return RangedValueComplicationData.Builder(
            value = steps.coerceAtMost(goal),
            min = 0f,
            max = goal,
            contentDescription = PlainComplicationText.Builder("${steps.toInt()} steps").build()
        )
            .setText(PlainComplicationText.Builder("${steps.toInt()}").build())
            .setTitle(PlainComplicationText.Builder("Steps").build())
            .setMonochromaticImage(
                MonochromaticImage.Builder(
                    Icon.createWithResource(this, R.drawable.ic_complication_steps)
                ).build()
            )
            .setTapAction(tapIntent)
            .build()
    }

    private fun createRangedValuePreview(): RangedValueComplicationData {
        return RangedValueComplicationData.Builder(
            value = 5432f,
            min = 0f,
            max = 10000f,
            contentDescription = PlainComplicationText.Builder("5,432 steps").build()
        )
            .setText(PlainComplicationText.Builder("5,432").build())
            .setTitle(PlainComplicationText.Builder("Steps").build())
            .build()
    }

    // ========================================
    // Icon Complication (Simple Status)
    // ========================================

    private fun createIconComplication(tapIntent: PendingIntent): MonochromaticImageComplicationData {
        val isConnected = bleManager.connectionState.value is ConnectionState.Connected

        val iconRes = if (isConnected) {
            R.drawable.ic_complication_connected
        } else {
            R.drawable.ic_complication_disconnected
        }

        return MonochromaticImageComplicationData.Builder(
            image = MonochromaticImage.Builder(
                Icon.createWithResource(this, iconRes)
            ).build(),
            contentDescription = PlainComplicationText.Builder(
                if (isConnected) "Connected" else "Disconnected"
            ).build()
        )
            .setTapAction(tapIntent)
            .build()
    }

    private fun createIconPreview(): MonochromaticImageComplicationData {
        return MonochromaticImageComplicationData.Builder(
            image = MonochromaticImage.Builder(
                Icon.createWithResource(this, R.drawable.ic_complication_connected)
            ).build(),
            contentDescription = PlainComplicationText.Builder("Connected").build()
        )
            .build()
    }

    // ========================================
    // Small Image Complication (App Icon)
    // ========================================

    private fun createSmallImageComplication(tapIntent: PendingIntent): SmallImageComplicationData {
        return SmallImageComplicationData.Builder(
            smallImage = SmallImage.Builder(
                image = Icon.createWithResource(this, R.drawable.ic_complication_app),
                type = SmallImageType.ICON
            ).build(),
            contentDescription = PlainComplicationText.Builder("BridgeSync").build()
        )
            .setTapAction(tapIntent)
            .build()
    }

    private fun createSmallImagePreview(): SmallImageComplicationData {
        return SmallImageComplicationData.Builder(
            smallImage = SmallImage.Builder(
                image = Icon.createWithResource(this, R.drawable.ic_complication_app),
                type = SmallImageType.ICON
            ).build(),
            contentDescription = PlainComplicationText.Builder("BridgeSync").build()
        )
            .build()
    }

    // ========================================
    // Helpers
    // ========================================

    private fun createTapIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
