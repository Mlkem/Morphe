package ca.mlkem.tagthai

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.patch.*
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction35c
import com.android.tools.smali.dexlib2.iface.instruction.*
import com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction35c
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference

private const val MAIN = "Lcom/thaidigitalplatform/tagthai/MainActivity;"
private const val RESULT = "Ltech/ainu/security/appguard/enum/AccessibilityResult;"
private val target = Compatibility(
    packageName = "com.thaidigitalplatform.tagthai", name = "TAGTHAi",
    description = "Original 4.25.1 (4251001), including its device splits. Phone testing pending.",
    apkFileType = ApkFileType.APKM,
    targets = listOf(AppTarget(version = "4.25.1", isExperimental = true, minSdk = 28))
)

val allowAccessibility = bytecodePatch(
    name = "Allow TAGTHAi accessibility apps",
    description = "Normalizes the local accessibility result after AppGuard completes its check. " +
        "Intended for accessibility services installed from any source. Other sideloaded-app " +
        "restrictions and server Play Integrity checks are not bypassed. Phone testing pending.",
    default = false
) {
    dependsOn(ca.mlkem.updates.startupUpdates)
    compatibleWith(target)
    execute {
        requireOriginalVersion()
        val method = Fingerprint(definingClass = "LQ8/r;", name = "invoke",
            parameters = listOf("Ljava/lang/Object;", "Ljava/lang/Object;"), returnType = "Ljava/lang/Object;",
            strings = listOf("accessibility", "accessibilityList", "onAccessibilityAction = ")).method
        val code = method.instructions.toList()
        check(method.implementation!!.registerCount == 11 && code[2].opcode == Opcode.PACKED_SWITCH &&
            code[3].opcode == Opcode.CHECK_CAST && (code[3] as ReferenceInstruction).reference.toString() == RESULT &&
            code[4].opcode == Opcode.CHECK_CAST && code[5].opcode == Opcode.SGET) {
            "Accessibility callback differs from the original APK; refusing a partial patch."
        }
        check(classDefBy(RESULT).fields.any { it.name == "DISABLE" && it.type == RESULT })
        // Preserve the SDK call and its timing/side effects. This synthetic class
        // also handles file errors: edit only the accessibility switch branch.
        method.addInstructions(5, """
            sget-object p1, $RESULT->DISABLE:$RESULT
            new-instance p2, Ljava/util/ArrayList;
            invoke-direct {p2}, Ljava/util/ArrayList;-><init>()V
        """.trimIndent())
    }
}

val allowScreenshots = bytecodePatch(
    name = "Allow TAGTHAi screenshots",
    description = "Clears FLAG_SECURE at TAGTHAi's three identified window-control sites. " +
        "Allows screenshots and may expose previews in Recents. Screen-recording detection " +
        "and protected third-party screens are not changed. Phone testing pending.",
    default = false
) {
    dependsOn(ca.mlkem.updates.startupUpdates)
    compatibleWith(target)
    execute {
        requireOriginalVersion()
        val methods = listOf(
            Fingerprint(definingClass = MAIN, name = "k", parameters = emptyList(),
                returnType = "V", strings = listOf("validation")).method,
            Fingerprint(definingClass = MAIN, name = "onWindowFocusChanged",
                parameters = listOf("Z"), returnType = "V").method,
            Fingerprint(definingClass = "LB9/a;", name = "onMethodCall",
                parameters = listOf("LS7/o;", "LS7/q;"), returnType = "V",
                strings = listOf("secure", "open")).method
        )
        // Validate every site before editing any method. These calls use exactly
        // FLAG_SECURE, so clear that flag instead of changing unrelated flags.
        val sites = methods.map { method ->
            val matches = method.instructions.withIndex().filter {
                (it.value as? ReferenceInstruction)?.reference.toString() in setOf(
                    "Landroid/view/Window;->setFlags(II)V", "Landroid/view/Window;->addFlags(I)V")
            }.toList()
            check(matches.size == 1) { "Unexpected screenshot-control method: $method" }
            val site = matches.single()
            val call = site.value as Instruction35c
            check(call.opcode == Opcode.INVOKE_VIRTUAL &&
                (call.registerCount == 2 || call.registerD == call.registerE))
            val flagLoads = method.instructions.take(site.index).filter {
                it is NarrowLiteralInstruction && it.narrowLiteral == 8192 &&
                    (it as? OneRegisterInstruction)?.registerA == call.registerD
            }.toList()
            check(flagLoads.size == 1) { "Expected one FLAG_SECURE load in $method" }
            Triple(method, site.index, call)
        }
        sites.forEach { (method, index, call) ->
            method.implementation!!.replaceInstruction(index, BuilderInstruction35c(
                Opcode.INVOKE_VIRTUAL, 2, call.registerC, call.registerD, 0, 0, 0,
                ImmutableMethodReference("Landroid/view/Window;", "clearFlags", listOf("I"), "V")
            ))
        }
    }
}
