package com.example.transport

import java.net.Inet4Address
import java.net.NetworkInterface

/**
 * یک نشانی محلی IPv4 کشف‌شده روی رابط‌های فعال شبکه دستگاه (وای‌فای، هات‌اسپات یا اترنت).
 */
data class LocalIpv4Candidate(
    val interfaceName: String,
    val hostAddress: String,
    val isSiteLocal: Boolean,
    val isHotspotInterface: Boolean,
    val priorityScore: Int
)

/**
 * وضعیت شبکه محلی دستگاه برای نمایش به سازنده/عضو اتاق و تولید خودکار `CompactJoinCode` (`JB1-...`).
 */
data class LocalNetworkStatus(
    val primaryIpv4: String?,
    val interfaceName: String?,
    val isHotspotLikely: Boolean,
    val candidates: List<LocalIpv4Candidate> = emptyList(),
    val guidanceFa: String? = null
) {
    val hasActiveLocalNetwork: Boolean
        get() = !primaryIpv4.isNullOrBlank()
}

/**
 * انتزاع قابل آزمون برای خواندن رابط‌های شبکه سیستم‌عامل جهت تست قطعی در JVM/Robolectric.
 */
data class RawNetworkInterfaceInfo(
    val name: String,
    val isUp: Boolean,
    val isLoopback: Boolean,
    val ipv4Addresses: List<Pair<String, Boolean>> // hostAddress to isSiteLocal
)

/**
 * شناسایی‌کننده تولیدی نشانی IPv4 محلی (وای‌فای و هات‌اسپات موبایل / SoftAP).
 *
 * اولویت انتخاب رابط:
 * 1. رابط‌های هات‌اسپات موبایل (`ap*`, `swlan*`, `softap*`, `tether*`, یا زیرشبکه `192.168.43.*` / `192.168.49.*`)
 * 2. رابط‌های وای‌فای استاندارد (`wlan*`, `wifi*`, `eth*`)
 * 3. سایر نشانی‌های خصوصی محلی (`RFC 1918`: `192.168.*`, `10.*`, `172.16-31.*`)
 * 4. سایر نشانی‌های غیر-loopback و غیر-link-local
 *
 * اگر هیچ شبکه محلی فعالی وجود نداشته باشد، راهنمای شفاف فارسی برای کاربر برمی‌گرداند.
 */
class LocalNetworkAddressProvider(
    private val interfaceReader: () -> List<RawNetworkInterfaceInfo> = ::readSystemNetworkInterfaces
) {

    fun inspect(): LocalNetworkStatus {
        val rawInterfaces = runCatching { interfaceReader() }.getOrDefault(emptyList())
        val candidates = mutableListOf<LocalIpv4Candidate>()

        for (iface in rawInterfaces) {
            if (!iface.isUp || iface.isLoopback) continue
            val lowerName = iface.name.lowercase()
            // رد کردن رابط‌های دیتا/تونل/VPN تا ترافیک آفلاین به شبکه اشتباه آگهی نشود
            if (isExcludedCellularOrTunnelInterface(lowerName)) continue

            for ((host, isSiteLocal) in iface.ipv4Addresses) {
                if (host.isBlank() || host.startsWith("127.") || host.startsWith("169.254.")) continue
                val hotspot = isLikelyHotspot(lowerName, host)
                val score = computePriorityScore(lowerName, host, isSiteLocal, hotspot)
                candidates += LocalIpv4Candidate(
                    interfaceName = iface.name,
                    hostAddress = host,
                    isSiteLocal = isSiteLocal,
                    isHotspotInterface = hotspot,
                    priorityScore = score
                )
            }
        }

        val sorted = candidates.sortedWith(
            compareByDescending<LocalIpv4Candidate> { it.priorityScore }
                .thenBy { it.interfaceName }
                .thenBy { it.hostAddress }
        )
        val best = sorted.firstOrNull()
        return if (best != null) {
            LocalNetworkStatus(
                primaryIpv4 = best.hostAddress,
                interfaceName = best.interfaceName,
                isHotspotLikely = best.isHotspotInterface,
                candidates = sorted,
                guidanceFa = null
            )
        } else {
            LocalNetworkStatus(
                primaryIpv4 = null,
                interfaceName = null,
                isHotspotLikely = false,
                candidates = emptyList(),
                guidanceFa = NO_LOCAL_NETWORK_GUIDANCE_FA
            )
        }
    }

    private fun isExcludedCellularOrTunnelInterface(lowerName: String): Boolean {
        return lowerName.startsWith("rmnet") ||
            lowerName.startsWith("ccmni") ||
            lowerName.startsWith("pdp") ||
            lowerName.startsWith("tun") ||
            lowerName.startsWith("tap") ||
            lowerName.startsWith("ppp") ||
            lowerName.startsWith("dummy")
    }

    private fun isLikelyHotspot(lowerName: String, host: String): Boolean {
        if (lowerName.startsWith("ap") ||
            lowerName.startsWith("swlan") ||
            lowerName.startsWith("softap") ||
            lowerName.startsWith("tether") ||
            lowerName == "wlan1" ||
            lowerName == "wlan2"
        ) {
            return true
        }
        return host.startsWith("192.168.43.") ||
            host.startsWith("192.168.49.") ||
            host.startsWith("192.168.137.")
    }

    private fun computePriorityScore(
        lowerName: String,
        host: String,
        isSiteLocal: Boolean,
        isHotspot: Boolean
    ): Int {
        var score = 0
        if (isHotspot) score += 100
        if (lowerName.startsWith("wlan") || lowerName.startsWith("wifi")) score += 70
        if (lowerName.startsWith("eth")) score += 50
        if (isSiteLocal) score += 30
        if (host.startsWith("192.168.")) score += 15
        return score
    }

    companion object {
        const val NO_LOCAL_NETWORK_GUIDANCE_FA: String =
            "شبکه محلی وای‌فای یا هات‌اسپات شناسایی نشد. به یک وای‌فای مشترک وصل شوید، هات‌اسپات را روشن کنید یا حالت بلوتوث را انتخاب کنید."

        fun readSystemNetworkInterfaces(): List<RawNetworkInterfaceInfo> {
            val result = mutableListOf<RawNetworkInterfaceInfo>()
            val enumeration = NetworkInterface.getNetworkInterfaces() ?: return emptyList()
            while (enumeration.hasMoreElements()) {
                val iface = enumeration.nextElement()
                val isUp = runCatching { iface.isUp }.getOrDefault(false)
                val isLoopback = runCatching { iface.isLoopback }.getOrDefault(true)
                val addrs = mutableListOf<Pair<String, Boolean>>()
                val inetAddrs = iface.inetAddresses
                while (inetAddrs.hasMoreElements()) {
                    val addr = inetAddrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val host = addr.hostAddress ?: continue
                        addrs += host to addr.isSiteLocalAddress
                    }
                }
                if (addrs.isNotEmpty()) {
                    result += RawNetworkInterfaceInfo(
                        name = iface.name.orEmpty(),
                        isUp = isUp,
                        isLoopback = isLoopback,
                        ipv4Addresses = addrs
                    )
                }
            }
            return result
        }
    }
}
