package com.bridgesync.watch.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.bridgesync.watch.BridgeSyncApplication
import com.bridgesync.watch.MainActivity
import com.bridgesync.watch.R
import com.bridgesync.watch.data.ble.BleManager
import com.bridgesync.watch.data.ble.GattServerManager
import com.bridgesync.watch.data.health.HealthServicesManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import javax.inject.Inject

/**
 * Foreground service for maintaining BLE connection
 * 
 * This service runs in the foreground to ensure the BLE connection
 * remains active even when the app is in the background.
 * 
 * Responsibilities:
 * - Keep BLE connection alive
 * - Run GATT server for iPhone to connect
 * - Collect health data passively
 * - Forward health updates to GATT server
 */
@AndroidEntryPoint
class BridgeSyncService : Service() {

    @Inject
    lateinit var bleManager: BleManager

    @Inject
    lateinit var gattServerManager: GattServerManager

    @Inject
    lateinit var healthServicesManager: HealthServicesManager

    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    companion object {
        private const val NOTIFICATION_ID = 1
        const val ACTION_START = "com.bridgesync.watch.START"
        const val ACTION_STOP = "com.bridgesync.watch.STOP"
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        
        // Start GATT server for iPhone to connect
        gattServerManager.start()
        
        // Initialize health services
        serviceScope.launch {
            healthServicesManager.initialize()
            healthServicesManager.startPassiveCollection()
        }
        
        // Forward health updates to GATT server
        serviceScope.launch {
            healthServicesManager.currentSnapshot.collect { snapshot ->
                gattServerManager.updateHealthSnapshot(snapshot)
            }
        }
        
        // Forward live heart rate updates
        serviceScope.launch {
            healthServicesManager.liveHeartRate.collect { heartRate ->
                gattServerManager.notifyHeartRate(heartRate)
            }
        }
        
        // Set up find phone callback
        gattServerManager.onFindPhoneRequested = {
            // TODO: Show notification with sound/vibration on iPhone
            // This is handled by the iPhone app when it receives the command
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START, null -> {
                startForeground(NOTIFICATION_ID, createNotification())
            }
        }
        
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        
        // Cleanup in correct order: health first, then BLE components
        // Use runBlocking to ensure cleanup completes before service dies
        kotlinx.coroutines.runBlocking {
            try {
                healthServicesManager.cleanup()
            } catch (e: Exception) {
                android.util.Log.e("BridgeSyncService", "Error cleaning up health services", e)
            }
        }
        
        gattServerManager.stop()
        bleManager.cleanup()
        
        // Cancel scope last, after all cleanup is done
        serviceScope.cancel()
    }

    private fun createNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, BridgeSyncService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            0,
            stopIntent,
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, BridgeSyncApplication.CHANNEL_SERVICE)
            .setContentTitle(getString(R.string.notification_service_title))
            .setContentText(getString(R.string.notification_service_text))
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentIntent(pendingIntent)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Stop",
                stopPendingIntent
            )
            .setOngoing(true)
            .build()
    }
}
