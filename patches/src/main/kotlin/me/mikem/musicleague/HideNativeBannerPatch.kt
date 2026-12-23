package me.mikem.musicleague

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.util.returnEarly

val hideNativeBanner = bytecodePatch(
    name = "Hide tab bar ad banner and reserved space",
    description = "Hide the native tab bar banner and collapse the page space reserved for it.",
    default = false,
) {
    dependsOn(ca.mlkem.updates.startupUpdates)
    compatibleWith(MUSIC_LEAGUE_NATIVE)
    execute {
        check(packageMetadata.versionName == "2.0.0" && packageMetadata.versionCode == "515") {
            "Expected Music League 2.0.0 build 515"
        }
        for ((name, flags) in listOf("isShown" to 5, "needsPageRoom" to 4)) {
            Fingerprint(definingClass = "Lcom/musicleague/app/ads/BannerVisibilityPolicy;",
                name = name, parameters = List(flags) { "Z" }, returnType = "Z").method.returnEarly(false)
        }
    }
}
