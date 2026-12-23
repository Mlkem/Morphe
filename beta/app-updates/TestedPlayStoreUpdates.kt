package ca.mlkem.appupdates

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.SupportedAbi
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patches.all.misc.updates.disablePlayStoreUpdatesPatch

// Universal patches do not contribute app-specific targets to Manager's update cards.
@Suppress("unused")
val testedPlayStoreUpdatesPatch = bytecodePatch(
    name = "Disable Play Store updates for tested app versions",
    description = "Applies the optional Disable Play Store updates patch to the listed ARM64 builds.",
    default = false
) {
    compatibleWith(
        Compatibility(
            name = "GPS Emulator",
            packageName = "com.rosteam.gpsemulator",
            apkFileType = ApkFileType.APKM,
            targets = listOf(AppTarget(version = "3.44", versionCodes = mapOf(SupportedAbi.ARM64_V8A to 344), isExperimental = true))
        ),
        Compatibility(
            name = "Open With",
            packageName = "com.openwith.app",
            apkFileType = ApkFileType.XAPK,
            targets = listOf(AppTarget(version = "1.5", versionCodes = mapOf(SupportedAbi.ARM64_V8A to 23), isExperimental = true))
        )
    )
    dependsOn(disablePlayStoreUpdatesPatch)
}
