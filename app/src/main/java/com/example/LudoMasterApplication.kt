package com.example

import android.adservices.measurement.MeasurementManager
import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.annotation.VisibleForTesting

/**
 * Prevents Android Privacy Sandbox MeasurementService null-binding errors
 * (`E/adservices: onNullBinding android.adservices.MEASUREMENT_SERVICE`) when
 * third-party SDKs (such as Unity Ads' AndroidAttribution) probe MeasurementManager
 * even though ACCESS_ADSERVICES_ATTRIBUTION is intentionally stripped from the manifest
 * or the device/emulator does not expose an active MEASUREMENT_SERVICE binder.
 */
internal object AdServicesGuard {

    internal const val PERMISSION_ACCESS_ADSERVICES_ATTRIBUTION =
        "android.permission.ACCESS_ADSERVICES_ATTRIBUTION"

    @Volatile
    private var resolvedMeasurementServiceName: Boolean = false

    @Volatile
    private var cachedMeasurementServiceName: String? = null

    fun shouldSuppressMeasurementService(context: Context, serviceName: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        if (context is ContextWrapper && context.baseContext == null) return false

        val measurementName = getMeasurementServiceName(context)
        val isMeasurementLookup =
            (measurementName != null && serviceName == measurementName) ||
                serviceName == "adservices_measurement" ||
                serviceName == "adservices.measurement" ||
                serviceName == "measurement"
        if (!isMeasurementLookup) return false

        return !hasAttributionPermission(context)
    }

    fun filterReturnedService(context: Context, service: Any?): Any? {
        if (service == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return service
        }
        if (AdServicesApi33Lookup.isMeasurementManager(service) && !hasAttributionPermission(context)) {
            return null
        }
        return service
    }

    private fun hasAttributionPermission(context: Context): Boolean {
        return runCatching {
            context.checkSelfPermission(PERMISSION_ACCESS_ADSERVICES_ATTRIBUTION) ==
                PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
    }

    private fun getMeasurementServiceName(context: Context): String? {
        if (!resolvedMeasurementServiceName) {
            cachedMeasurementServiceName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                AdServicesApi33Lookup.getMeasurementServiceName(context)
            } else {
                null
            }
            resolvedMeasurementServiceName = true
        }
        return cachedMeasurementServiceName
    }

    @VisibleForTesting
    internal fun resetCacheForTesting() {
        resolvedMeasurementServiceName = false
        cachedMeasurementServiceName = null
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private object AdServicesApi33Lookup {
        fun getMeasurementServiceName(context: Context): String? {
            return runCatching {
                context.getSystemServiceName(MeasurementManager::class.java)
            }.getOrNull()
        }

        fun isMeasurementManager(service: Any): Boolean {
            return runCatching {
                service is MeasurementManager
            }.getOrDefault(false)
        }
    }
}

class LudoMasterApplication : Application() {

    override fun getSystemService(name: String): Any? {
        if (AdServicesGuard.shouldSuppressMeasurementService(this, name)) {
            return null
        }
        return AdServicesGuard.filterReturnedService(this, super.getSystemService(name))
    }
}
