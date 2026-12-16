package com.bridgesync.watch.di

import android.content.Context
import com.bridgesync.watch.data.ble.BleManager
import com.bridgesync.watch.data.ble.GattServerManager
import com.bridgesync.watch.data.health.HealthServicesManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt dependency injection module
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideBleManager(
        @ApplicationContext context: Context
    ): BleManager {
        return BleManager(context)
    }

    @Provides
    @Singleton
    fun provideGattServerManager(
        @ApplicationContext context: Context
    ): GattServerManager {
        return GattServerManager(context)
    }

    @Provides
    @Singleton
    fun provideHealthServicesManager(
        @ApplicationContext context: Context
    ): HealthServicesManager {
        return HealthServicesManager(context)
    }
}
