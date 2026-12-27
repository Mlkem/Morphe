package ca.mlkem.tagthai

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.patch.*
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction

private const val BRIDGE = "Lio/flutter/view/j;"

private data class TextTarget(val versionCode: String, val channelType: String)
private val textTargets = mapOf(
    "4.26.3" to TextTarget("4263001", "LW4/s;"),
    "4.26.2" to TextTarget("4262001", "LW4/s;"),
    "4.26.1" to TextTarget("4261001", "Lu4/j;"),
    "4.25.1" to TextTarget("4251001", "LB3/k;"),
)
private val textVersions = Compatibility(
    packageName = "com.thaidigitalplatform.tagthai", name = "TAGTHAi",
    apkFileType = ApkFileType.APKM,
    targets = textTargets.keys.map { AppTarget(version = it, isExperimental = true, minSdk = 28) }
)

val selectText = bytecodePatch(
    name = "Select TAGTHAi text",
    description = "Adds a movable Select text button and a native copy/select panel for visible " +
        "Flutter accessibility text. Requests semantics only after tapping Select text; no system accessibility " +
        "service is needed. Does not add inline selection or OCR. Phone testing pending.",
    default = false
) {
    dependsOn(ca.mlkem.updates.startupUpdates)
    compatibleWith(textVersions)
    extendWith("extensions/tagthai-text.mpe")
    execute {
        val version = packageMetadata.versionName
        val textTarget = textTargets[version]
        check(packageMetadata.packageName == textVersions.packageName && textTarget != null &&
            packageMetadata.versionCode == textTarget.versionCode) { "Unsupported TAGTHAi text selection input." }
        if (version == "4.25.1") requireOriginalVersion()
        val channelType = textTarget.channelType
        val constructor = Fingerprint(definingClass = BRIDGE, name = "<init>", returnType = "V",
            parameters = listOf("Landroid/view/View;", channelType,
                "Landroid/view/accessibility/AccessibilityManager;", "Landroid/content/ContentResolver;",
                "Lio/flutter/plugin/platform/o;")).method
        val update = Fingerprint(definingClass = "Lio/flutter/view/a;", name = "a", returnType = "V",
            parameters = listOf("Ljava/nio/ByteBuffer;", "[Ljava/lang/String;", "[Ljava/nio/ByteBuffer;")).method
        check(constructor.implementation!!.registerCount == 12 &&
            constructor.instructions.last().opcode == Opcode.RETURN_VOID &&
            constructor.instructions.none { (it as? ReferenceInstruction)?.reference.toString().contains("Lca/mlkem/tagthai/") })
        check(update.implementation!!.registerCount == 22 && update.instructions.count { it.opcode == Opcode.RETURN_VOID } == 1 &&
            update.instructions.last().opcode == Opcode.RETURN_VOID &&
            update.instructions.none { (it as? ReferenceInstruction)?.reference.toString().contains("Lca/mlkem/tagthai/") })
        val bridgeFields = classDefBy(BRIDGE).fields
        check(bridgeFields.any { it.name == "g" && it.type == "Ljava/util/HashMap;" } &&
            bridgeFields.any { it.name == "w" && it.type == "Lio/flutter/view/b;" })
        val nodeFields = classDefBy("Lio/flutter/view/g;").fields
        check(nodeFields.any { it.name == "c" && it.type == "I" } &&
            nodeFields.any { it.name == "O" && it.type == "Lio/flutter/view/g;" })
        // Register the button without changing Flutter accessibility state.
        // The original state listener remains byte-for-byte unchanged.
        constructor.addInstructions(constructor.instructions.count() - 1, """
            iget-object v0, p0, $BRIDGE->a:Landroid/view/View;
            iget-object v1, p0, $BRIDGE->g:Ljava/util/HashMap;
            iget-object v2, p0, $BRIDGE->w:Lio/flutter/view/b;
            invoke-static {v0, p0, v1, v2}, Lca/mlkem/tagthai/TextSelection;->attach(Landroid/view/View;Landroid/view/accessibility/AccessibilityNodeProvider;Ljava/util/Map;Landroid/view/accessibility/AccessibilityManager${'$'}AccessibilityStateChangeListener;)V
        """.trimIndent())
        // Notify only after a complete semantics update, avoiding stale text
        // retained from a previous screen while semantics were disabled.
        update.addInstructions(update.instructions.count() - 1, """
            move-object/from16 v0, p0
            iget-object v0, v0, Lio/flutter/view/a;->a:Ljava/lang/Object;
            check-cast v0, $BRIDGE
            invoke-static {v0}, Lca/mlkem/tagthai/TextSelection;->onSemanticsUpdated(Landroid/view/accessibility/AccessibilityNodeProvider;)V
        """.trimIndent())
    }
}
