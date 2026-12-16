package com.bridgesync.watch.complication

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import androidx.wear.watchface.complications.data.*
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import com.bridgesync.watch.MainActivity
import com.bridgesync.watch.R
import com.bridgesync.watch.data.health.HealthServicesManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Heart Rate Complication Service
 * 
 * Displays current heart rate from BridgeSync health data.
 * Updates when new heart rate data is available.
 */
@AndroidEntryPoint
class HeartRateComplicationService : SuspendingComplicationDataSourceService() {

    @Inject
    lateinit var healthServicesManager: HealthServicesManager

    override fun getPreviewData(type: ComplicationType): ComplicationData? {
        return when (type) {
            ComplicationType.SHORT_TEXT -> createPreview()
            ComplicationType.RANGED_VALUE -> createRangedPreview()
            else -> null
        }
    }

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? {
        val tapIntent = createTapIntent()
        val heartRate = healthServicesManager.currentSnapshot.value.heartRate

        return when (request.complicationType) {
            ComplicationType.SHORT_TEXT -> createShortTextComplication(heartRate, tapIntent)
            ComplicationType.RANGED_VALUE -> createRangedValueComplication(heartRate, tapIntent)
            else -> null
        }
    }

    private fun createShortTextComplication(
        heartRate: Int?,
        tapIntent: PendingIntent
    ): ShortTextComplicationData {
        val displayValue = heartRate?.toString() ?: "--"

        return ShortTextComplicationData.Builder(
            text = PlainComplicationText.Builder(displayValue).build(),
            contentDescription = PlainComplicationText.Builder(
                heartRate?.let { "$it BPM" } ?: "No heart rate data"
            ).build()
        )
            .setTitle(PlainComplicationText.Builder("❤️").build())
            .setMonochromaticImage(
                MonochromaticImage.Builder(
                    Icon.createWithResource(this, R.drawable.ic_complication_heart)
                ).build()
            )
            .setTapAction(tapIntent)
            .build()
    }

    private fun createRangedValueComplication(
        heartRate: Int?,
        tapIntent: PendingIntent
    ): RangedValueComplicationData {
        val hr = heartRate?.toFloat() ?: 0f

        return RangedValueComplicationData.Builder(
            value = hr.coerceIn(40f, 200f),
            min = 40f,
            max = 200f,
            contentDescription = PlainComplicationText.Builder(
                heartRate?.let { "$it BPM" } ?: "No data"
            ).build()
        )
            .setText(PlainComplicationText.Builder(heartRate?.toString() ?: "--").build())
            .setTitle(PlainComplicationText.Builder("BPM").build())
            .setMonochromaticImage(
                MonochromaticImage.Builder(
                    Icon.createWithResource(this, R.drawable.ic_complication_heart)
                ).build()
            )
            .setTapAction(tapIntent)
            .build()
    }

    private fun createPreview(): ShortTextComplicationData {
        return ShortTextComplicationData.Builder(
            text = PlainComplicationText.Builder("72").build(),
            contentDescription = PlainComplicationText.Builder("72 BPM").build()
        )
            .setTitle(PlainComplicationText.Builder("❤️").build())
            .build()
    }

    private fun createRangedPreview(): RangedValueComplicationData {
        return RangedValueComplicationData.Builder(
            value = 72f,
            min = 40f,
            max = 200f,
            contentDescription = PlainComplicationText.Builder("72 BPM").build()
        )
            .setText(PlainComplicationText.Builder("72").build())
            .setTitle(PlainComplicationText.Builder("BPM").build())
            .build()
    }

    private fun createTapIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_to", "health")
        }
        return PendingIntent.getActivity(
            this,
            1,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
