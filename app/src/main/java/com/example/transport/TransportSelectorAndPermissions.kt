package com.example.transport

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * محدوده مجوزهای اندرویدی برای هر زیرسامانه شبکه محلی آفلاین.
 */
enum class PermissionRequirementScope {
    TCP_LAN,
    LOCAL_ONLY_HOTSPOT,
    BLUETOOTH_RFCOMM,
    WIFI_DIRECT,
    FOREGROUND_NOTIFICATION
}

/**
 * بررسی‌کننده API-Aware مجوزهای اندروید (API 24 تا API 36) با رعایت کامل سیاست‌های Google Play:
 * - عدم درخواست مجوز موقعیت مکانی در اندروید ۱۳+ برای Wi-Fi محلی (`NEARBY_WIFI_DEVICES` با `neverForLocation`).
 * - تفکیک دقیق بلوتوث در API 31+ (`BLUETOOTH_SCAN` / `BLUETOOTH_CONNECT` / `BLUETOOTH_ADVERTISE`) نسبت به API <= 30.
 * - کاملاً قابل آزمون در JVM و Robolectric با تزریق `sdkInt` و تابع `isGranted`.
 */
class TransportPermissionChecker(
    private val sdkInt: Int = Build.VERSION.SDK_INT,
    private val isGranted: (String) -> Boolean
) {
    // sdkInt is injected for JVM/Robolectric testing and guards every API 31/33 permission constant at runtime.
    @android.annotation.SuppressLint("InlinedApi")
    fun requiredPermissionsFor(scope: PermissionRequirementScope): List<String> {
        return when (scope) {
            PermissionRequirementScope.TCP_LAN -> {
                // سوکت TCP محلی (Wi-Fi / Hotspot) صرفاً مجوزهای عادی install-time دارد و نیاز به مجوز runtime ندارد.
                emptyList()
            }
            PermissionRequirementScope.LOCAL_ONLY_HOTSPOT -> {
                when {
                    sdkInt >= Build.VERSION_CODES.TIRAMISU -> listOf(Manifest.permission.NEARBY_WIFI_DEVICES)
                    sdkInt >= Build.VERSION_CODES.O -> emptyList()
                    else -> emptyList()
                }
            }
            PermissionRequirementScope.BLUETOOTH_RFCOMM -> {
                if (sdkInt >= Build.VERSION_CODES.S) {
                    listOf(
                        Manifest.permission.BLUETOOTH_SCAN,
                        Manifest.permission.BLUETOOTH_CONNECT,
                        Manifest.permission.BLUETOOTH_ADVERTISE
                    )
                } else {
                    listOf(
                        Manifest.permission.BLUETOOTH,
                        Manifest.permission.BLUETOOTH_ADMIN
                    )
                }
            }
            PermissionRequirementScope.WIFI_DIRECT -> {
                if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
                    listOf(Manifest.permission.NEARBY_WIFI_DEVICES)
                } else {
                    emptyList()
                }
            }
            PermissionRequirementScope.FOREGROUND_NOTIFICATION -> {
                if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
                    listOf(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    emptyList()
                }
            }
        }
    }

    fun missingPermissionsFor(scope: PermissionRequirementScope): List<String> {
        return requiredPermissionsFor(scope).filterNot { perm -> isGranted(perm) }
    }

    fun hasAllPermissionsFor(scope: PermissionRequirementScope): Boolean =
        missingPermissionsFor(scope).isEmpty()

    companion object {
        fun fromContext(context: Context): TransportPermissionChecker {
            val appCtx = context.applicationContext
            return TransportPermissionChecker(
                sdkInt = Build.VERSION.SDK_INT,
                isGranted = { permission ->
                    ContextCompat.checkSelfPermission(appCtx, permission) == PackageManager.PERMISSION_GRANTED
                }
            )
        }
    }
}

/**
 * تصویر لحظه‌ای قابلیت‌ها و مجوزهای سخت‌افزاری دستگاه برای تصمیم‌گیری قطعی [TransportSelector].
 */
data class TransportCapabilitiesSnapshot(
    val wifiOrHotspotLanAvailable: Boolean = true,
    val wifiDirectSupported: Boolean = false,
    val wifiDirectPermitted: Boolean = false,
    val bluetoothSupported: Boolean = false,
    val bluetoothEnabled: Boolean = false,
    val bluetoothPermitted: Boolean = false,
    val optionalNearbyAvailable: Boolean = false
)

sealed interface TransportSelectionResult {
    data class Selected(
        val selectedKind: TransportKind,
        val fallbackChain: List<TransportKind>,
        val userOverride: TransportMode,
        val reasonFa: String
    ) : TransportSelectionResult

    data class Unavailable(
        val requestedMode: TransportMode,
        val missingPermissions: List<String>,
        val reasonFa: String
    ) : TransportSelectionResult
}

/**
 * انتخاب‌گر قطعی لایه انتقال آفلاین با زنجیره پشتیبان خودکار و پشتیبانی از انتخاب صریح کاربر:
 * اولویت حالت [TransportMode.AUTO]:
 * 1. `TCP_LAN` (وای‌فای / هات‌اسپات موبایل — کارکرد تضمینی روی همه گوشی‌ها بدون سرویس گوگل)
 * 2. `WIFI_DIRECT` (در صورت پشتیبانی سخت‌افزاری و وجود مجوز)
 * 3. `BLUETOOTH_RFCOMM` (در صورت پشتیبانی، روشن بودن بلوتوث و وجود مجوز)
 * 4. `NEARBY_OPTIONAL` (صرفاً در صورت وجود اختیاری GMS + کتابخانه، هرگز اجباری نیست)
 */
class TransportSelector(
    private val permissionChecker: TransportPermissionChecker
) {
    fun select(
        requestedMode: TransportMode,
        capabilities: TransportCapabilitiesSnapshot
    ): TransportSelectionResult {
        val availableAutoChain = buildList {
            if (capabilities.wifiOrHotspotLanAvailable) add(TransportKind.TCP_LAN)
            if (capabilities.wifiDirectSupported && capabilities.wifiDirectPermitted) add(TransportKind.WIFI_DIRECT)
            if (capabilities.bluetoothSupported && capabilities.bluetoothEnabled && capabilities.bluetoothPermitted) {
                add(TransportKind.BLUETOOTH_RFCOMM)
            }
            if (capabilities.optionalNearbyAvailable) add(TransportKind.NEARBY_OPTIONAL)
        }

        return when (requestedMode) {
            TransportMode.AUTO -> {
                val primary = availableAutoChain.firstOrNull()
                if (primary != null) {
                    TransportSelectionResult.Selected(
                        selectedKind = primary,
                        fallbackChain = availableAutoChain,
                        userOverride = TransportMode.AUTO,
                        reasonFa = reasonLabelFor(primary)
                    )
                } else {
                    TransportSelectionResult.Unavailable(
                        requestedMode = TransportMode.AUTO,
                        missingPermissions = permissionChecker.missingPermissionsFor(PermissionRequirementScope.BLUETOOTH_RFCOMM),
                        reasonFa = "هیچ بستر شبکه محلی فعالی (وای‌فای، هات‌اسپات یا بلوتوث) در دسترس نیست."
                    )
                }
            }
            TransportMode.WIFI_HOTSPOT_LAN -> {
                if (capabilities.wifiOrHotspotLanAvailable) {
                    TransportSelectionResult.Selected(
                        selectedKind = TransportKind.TCP_LAN,
                        fallbackChain = listOf(TransportKind.TCP_LAN),
                        userOverride = requestedMode,
                        reasonFa = "انتخاب دستی شبکه محلی وای‌فای / هات‌اسپات"
                    )
                } else {
                    TransportSelectionResult.Unavailable(
                        requestedMode = requestedMode,
                        missingPermissions = emptyList(),
                        reasonFa = "شبکه محلی وای‌فای یا هات‌اسپات در دسترس نیست."
                    )
                }
            }
            TransportMode.BLUETOOTH_RFCOMM -> {
                val missing = permissionChecker.missingPermissionsFor(PermissionRequirementScope.BLUETOOTH_RFCOMM)
                when {
                    !capabilities.bluetoothSupported -> TransportSelectionResult.Unavailable(
                        requestedMode = requestedMode,
                        missingPermissions = emptyList(),
                        reasonFa = "سخت‌افزار بلوتوث روی این دستگاه پشتیبانی نمی‌شود."
                    )
                    missing.isNotEmpty() || !capabilities.bluetoothPermitted -> TransportSelectionResult.Unavailable(
                        requestedMode = requestedMode,
                        missingPermissions = missing,
                        reasonFa = "مجوزهای لازم برای اتصال بلوتوث صادر نشده است."
                    )
                    !capabilities.bluetoothEnabled -> TransportSelectionResult.Unavailable(
                        requestedMode = requestedMode,
                        missingPermissions = emptyList(),
                        reasonFa = "بلوتوث دستگاه خاموش است."
                    )
                    else -> TransportSelectionResult.Selected(
                        selectedKind = TransportKind.BLUETOOTH_RFCOMM,
                        fallbackChain = listOf(TransportKind.BLUETOOTH_RFCOMM),
                        userOverride = requestedMode,
                        reasonFa = "انتخاب دستی بلوتوث آفلاین (RFCOMM)"
                    )
                }
            }
            TransportMode.WIFI_DIRECT -> {
                val missing = permissionChecker.missingPermissionsFor(PermissionRequirementScope.WIFI_DIRECT)
                when {
                    !capabilities.wifiDirectSupported -> TransportSelectionResult.Unavailable(
                        requestedMode = requestedMode,
                        missingPermissions = emptyList(),
                        reasonFa = "قابلیت Wi-Fi Direct روی این دستگاه پشتیبانی نمی‌شود."
                    )
                    missing.isNotEmpty() || !capabilities.wifiDirectPermitted -> TransportSelectionResult.Unavailable(
                        requestedMode = requestedMode,
                        missingPermissions = missing,
                        reasonFa = "مجوز دستگاه‌های نزدیک وای‌فای صادر نشده است."
                    )
                    else -> TransportSelectionResult.Selected(
                        selectedKind = TransportKind.WIFI_DIRECT,
                        fallbackChain = listOf(TransportKind.WIFI_DIRECT, TransportKind.TCP_LAN),
                        userOverride = requestedMode,
                        reasonFa = "انتخاب دستی Wi-Fi Direct"
                    )
                }
            }
        }
    }

    private fun reasonLabelFor(kind: TransportKind): String = when (kind) {
        TransportKind.TCP_LAN -> "انتخاب خودکار: شبکه محلی وای‌فای / هات‌اسپات (اولویت اول)"
        TransportKind.WIFI_DIRECT -> "انتخاب خودکار: Wi-Fi Direct"
        TransportKind.BLUETOOTH_RFCOMM -> "انتخاب خودکار: بلوتوث آفلاین (پشتیبان بدون وای‌فای)"
        TransportKind.NEARBY_OPTIONAL -> "انتخاب خودکار: Nearby اختیاری"
        TransportKind.ONLINE_RELAY -> "اتاق آنلاین (رله رمزنگاری‌شده سرتاسری)"
    }
}

/**
 * هماهنگ‌کننده یکپارچه لایه‌های انتقال آفلاین که امکان جابه‌جایی ایمن میان `TCP_LAN` و `BLUETOOTH_RFCOMM`
 * را فراهم می‌کند و تمام رویدادهای لایه فعال را در یک جریان واحد به کنترلر نشست تحویل می‌دهد.
 */
class TransportOrchestrator(
    private val transportsByKind: Map<TransportKind, LocalPeerTransport>,
    initialKind: TransportKind = TransportKind.TCP_LAN
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val switchMutex = Mutex()
    private val unifiedEvents = MutableSharedFlow<TransportEvent>(replay = 0, extraBufferCapacity = 512)
    val events: Flow<TransportEvent> = unifiedEvents.asSharedFlow()

    @Volatile
    private var activeKind: TransportKind = initialKind

    @Volatile
    private var forwardJob: Job? = null

    init {
        require(initialKind in transportsByKind) {
            "Initial transport kind $initialKind is not registered in TransportOrchestrator"
        }
        attachEventForwarder(transportsByKind.getValue(initialKind))
    }

    fun activeTransportKind(): TransportKind = activeKind

    fun activeTransport(): LocalPeerTransport = transportsByKind.getValue(activeKind)

    suspend fun switchTransport(newKind: TransportKind): Result<TransportKind> = switchMutex.withLock {
        val next = transportsByKind[newKind]
            ?: return@withLock Result.failure(IllegalArgumentException("Transport $newKind is not registered"))
        if (newKind == activeKind) return@withLock Result.success(newKind)
        val prev = transportsByKind.getValue(activeKind)
        prev.stopDiscovery()
        prev.stopServer()
        forwardJob?.cancel()
        activeKind = newKind
        attachEventForwarder(next)
        Result.success(newKind)
    }

    suspend fun shutdownAll() {
        switchMutex.withLock {
            forwardJob?.cancel()
            forwardJob = null
            for (transport in transportsByKind.values) {
                runCatching { transport.shutdown() }
            }
            scope.cancel()
        }
    }

    private fun attachEventForwarder(transport: LocalPeerTransport) {
        forwardJob?.cancel()
        forwardJob = scope.launch {
            transport.events.collect { ev ->
                unifiedEvents.emit(ev)
            }
        }
    }
}
