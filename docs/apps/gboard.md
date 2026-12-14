# Gboard: disable floating and one-handed modes

**Disable Gboard floating and one-handed modes** is an optional patch for stock
Gboard. Select it alongside your normal Gboard patches, including the GboardWu
patches, in the same Morphe run. It also works by itself. It prevents automatic activation,
manual Floating/One-handed requests and restored state for either mode. It also
suppresses the long-press popup containing one-handed mode, including Enter. Both left- and right-handed
layouts are blocked; normal and split layouts are preserved.
The separate accessory panel and Floating Web Search feature are outside its scope.

## Input and installation

- Package: `com.google.android.inputmethod.latin`
- **Gboard 18.8.4 ARM64 release** (`18.8.4.1022711984-release-arm64-v8a`, code `176125094`). Select the Google-signed standalone APK for Android 8+ (SHA-256 `0c2da69d8ec8bbbd6ac765f1946048eaa74184ffa1993d4eea62dc1bfcb6af8c`). The rebuilt keyboard passed 49 saved-mode combinations, 11 requested modes, four shortcut cases and 144 popup cases. All eight modified methods passed type checks. Assets, native libraries and unrelated method bodies were preserved. Phone testing is pending.
- **Gboard 18.8.3 ARM64 release** (`18.8.3.1022711984-release-arm64-v8a`, version code `176125038`). Select the complete Google-signed XAPK for Android 12L+ (SHA-256 `5742da35fb6c7258bb673261c4085bc214c328385787402c2fd92f94209eefba`) or the standalone APK for Android 8+ (SHA-256 `d328f3d6a73651af9db543ae278123da9f35ff481d7dafb83cdd82b4ac092f3b`). Both rebuilt APKs passed 49 saved-mode combinations, 11 requested modes and 144 popup cases. The XAPK retained all 146 assets and 18 native libraries from its nine APKs.
- Earlier stable ARM64 APK: `18.6.10.1002251336-release-arm64-v8a` (176072158). Morphe Desktop applied the patch and rebuilt the APK. The emitted mode resolver passed all 49 saved/temporary mode combinations. SHA-256: `33fab2a798df5d231ca409824cd4b4c5c44ca1d7d7afde69e3e89e730992313f`. Phone testing is pending.
- Earlier ARM64 full APKs: `18.6.7.1002251336-release-arm64-v8a` (176071990) and `18.5.4.993608717-release-arm64-v8a` (176049702). [18.6.7 download](https://www.apkmirror.com/apk/google-inc/gboard/gboard-the-google-keyboard-18-6-7-1002251336-release/)
- The **18.8.2 beta** target is the complete Google-signed ARM64 APKM for Android 12L+ (`18.8.2.1022711984-beta-arm64-v8a`, version code `176124990`, SHA-256 `799493298183b31fc3a788c1d6c9fc209d534b852184abf40185e02158fe2237`). Select the APKM itself. Morphe merged the base, four features and six density splits. The rebuilt keyboard passed 49 saved-mode cases, 11 requested modes and 144 popup cases. Phone typing remains untested. [18.8.2 beta variants](https://www.apkmirror.com/apk/google-inc/gboard/gboard-the-google-keyboard-18-8-2-1022711984-release/)
- Earlier beta input: `18.8.0.1022711984-beta-arm64-v8a` (176124766), Android 8+. Use the full nodpi ARM64 APK. SHA-256 `d1406caa270011aaea2a58bf828a3ffd94a58927a53688dc7bcd26e537c4d34b`. [Original 18.8.0 beta APK](https://www.apkmirror.com/apk/google-inc/gboard/gboard-the-google-keyboard-18-8-0-1022711984-release/gboard-the-google-keyboard-18-8-0-1022711984-beta-arm64-v8a-android-apk-download/)
- Morphe Desktop rebuilt the 18.8.0 beta APK. Desktop checks covered 49 restored-mode combinations, 11 requested modes and 144 long-press menu cases. On-device behavior and composition with third-party patches on the beta still need testing.
- Use the original Google-signed Gboard APK, before applying other patches.

1. Refresh **mlkemac patches** and select a version that lists your Gboard build. Enable **Experimental app versions** if the target is hidden.
2. Select the original stock Gboard package. For split releases, select the entire XAPK or APKM.
3. Keep your usual Gboard patches selected and also select **Disable Gboard
   floating and one-handed modes** from this source.
4. Patch and install once. For an in-place GboardWu update, keep the same package
   rename and Morphe APK signing key as your existing installation.
5. Test normal Enter/Send, holding Enter (no one-handed shortcut), other
   long-press actions, left/right one-handed selection, Floating-button taps, rotation,
   split-screen and reopening the keyboard after a reboot.

Google-signed stock Gboard cannot be updated in place with a different signing
key. Use your usual Package Rename patch when installing a patched copy alongside
stock Gboard. This add-on does not rename the app itself.

A long-press menu containing one-handed mode is suppressed as a whole, including
its alternate Send item. Normal Enter/Send taps and unrelated long-press menus
remain available. Toolbar shortcuts may
remain visible, but a request for a one-handed or floating layout resolves to
the normal docked keyboard. To undo, repatch the original APK
with the same other patches and omit this option.

## Composition and verification

For the 18.8.3 release XAPK, Morphe Desktop applied the add-on together with all 46 Gboard Patches v5.0.0-dev.1 options and all seven Gboard Rambler Enhancements v2.0.0-dev.2 options. The combined APK passed the mode and popup checks against an APK built with just those two sources. With Gboard Patches v5.0.0-dev.2, both bundle orders also passed and produced identical APK entries. Phone testing is pending.

This uses Morphe's normal bytecode patch API. It modifies eight methods through
Morphe's shared method model, without pinning a complete DEX hash, DEX file number
or byte offset. Preflight checks validate the reviewed 18.5.4 method signatures,
references and register layouts before editing. Existing logging and mode
selection logic remain; one-handed mode (2) and floating mode (3) become normal
docked mode (1).
The one-handed eligibility check also returns false for both input states.
The shortcut-state provider directly returns zero, suppressing the
`SHOW_ONE_HANDED_MODE_SWITCH` flag used by the resource mappings to merge the
one-handed LONG_PRESS action into Enter and other keys. The four one-handed
action definitions and all twelve guarded mappings across eleven resource files
were traced in the stock APK; normal key actions and resources remain unchanged.
The two SoftKeyDef action lookups also reject a resolved LONG_PRESS action
containing keycode -10057. This checks the final action after merging or loading
cached metadata, without relying on the visibility flag. Both exact and fallback
lookups are filtered, and the availability query uses the exact lookup.
Other patch sources can modify unrelated methods in the same classes.

The input used for verification has SHA-256
`0bbc448e570f4042692c850f8b5a19458e009d245c5f099bff3c0415574c2402`.
Its APK signature verifies with Google's signing certificate lineage.
Verified against the actual APK outputs:

- This patch alone on stock Gboard: passed.
- All 45 named Gboard Patches v4.2.0-dev.2 options plus this add-on: passed,
  with the bundle order tested both ways, including Package Rename.
- 49 saved/temporary combinations, 11 requested modes, floating gates and both
  one-handed eligibility inputs: passed.
- Shortcut visibility for null/non-null keyboard and editor inputs: passed.
- 144 resolved-action cases with one-handed entries first, last, in the middle,
  repeated or absent; normal presses and fallback behavior retained: passed.
- Register/type analysis of the eight changed methods: passed.
- Every other method body, resource and native library matches its baseline.
- Duplicate-class and full-instruction decoding checks: passed.
- Reapplication and unexpected mode-resolver layouts fail without an output APK.

See [the verification harness](../../tests/gboard/README.md).

This remains beta pending Android runtime testing on a phone.
