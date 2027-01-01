package `in`.koreatech.koin.data.util

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import kotlin.math.ceil

fun Context.isOnDeviceAISupported(): Boolean {
    val activityManager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val memoryInfo = ActivityManager.MemoryInfo()
    activityManager.getMemoryInfo(memoryInfo)

    // Check with availMem need to add new state, TEMPORARILY_UNAVAILABLE
    // After added, switch to availMem for better check logic
    val totalMemoryBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        // If ro.boot.ddr_size is empty, framework may report memory bigger than real.
        // https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android14-release/core/java/android/os/FileUtils.java#1310
        // e.g. Report 6GB device as 8GB
        memoryInfo.advertisedMem
    } else {
        memoryInfo.totalMem
    }

    val totalMemory = ceil(totalMemoryBytes / 1_000_000_000.0).toInt()

    // We use gemma4-e2b, which use ~3GB on each summary.
    // Run this on devices with memory under 4GB may fail. So let's set minimum memory to 6GB
    if (totalMemory < 6) return false

    if (Build.DEVICE in unsupportedDevices) return false

    return true
}

// Confirmed unsupported devices
private val unsupportedDevices: List<String> = listOf(
    "angler" // Huawei Nexus 6P
)
