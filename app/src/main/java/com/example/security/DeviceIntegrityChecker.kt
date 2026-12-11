package com.example.security

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import java.io.File
import java.security.MessageDigest

enum class IntegrityFlagCategory(val label: String) {
    ROOT_INDICATORS("Root / Su Detected"),
    EMULATOR_ENVIRONMENT("Emulator Detected"),
    VIRTUAL_SPACE("Virtual / Dual Space")
}

data class DeviceIntegrityResult(
    val isCompromised: Boolean,
    val flaggedCategories: List<IntegrityFlagCategory>,
    val signals: List<String>,
    val androidDeviceId: String
)

/**
 * Play-Policy compliant, zero-intrusive-permission Device Integrity & Fair Play utility.
 * Checks for:
 *  a) Root indicators (su binaries, Magisk/Superuser packages, test-keys build tags)
 *  b) Emulator & Virtual Space environments (BlueStacks, Nox, LDPlayer, Parallel Space, Dual Space)
 * Uses app-scoped Settings.Secure.ANDROID_ID (no READ_PHONE_STATE) and targeted <queries> (no QUERY_ALL_PACKAGES).
 */
object DeviceIntegrityChecker {

    private val suBinaryPaths = listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/su/bin/su",
        "/system/su",
        "/system/bin/.ext/.su",
        "/system/usr/we-need-root/su-backup",
        "/system/xbin/mu",
        "/data/local/su",
        "/data/local/bin/su",
        "/data/local/xbin/su",
        "/system/sd/xbin/su",
        "/system/app/Superuser.apk",
        "/sbin/.magisk"
    )

    private val rootPackages = listOf(
        "com.topjohnwu.magisk",
        "eu.chainfire.supersu",
        "com.koushikdutta.superuser",
        "com.noshufou.android.su",
        "com.thirdparty.superuser",
        "com.kingroot.kinguser"
    )

    private val emulatorPackages = listOf(
        "com.bluestacks.appmart",
        "com.bluestacks.settings",
        "com.bignox.appcenter",
        "com.ldmnq.launcher3"
    )

    private val virtualSpacePackages = listOf(
        "com.lbe.parallel.intl",
        "com.lbe.parallel.intl.arm64",
        "com.ludashi.dualspace",
        "com.excelliance.dualaid",
        "com.polestar.super.clone",
        "io.va.exposed"
    )

    private val virtualPathSignatures = listOf(
        "parallel",
        "dualspace",
        "dualaid",
        "virtual",
        "lbe",
        "ludashi",
        "excelliance",
        "super.clone",
        "va.exposed",
        "999/"
    )

    private val emulatorFiles = listOf(
        "/dev/socket/qemud",
        "/dev/qemu_pipe",
        "/system/lib/libc_malloc_debug_qemu.so",
        "/sys/qemu_trace",
        "/system/bin/qemu-props",
        "/dev/vboxguest",
        "/dev/vboxuser",
        "/system/bin/nox-prop",
        "/system/bin/ttVM-prop",
        "/system/bin/bstfolderd"
    )

    fun evaluate(context: Context): DeviceIntegrityResult {
        val categories = linkedSetOf<IntegrityFlagCategory>()
        val signals = mutableListOf<String>()

        // 1. Root checks: test-keys build tags, su binaries, known root manager packages
        val buildTags = Build.TAGS.orEmpty()
        if (buildTags.contains("test-keys", ignoreCase = true)) {
            categories.add(IntegrityFlagCategory.ROOT_INDICATORS)
            signals.add("Build tags contain test-keys")
        }

        val detectedSu = suBinaryPaths.firstOrNull { path ->
            runCatching { File(path).exists() }.getOrDefault(false)
        }
        if (detectedSu != null) {
            categories.add(IntegrityFlagCategory.ROOT_INDICATORS)
            signals.add("Root binary detected ($detectedSu)")
        }

        val detectedRootPkg = rootPackages.firstOrNull { isPackageInstalled(context, it) }
        if (detectedRootPkg != null) {
            categories.add(IntegrityFlagCategory.ROOT_INDICATORS)
            signals.add("Root manager installed ($detectedRootPkg)")
        }

        // 2. Emulator checks: Build fingerprints, hardware/product/model/manufacturer signatures, emulator files/packages
        val emulatorReasons = detectEmulatorSignals(context)
        if (emulatorReasons.isNotEmpty()) {
            categories.add(IntegrityFlagCategory.EMULATOR_ENVIRONMENT)
            signals.addAll(emulatorReasons)
        }

        // 3. Virtual Space / Dual Space checks: runtime data path container & known cloner packages
        val filesPath = runCatching { context.filesDir?.absolutePath.orEmpty().lowercase() }.getOrDefault("")
        val matchedVirtualPath = virtualPathSignatures.firstOrNull { sig -> filesPath.contains(sig) }
        if (matchedVirtualPath != null) {
            categories.add(IntegrityFlagCategory.VIRTUAL_SPACE)
            signals.add("App running inside virtual container ($matchedVirtualPath)")
        }

        val detectedVirtualPkg = virtualSpacePackages.firstOrNull { isPackageInstalled(context, it) }
        if (detectedVirtualPkg != null) {
            categories.add(IntegrityFlagCategory.VIRTUAL_SPACE)
            signals.add("Virtual space app detected ($detectedVirtualPkg)")
        }

        return DeviceIntegrityResult(
            isCompromised = categories.isNotEmpty(),
            flaggedCategories = categories.toList(),
            signals = signals.distinct(),
            androidDeviceId = getAppScopedDeviceId(context)
        )
    }

    private fun detectEmulatorSignals(context: Context): List<String> {
        val found = mutableListOf<String>()
        val fp = Build.FINGERPRINT.orEmpty().lowercase()
        val model = Build.MODEL.orEmpty().lowercase()
        val manufacturer = Build.MANUFACTURER.orEmpty().lowercase()
        val brand = Build.BRAND.orEmpty().lowercase()
        val device = Build.DEVICE.orEmpty().lowercase()
        val product = Build.PRODUCT.orEmpty().lowercase()
        val hardware = Build.HARDWARE.orEmpty().lowercase()

        val brandEmulatorMatch = listOf("bluestacks", "nox", "bignox", "ldplayer", "memu", "genymotion")
            .firstOrNull { token ->
                fp.contains(token) || model.contains(token) || manufacturer.contains(token) ||
                    product.contains(token) || hardware.contains(token)
            }
        if (brandEmulatorMatch != null) {
            found.add("Emulator signature ($brandEmulatorMatch)")
        }

        val genericEmulator =
            fp.startsWith("generic") ||
                fp.startsWith("unknown") ||
                fp.contains("vbox") ||
                fp.contains("ranchu") ||
                fp.contains("goldfish") ||
                model.contains("google_sdk") ||
                model.contains("emulator") ||
                model.contains("android sdk built for") ||
                hardware.contains("goldfish") ||
                hardware.contains("ranchu") ||
                hardware.contains("vbox86") ||
                hardware.contains("ttvm_x86") ||
                product.contains("sdk_gphone") ||
                product.contains("google_sdk") ||
                product.contains("emulator") ||
                product.contains("simulator") ||
                product == "sdk" ||
                (brand.startsWith("generic") && device.startsWith("generic"))

        if (genericEmulator) {
            found.add("Virtual hardware build (${Build.MODEL} / ${Build.HARDWARE})")
        }

        val emuFile = emulatorFiles.firstOrNull { path ->
            runCatching { File(path).exists() }.getOrDefault(false)
        }
        if (emuFile != null) {
            found.add("Emulator device node ($emuFile)")
        }

        val emuPkg = emulatorPackages.firstOrNull { isPackageInstalled(context, it) }
        if (emuPkg != null) {
            found.add("Emulator package ($emuPkg)")
        }

        return found
    }

    private fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    @SuppressLint("HardwareIds")
    fun getAppScopedDeviceId(context: Context): String {
        return runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
                ?.trim()
                ?.take(128)
                .orEmpty()
        }.getOrDefault("")
    }

    /**
     * Produces a deterministic, zero-PII Firestore document ID for /blacklistTokens/{tokenId}.
     */
    fun buildBlacklistTokenId(tokenType: String, rawValue: String): String? {
        val normalized = when (tokenType) {
            "whatsapp" -> {
                val digits = rawValue.filter { it.isDigit() }
                if (digits.length >= 10) digits.takeLast(10) else digits
            }
            "upi" -> rawValue.trim().lowercase()
            "device" -> rawValue.trim().lowercase()
            else -> rawValue.trim().lowercase()
        }
        if (normalized.isBlank()) return null

        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$tokenType:$normalized".toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }.take(40)
        return "${tokenType}_$hex"
    }
}
