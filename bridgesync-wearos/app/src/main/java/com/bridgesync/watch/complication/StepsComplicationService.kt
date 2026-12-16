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
import java.text.NumberFormat
import javax.inject.Inject

/**
 * Steps Complication Service
 * 
 * Displays current step count from BridgeSync health data.
 * Shows progress towards daily goal (default 10,000 steps).
 */
@AndroidEntryPoint
class StepsComplicationService : SuspendingComplicationDataSourceService() {

    @Inject
    lateinit var healthServicesManager: HealthServicesManager

    companion object {
        private const val DEFAULT_STEP_GOAL = 10000
    }

    override fun getPreviewData(type: ComplicationType): ComplicationData? {
        return when (type) {
            ComplicationType.SHORT_TEXT -> createShortTextPreview()
            ComplicationType.RANGED_VALUE -> createRangedValuePreview()
            ComplicationType.LONG_TEXT -> createLongTextPreview()
            else -> null
        }
    }

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? {
        val tapIntent = createTapIntent()
        val steps = healthServicesManager.currentSnapshot.value.steps

        return when (request.complicationType) {
            ComplicationType.SHORT_TEXT -> createShortTextComplication(steps, tapIntent)
            ComplicationType.RANGED_VALUE -> createRangedValueComplication(steps, tapIntent)
            ComplicationType.LONG_TEXT -> createLongTextComplication(steps, tapIntent)
            else -> null
        }
    }

    private fun createShortTextComplication(
        steps: Int,
        tapIntent: PendingIntent
    ): ShortTextComplicationData {
        val displayValue = formatSteps(steps)

        return ShortTextComplicationData.Builder(
            text = PlainComplicationText.Builder(displayValue).build(),
            contentDescription = PlainComplicationText.Builder("$steps steps").build()
        )
            .setTitle(PlainComplicationText.Builder("👟").build())
            .setMonochromaticImage(
                MonochromaticImage.Builder(
                    Icon.createWithResource(this, R.drawable.ic_complication_steps)
                ).build()
            )
            .setTapAction(tapIntent)
            .build()
    }

    private fun createRangedValueComplication(
        steps: Int,
        tapIntent: PendingIntent
    ): RangedValueComplicationData {
        val progress = steps.toFloat().coerceAtMost(DEFAULT_STEP_GOAL.toFloat())

        return RangedValueComplicationData.Builder(
            value = progress,
            min = 0f,
            max = DEFAULT_STEP_GOAL.toFloat(),
            contentDescription = PlainComplicationText.Builder("$steps of $DEFAULT_STEP_GOAL steps").build()
        )
            .setText(PlainComplicationText.Builder(formatSteps(steps)).build())
            .setTitle(PlainComplicationText.Builder("Steps").build())
            .setMonochromaticImage(
                MonochromaticImage.Builder(
                    Icon.createWithResource(this, R.drawable.ic_complication_steps)
                ).build()
            )
            .setTapAction(tapIntent)
            .build()
    }

    private fun createLongTextComplication(
        steps: Int,
        tapIntent: PendingIntent
    ): LongTextComplicationData {
        val percentage = ((steps.toFloat() / DEFAULT_STEP_GOAL) * 100).toInt().coerceAtMost(100)

        return LongTextComplicationData.Builder(
            text = PlainComplicationText.Builder("${NumberFormat.getInstance().format(steps)} steps").build(),
            contentDescription = PlainComplicationText.Builder("$steps steps, $percentage% of goal").build()
        )
            .setTitle(PlainComplicationText.Builder("$percentage% of goal").build())
            .setMonochromaticImage(
                MonochromaticImage.Builder(
                    Icon.createWithResource(this, R.drawable.ic_complication_steps)
                ).build()
            )
            .setTapAction(tapIntent)
            .build()
    }

    private fun createShortTextPreview(): ShortTextComplicationData {
        return ShortTextComplicationData.Builder(
            text = PlainComplicationText.Builder("5.4K").build(),
            contentDescription = PlainComplicationText.Builder("5,432 steps").build()
        )
            .setTitle(PlainComplicationText.Builder("👟").build())
            .build()
    }

    private fun createRangedValuePreview(): RangedValueComplicationData {
        return RangedValueComplicationData.Builder(
            value = 5432f,
            min = 0f,
            max = 10000f,
            contentDescription = PlainComplicationText.Builder("5,432 steps").build()
        )
            .setText(PlainComplicationText.Builder("5.4K").build())
            .setTitle(PlainComplicationText.Builder("Steps").build())
            .build()
    }

    private fun createLongTextPreview(): LongTextComplicationData {
        return LongTextComplicationData.Builder(
            text = PlainComplicationText.Builder("5,432 steps").build(),
            contentDescription = PlainComplicationText.Builder("5,432 steps").build()
        )
            .setTitle(PlainComplicationText.Builder("54% of goal").build())
            .build()
    }

    private fun formatSteps(steps: Int): String {
        return when {
            steps >= 1000 -> String.format("%.1fK", steps / 1000.0)
            else -> steps.toString()
        }
    }

    private fun createTapIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_to", "health")
        }
        return PendingIntent.getActivity(
            this,
            2,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
