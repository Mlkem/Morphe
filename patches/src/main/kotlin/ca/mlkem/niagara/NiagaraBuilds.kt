package ca.mlkem.niagara

// Niagara shipped two separately obfuscated releases with the same 1.16.41 version name.
internal val niagaraBuilds = mapOf(
    "1.16.43" to setOf("1650"),
    "1.16.42" to setOf("1649"),
    "1.16.41" to setOf("1647", "1648"),
    "1.16.40" to setOf("1646"),
    "1.16.39" to setOf("1645"),
    "1.16.38" to setOf("1644"),
    "1.16.37" to setOf("1643")
)
