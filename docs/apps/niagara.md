# Niagara Launcher: Automatic app folders

For the separate **Enable Niagara Pro** option, see [local Pro features](niagara-pro.md).
On **1.16.41 (1647 and 1648)**, **1.16.40 (1646)**, **1.16.39 (1645)** and **1.16.38 (1644)** you can select **Restore Niagara Pro membership** by itself or together with **Automatic app folders**. In Niagara Settings → Niagara Pro, choose **Restore membership** and enter the email linked to your purchase. In the resulting email, long-press **Sign In**, choose **Share link → Restore Niagara Pro → Continue in Niagara**. Niagara completes its normal membership check. If the email service wraps the link, use Niagara search’s `/applink` command and paste the link. [Niagara’s purchase recovery guide](https://help.niagaralauncher.app/article/138-restore-purchase).

Experimental Morphe patch for the **official Niagara Launcher 1.16.41 (1647 and 1648), 1.16.40 (1646), 1.16.39 (1645), 1.16.38 (1644) and 1.16.37 (1643) APKs**.
Build 1648 uses a separate set of folder bindings. Morphe preserved all 69,930 original methods when adding the five folder hooks. The tested APK has SHA-256 `8e788ec9cc58459e614172dce94723afa32c9314003d8b80d396560ff9b050d4`. [Build 1648 on Uptodown](https://niagara-launcher.en.uptodown.com/android/download/1250500775)
On build 1647, the combined build retained all 69,835 original methods. The purchase restoration shortcut continues to use Niagara’s own account flow. [Official 1.16.41 APK](https://github.com/NiagaraLauncher/Niagara-Issues/releases/download/v1.16.41/Niagara_Launcher_v1.16.41-release.apk)

On 1.16.40, Morphe rebuilt automatic folders and purchase restoration individually and together. The combined build retained all 56,919 original methods. On an Android 15 emulator, new apps appeared in their Games and Social folders, an app update kept a single folder, and turning off Games restored its icon while Social stayed sorted. Purchase recovery still requires the original purchase and a working email link. [Official 1.16.40 APK](https://github.com/NiagaraLauncher/Niagara-Issues/releases/download/v1.16.40/Niagara_Launcher_v1.16.40-release.apk) · SHA-256 `c10be8a630bd00537a050510b525dbc105abfb9710da519580f4cd1414ae00cb`.

[Official 1.16.39 APK](https://github.com/NiagaraLauncher/Niagara-Issues/releases/download/v1.16.39/Niagara_Launcher_v1.16.39-release.apk) · SHA-256 `917d65b2dc0cd8ac7c911b948f8e2b20548fdf40fde3478f3b44a24a9ba30032`. Desktop checks passed for folders and membership restoration, individually and together. Phone behavior is unverified.

[Download the official 1.16.38 APK](https://github.com/NiagaraLauncher/Niagara-Issues/releases/download/v1.16.38/Niagara_Launcher_v1.16.38-release.apk)
1.16.38 APK SHA-256: `5418283952b13848eb1891b0f01e3acba98e29d017b933b2e034c99a5df5f0df`.

Select **Automatic app folders**, patch, and install with your existing Morphe signing key.
Back up your Niagara setup before replacing a differently signed installation.
The patch is opt-in and its target remains experimental until tested on a physical phone.

## Behavior

Complete Niagara's initial setup and open Home once. Sorting waits for Niagara's
saved setup state before creating folders. It handles subsequent installations, including
apps installed while Niagara was not running (checked on return to Home). Ordinary
updates do not re-sort existing apps. No always-running service or polling loop.

The patch creates or reuses normal Niagara pop-up folders, places them in Favorites
so they remain reachable with the basic folder feature, then adds the app. It reads
Niagara's persisted folder and Favorites feeds before hiding the standalone app
icon using Niagara's own hidden-app feed. Search still finds hidden apps.

**Settings → Productivity → Auto folders** contains:

- Master automatic-sorting switch.
- Games, Music & Audio, Video, Photography, Social, News & Reading, Maps & Travel,
  Productivity, Accessibility, and Other Apps switches.
- Sort existing apps now (only enabled categories; pinned favorites are preserved).
- Restore automatically hidden icons (also turns sorting off).

Disabling a category restores icons hidden by that category. Folder contents stay
in place. Removing an automatic folder or its Favorites entry, or removing a managed
app from its folder, restores the affected icon after the next native change event
or Home resume. Manually hidden apps and pinned favorite apps are not claimed.
Only the current Android user is handled; work and private profiles are preserved.

Classification uses Android's declared application category, then the legacy game
flag. Truckful's exact label/package suffix is also recognized as a game when that
metadata is absent. **Other Apps** is the explicit fallback; this is not a cloud or
AI classifier and it cannot infer every undeclared app category. No installed-app
list is uploaded for classification. The collection's existing startup-update
checker remains included.

## Implementation and verification

The adapter is pinned to reviewed native methods and fields. It uses Niagara's own
item transaction, native folder entity, observable feed collections, persistence
and relocated coroutine runtime. Compile-only superclass signatures are excluded
from the extension DEX. Automatic folders makes no direct SQL writes or changes
to Pro status; the separate Pro option has its own reviewed hook.

Five hooks: controller creation, native item events, native feed events, Home
resume, and the Productivity settings builder. Wrong package/build and previously
patched hook sites are rejected. Existing original method bodies are preserved.

Commands:

```sh
python3 scripts/test_niagara_logic.py
python3 scripts/test_niagara_apk.py
```

Local verification applied the MPP to the official APK, checked five hook arguments,
parsed every output DEX method, preserved 56,669 original methods and all 1,953
non-manifest/resource-table/non-DEX archive entries, and verified no compile-only
native stub was injected. Category and install-policy regressions cover Truckful,
updates, disabled categories, duplicate processing, favorites, manual hides and
profile isolation. The [Android 15 / API 35 emulator acceptance run](https://github.com/Mlkem/Morphe/actions/runs/44032872368)
passed with synthetic Truckful and Social apps: native folder creation, Favorites
access, persisted hidden icons, restart persistence, app update without duplicate
folders, and the live Games toggle restoring Games icons while Social stays hidden.
The emulator completed Niagara's initial setup through its normal interface.

Physical phone testing, existing large setups, OEM background behavior and future
Niagara versions still require verification. Do not widen version compatibility
without inspecting the replacement APK's native ABI.
