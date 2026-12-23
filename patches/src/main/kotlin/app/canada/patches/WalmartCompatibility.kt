package app.canada.patches

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.patch.BytecodePatchContext
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.extensions.InstructionExtensions.removeInstructions

/** Baseline 26.41.2 mappings. Later builds override the symbols that moved. */
private val types2641 = mapOf(
    "LCH/b;" to "LwI/a;", "LYh0/l;" to "Lpl0/j;", "LbT/b;" to "LwU/d;",
    "Lv51/i;" to "LXa1/j;", "Lb40/p;" to "LV50/q;", "LS30/j;" to "LM50/k;",
    "Lcom/walmart/glass/lists/view/lists/h;" to "Lcom/walmart/glass/lists/view/lists/i;",
    "Lcom/walmart/glass/lists/view/lists/c;" to "Lcom/walmart/glass/lists/view/lists/d;",
    "Lcom/walmart/glass/lists/view/lists/a;" to "Lcom/walmart/glass/lists/view/lists/b;",
    "Le40/e0;" to "LY50/q0;", "LFW0/I0;" to "LY11/L0;", "LJW0/e;" to "Lc21/e;",
    "LFW0/P0;" to "LY11/S0;", "LFW0/R0;" to "LY11/U0;"
)

private val types26414 = mapOf(
    "LCH/b;" to "LxI/b;", "LYh0/l;" to "Lql0/k;", "LbT/b;" to "LxU/c;",
    "Lv51/i;" to "LYa1/j;", "Lb40/p;" to "LW50/r;", "LS30/j;" to "LN50/k;",
    "Le40/e0;" to "LZ50/r0;", "LFW0/I0;" to "LZ11/J0;", "LJW0/e;" to "Ld21/e;",
    "LFW0/P0;" to "LZ11/R0;", "LFW0/R0;" to "LZ11/T0;"
)

context(context: BytecodePatchContext)
internal fun isWalmart2641() = with(context.packageMetadata) {
    (versionName == "26.41.2" && versionCode == "26410201") ||
        (versionName == "26.41.3" && versionCode == "26410311") ||
        (versionName == "26.41.4" && versionCode == "26410415")
}

context(context: BytecodePatchContext)
internal fun canadaType(type: String): String {
    if (!isWalmart2641()) return type
    if (context.packageMetadata.versionName == "26.41.4") return types26414[type] ?: types2641[type] ?: type
    if (context.packageMetadata.versionName == "26.41.3") {
        when (type) {
            "LYh0/l;" -> return "Lpl0/i;"
            "LbT/b;" -> return "LwU/c;"
        }
    }
    return types2641[type] ?: type
}

context(context: BytecodePatchContext)
internal fun canadaFingerprint(definingClass: String, name: String, parameters: List<String>, returnType: String): Fingerprint {
    if (!isWalmart2641()) return Fingerprint(definingClass=definingClass, name=name, parameters=parameters, returnType=returnType)
    val version = context.packageMetadata.versionName
    val latest = version == "26.41.4"
    var targetName = name
    var targetParameters = parameters.map { canadaType(it) }
    when (definingClass) {
        "LCH/b;" -> if (name == "g") targetName = "h"
        "LbT/b;" -> if (name == "f") targetName = "n"
        "Landroidx/recyclerview/widget/z;" -> targetName = when(name) { "w" -> "y"; "x" -> "z"; else -> name }
        "Lcom/walmart/glass/integration/root/RootActivity;" -> if (name == "E") targetName = if (latest) "O" else "P"
        "Lcom/walmart/glass/lists/view/lists/h;" -> if (name == "H") targetName = if (latest) "S" else "U"
        "Lcom/walmart/glass/ui/product/tile/GridProductTileView;" -> if (name == "B1") {
            targetName = if (latest) "T1" else "S1"
            targetParameters = listOf(definingClass) + targetParameters + listOf(when (version) {
                "26.41.4" -> "Lx21/l0;"
                "26.41.3" -> "Lw21/k0;"
                else -> "Lw21/j0;"
            }, "I")
        }
        "Lcom/walmart/glass/ui/product/tile/LargeListProductTileView;" -> if (name == "z1") {
            targetName = when (version) {
                "26.41.4" -> "P1"
                "26.41.3" -> "O1"
                else -> "N1"
            }
            targetParameters = targetParameters.map { if (it == "Ljava/util/Map;") "Ljava/util/LinkedHashMap;" else it }
        }
    }
    return Fingerprint(definingClass=canadaType(definingClass), name=targetName, parameters=targetParameters, returnType=canadaType(returnType))
}

/** Shared dependency: select runtime accessors before any selected feature executes. */
internal val walmartCompatibility = bytecodePatch {
    extendWith("extensions/canada.mpe")
    execute {
        // The original 26.31 archive was inspected at code 26310017. Version
        // names are reused across APK variants, so fail closed on the code too.
        check(packageMetadata.packageName == "ca.walmart.ecommerceapp" &&
            ((packageMetadata.versionName == "26.31" && packageMetadata.versionCode == "26310017") ||
             isWalmart2641())) {
            "Requires original Walmart Canada 26.31 (26310017), 26.41.2 (26410201), 26.41.3 (26410311) or 26.41.4 (26410415). Do not force other builds."
        }
        if (isWalmart2641()) {
            val latest = packageMetadata.versionName == "26.41.4"
            val browsePrice = if (latest) {
                val priceType = "LA21/r0;"
                val fields = classDefBy(priceType).fields.associate { it.name to it.type }
                check(fields["a"] == "Ljava/lang/String;" && fields["b"] == "Ljava/lang/Double;" &&
                    fields["o"] == "Z" && fields["B"] == "Z") { "Unrecognized browse price section" }
                classDefBy("LZ11/J0;").methods.single {
                    it.returnType == priceType && it.parameterTypes.isEmpty()
                }.name
            } else "N"
            val accessors = mapOf(
                "appVersion" to packageMetadata.versionName, "productGetter" to "p", "checklistItemGetter" to "f",
                "checkedGetter" to "g", "checklistAdapter" to "com.walmart.glass.lists.view.lists.b",
                "collectedAdapter" to (if (latest) "Z50.r0" else "Y50.q0"),
                "browsePriceGetter" to browsePrice, "actionEnum" to (if (latest) "W50.r" else "V50.q"),
                "adapterItemGetter" to "w", "childAdaptersGetter" to "w"
            )
            for ((name, value) in accessors) {
                val method = Fingerprint(definingClass="Lapp/canada/walmart/RuntimeCompatibility;", name=name,
                    parameters=emptyList(), returnType="Ljava/lang/String;").method
                method.removeInstructions(0, method.instructions.size)
                method.addInstructions(0, "const-string v0, \"$value\"\nreturn-object v0")
            }
        }
    }
}
