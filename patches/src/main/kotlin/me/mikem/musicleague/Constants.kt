package me.mikem.musicleague

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.SupportedAbi

private fun musicLeague(vararg supported: AppTarget) = Compatibility(
    name = "Music League",
    packageName = "com.musicleague.app",
    apkFileType = ApkFileType.XAPK,
    appIconColor = 0x9E00C4,
    targets = supported.toList(),
)

val MUSIC_LEAGUE = musicLeague(AppTarget(version = "1.4.9"), AppTarget(version = "1.4.11", isExperimental = true))

private val nativeTarget = AppTarget(
    version = "2.0.0", versionCodes = mapOf(SupportedAbi.ARM64_V8A to 515), isExperimental = true
)
internal val MUSIC_LEAGUE_NATIVE = musicLeague(nativeTarget)
internal val MUSIC_LEAGUE_ALL = MUSIC_LEAGUE.including(nativeTarget)
