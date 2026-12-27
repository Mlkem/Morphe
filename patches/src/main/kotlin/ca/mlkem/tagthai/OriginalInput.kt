package ca.mlkem.tagthai

import app.morphe.patcher.patch.BytecodePatchContext
import com.android.tools.smali.dexlib2.Opcode

private const val GUARD = "Ltech/ainu/security/appguard/AinuAppGuard;"

internal fun BytecodePatchContext.requireOriginalVersion() {
    check(packageMetadata.packageName == "com.thaidigitalplatform.tagthai" &&
        packageMetadata.versionName == "4.25.1" && packageMetadata.versionCode == "4251001") {
        "Requires original TAGTHAi 4.25.1 (4251001). Other versions are not verified."
    }
    // Read immutable definitions so validation does not relocate protected SDK
    // classes into the generated DEX. Also reject the old early-return patch.
    val sdk = classDefBy(GUARD).methods.single { it.name == "onAccessibilityAction" }
    val state = classDefBy("Lio/flutter/view/b;").methods.single { it.name == "onAccessibilityStateChanged" }
    check(sdk.implementation!!.instructions.first().opcode == Opcode.CONST_STRING &&
        state.implementation!!.instructions.first().opcode == Opcode.IGET_OBJECT) {
        "Previously patched TAGTHAi detected. Select the original 4.25.1 archive, not the installed/patched APK."
    }
}
