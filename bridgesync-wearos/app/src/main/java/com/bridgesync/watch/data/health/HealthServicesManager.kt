package com.bridgesync.watch.data.health

import android.content.Context
import android.util.Log
import androidx.health.services.client.HealthServices
import androidx.health.services.client.HealthServicesClient
import androidx.health.services.client.MeasureCallback
import androidx.health.services.client.MeasureClient
import androidx.health.services.client.PassiveListenerCallback
import androidx.health.services.client.PassiveMonitoringClient
import androidx.health.services.client.data.*
import com.bridgesync.watch.domain.model.HealthSnapshot
import com.bridgesync.watch.domain.model.LiveHeartRate
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.guava.await
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Health Services Manager - Collects health data from Wear OS Health Services
 * 
 * Uses the Wear OS Health Services API to:
 * - Collect daily steps, distance, calories
 * - Monitor live heart rate
 * - Track floors climbed
 * 
 * This data is exposed via the GATT server for iPhone to sync.
 */
@Singleton
class HealthServicesManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "HealthServicesManager"
    }

    private val healthServicesClient: HealthServicesClient = HealthServices.getClient(context)
    private val measureClient: MeasureClient = healthServicesClient.measureClient
    private val passiveMonitoringClient: PassiveMonitoringClient = healthServicesClient.passiveMonitoringClient

    // Current accumulated health data
    private val _currentSnapshot = MutableStateFlow(HealthSnapshot())
    val currentSnapshot: StateFlow<HealthSnapshot> = _currentSnapshot.asStateFlow()

    // Live heart rate stream
    private val _liveHeartRate = MutableSharedFlow<LiveHeartRate>(extraBufferCapacity = 10)
    val liveHeartRate: SharedFlow<LiveHeartRate> = _liveHeartRate.asSharedFlow()

    // Heart rate monitoring state
    private val _isHeartRateMonitoring = MutableStateFlow(false)
    val isHeartRateMonitoring: StateFlow<Boolean> = _isHeartRateMonitoring.asStateFlow()

    // Capability flags
    private var supportsHeartRate = false
    private var supportsSteps = false
    private var supportsDistance = false
    private var supportsCalories = false

    private var heartRateCallback: MeasureCallback? = null

    /**
     * Initialize and check capabilities
     */
    suspend fun initialize() {
        try {
            val capabilities = measureClient.getCapabilitiesAsync().await()
            
            supportsHeartRate = DataType.HEART_RATE_BPM in capabilities.supportedDataTypesMeasure
            supportsSteps = DataType.STEPS_DAILY in capabilities.supportedDataTypesMeasure ||
                           DataType.STEPS in capabilities.supportedDataTypesMeasure
            
            Log.d(TAG, "Health Services initialized:")
            Log.d(TAG, "  Heart Rate: $supportsHeartRate")
            Log.d(TAG, "  Steps: $supportsSteps")
            
            // Check passive monitoring capabilities
            val passiveCapabilities = passiveMonitoringClient.getCapabilitiesAsync().await()
            Log.d(TAG, "  Passive data types: ${passiveCapabilities.supportedDataTypesPassiveMonitoring}")
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize Health Services", e)
        }
    }

    /**
     * Start passive health data collection
     */
    suspend fun startPassiveCollection() {
        try {
            val passiveConfig = PassiveListenerConfig.builder()
                .setDataTypes(
                    setOf(
                        DataType.STEPS_DAILY,
                        DataType.DISTANCE_DAILY,
                        DataType.CALORIES_DAILY,
                        DataType.FLOORS_DAILY,
                        DataType.HEART_RATE_BPM
                    )
                )
                .build()

            passiveMonitoringClient.setPassiveListenerCallback(
                passiveConfig,
                passiveCallback
            )
            
            Log.d(TAG, "Passive health collection started")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start passive collection", e)
        }
    }

    /**
     * Stop passive health data collection
     */
    suspend fun stopPassiveCollection() {
        try {
            passiveMonitoringClient.clearPassiveListenerCallbackAsync().await()
            Log.d(TAG, "Passive health collection stopped")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop passive collection", e)
        }
    }

    /**
     * Start live heart rate monitoring
     */
    suspend fun startHeartRateMonitoring() {
        if (!supportsHeartRate) {
            Log.w(TAG, "Heart rate monitoring not supported")
            return
        }

        if (_isHeartRateMonitoring.value) {
            Log.d(TAG, "Heart rate monitoring already active")
            return
        }

        val callback = object : MeasureCallback {
            override fun onAvailabilityChanged(
                dataType: DeltaDataType<*, *>,
                availability: Availability
            ) {
                Log.d(TAG, "Heart rate availability: $availability")
            }

            override fun onDataReceived(data: DataPointContainer) {
                for (dataPoint in data.getData(DataType.HEART_RATE_BPM)) {
                    val bpm = dataPoint.value.toInt()
                    val timestamp = dataPoint.timeDurationFromBoot.toMillis() + 
                                   getBootTimeMillis()
                    
                    Log.d(TAG, "Heart rate: $bpm bpm")
                    
                    // Update snapshot with latest HR
                    _currentSnapshot.update { it.copy(heartRate = bpm) }
                    
                    // Emit live heart rate
                    _liveHeartRate.tryEmit(
                        LiveHeartRate(
                            timestamp = timestamp,
                            bpm = bpm,
                            confidence = 100 // Wear OS doesn't expose confidence
                        )
                    )
                }
            }
        }

        try {
            measureClient.registerMeasureCallback(DataType.HEART_RATE_BPM, callback)
            heartRateCallback = callback  // Only store reference after successful registration
            _isHeartRateMonitoring.value = true
            Log.d(TAG, "Heart rate monitoring started")
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start heart rate monitoring", e)
            heartRateCallback = null  // Ensure clean state on failure
            _isHeartRateMonitoring.value = false
        }
    }

    /**
     * Stop live heart rate monitoring
     */
    suspend fun stopHeartRateMonitoring() {
        heartRateCallback?.let { callback ->
            try {
                measureClient.unregisterMeasureCallbackAsync(DataType.HEART_RATE_BPM, callback).await()
                Log.d(TAG, "Heart rate monitoring stopped")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to stop heart rate monitoring", e)
            }
        }
        heartRateCallback = null
        _isHeartRateMonitoring.value = false
    }

    /**
     * Request a one-time health snapshot
     */
    fun getCurrentHealthData(): HealthSnapshot {
        return _currentSnapshot.value
    }

    /**
     * Manually update health data (for testing or when receiving from other sources)
     */
    fun updateHealthData(
        steps: Int? = null,
        distance: Int? = null,
        calories: Int? = null,
        floors: Int? = null,
        heartRate: Int? = null
    ) {
        _currentSnapshot.update { current ->
            current.copy(
                timestamp = System.currentTimeMillis(),
                steps = steps ?: current.steps,
                distance = distance ?: current.distance,
                calories = calories ?: current.calories,
                floors = floors ?: current.floors,
                heartRate = heartRate ?: current.heartRate
            )
        }
    }

    /**
     * Reset daily counters (should be called at midnight)
     */
    fun resetDailyCounters() {
        _currentSnapshot.value = HealthSnapshot(timestamp = System.currentTimeMillis())
        Log.d(TAG, "Daily counters reset")
    }

    // ========================================
    // Passive Listener Callback
    // ========================================

    private val passiveCallback = object : PassiveListenerCallback {
        override fun onNewDataPointsReceived(dataPoints: DataPointContainer) {
            processDataPoints(dataPoints)
        }

        override fun onPermissionLost() {
            Log.w(TAG, "Health permission lost")
        }
    }

    private fun processDataPoints(container: DataPointContainer) {
        var updated = false
        var newSteps: Int? = null
        var newDistance: Int? = null
        var newCalories: Int? = null
        var newFloors: Int? = null
        var newHeartRate: Int? = null

        // Process cumulative data types (daily totals)
        for (dataPoint in container.getData(DataType.STEPS_DAILY)) {
            newSteps = dataPoint.value.toInt()
            updated = true
        }

        for (dataPoint in container.getData(DataType.DISTANCE_DAILY)) {
            newDistance = dataPoint.value.toInt() // meters
            updated = true
        }

        for (dataPoint in container.getData(DataType.CALORIES_DAILY)) {
            newCalories = dataPoint.value.toInt()
            updated = true
        }

        for (dataPoint in container.getData(DataType.FLOORS_DAILY)) {
            newFloors = dataPoint.value.toInt()
            updated = true
        }

        // Process sample data types
        for (dataPoint in container.getData(DataType.HEART_RATE_BPM)) {
            newHeartRate = dataPoint.value.toInt()
            updated = true
        }

        if (updated) {
            _currentSnapshot.update { current ->
                HealthSnapshot(
                    timestamp = System.currentTimeMillis(),
                    steps = newSteps ?: current.steps,
                    distance = newDistance ?: current.distance,
                    calories = newCalories ?: current.calories,
                    floors = newFloors ?: current.floors,
                    heartRate = newHeartRate ?: current.heartRate
                )
            }
            
            Log.d(TAG, "Health data updated: steps=$newSteps, distance=$newDistance, calories=$newCalories, floors=$newFloors, hr=$newHeartRate")
        }
    }

    private fun getBootTimeMillis(): Long {
        return System.currentTimeMillis() - android.os.SystemClock.elapsedRealtime()
    }

    /**
     * Cleanup resources
     */
    suspend fun cleanup() {
        stopHeartRateMonitoring()
        stopPassiveCollection()
    }
}
