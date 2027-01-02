package ca.mlkem.amazon

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.patch.*
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction

private const val PACKAGE = "com.amazon.mShop.android.shopping"
private const val AMAZON_MAIN = "Lcom/amazon/mShop/navigation/MainActivity;"
private const val BRIDGE = "Lca/mlkem/amazon/AeroplanBridge;"
private val versions = listOf("32.21.0.100", "32.20.2.100", "32.20.0.100", "32.19.0.100")

private val resume = Fingerprint(
    definingClass = AMAZON_MAIN, name = "onResume", parameters = emptyList(), returnType = "V",
    accessFlags = listOf(AccessFlags.PROTECTED), strings = listOf("GW.onResume"),
)

val amazonSearchContrast = bytecodePatch(
    name = "Fix Amazon search text contrast",
    description = "Makes Amazon search text and hint text readable in both light and dark themes.",
    default = true,
) {
    compatibleWith(Compatibility(
        name = "Amazon Shopping", packageName = PACKAGE, apkFileType = ApkFileType.APKM,
        appIconColor = 0xFF9900, targets = versions.map { AppTarget(version = it, minSdk = 31, isExperimental = true) },
    ))
    dependsOn(ca.mlkem.updates.startupUpdates)
    execute {
        check(packageMetadata.packageName == PACKAGE && versions.contains(packageMetadata.versionName)) {
            "Requires an original supported Amazon Shopping APKM."
        }
        val method = resume.method
        val implementation = method.implementation ?: throw PatchException("Amazon onResume has no implementation.")
        check(implementation.instructions.none {
            (it as? ReferenceInstruction)?.reference.toString().contains("fixSearchContrast")
        }) { "Amazon search contrast is already applied." }
        val returns = implementation.instructions.withIndex().filter { it.value.opcode == Opcode.RETURN_VOID }
        check(returns.size == 1 && returns.single().index == implementation.instructions.lastIndex) {
            "Amazon MainActivity.onResume no longer matches the reviewed layout."
        }
        method.addInstruction(returns.single().index,
            "invoke-static {p0}, $BRIDGE->fixSearchContrast(Landroid/app/Activity;)V")
    }
}

