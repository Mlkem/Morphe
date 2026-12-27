package ca.mikem.pushpress.patches

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.SupportedAbi

internal object Constants {
    val psp3Builds = mapOf("3.49.0" to "1850708354", "3.48.0" to "1850606950")
    val PSP3 = Compatibility(
        name = "PSP3", packageName = "com.pushpress.psp3",
        apkFileType = ApkFileType.XAPK,
        targets = psp3Builds.map { (version, code) ->
            AppTarget(version = version, isExperimental = true,
                description = "PSP3 build $code. Signed-in Workouts testing pending.")
        }
    )
    val PUSH_PRESS_MEMBERS = Compatibility(
        name = "PushPress Members",
        packageName = "com.pushpress.memberportal",
        apkFileType = ApkFileType.XAPK,
        appIconColor = 0x111111,
        targets = listOf(
            AppTarget(version = "3.49.0", versionCodes = mapOf(SupportedAbi.ARM64_V8A to 1850681661),
                isExperimental = true, description = "ARM64 rebuild verified. Signed-in Workouts test pending."),
            AppTarget(version = "3.48.0", isExperimental = true,
                description = "Members only. Build and signed-in testing pending."),
            AppTarget(
                version = "3.47.0", isExperimental = true,
                description = "Build 1850442830 was verified on ARM64 and 32-bit ARM. Select the original XAPK for your device. Class selection on a signed-in phone still needs testing."
            ),
            AppTarget(
                version = "3.46.0",
                isExperimental = true,
                description = "Google Play release. Patching the original 3.46.0 XAPK and selecting CrossFit on a phone still need verification."
            ),
            AppTarget(version = "3.45.0", isExperimental = true),
            AppTarget(version = "3.44.0", isExperimental = true),
            AppTarget(version = "3.42.0", isExperimental = true)
        )
    )
}
