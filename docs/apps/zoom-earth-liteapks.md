# Zoom Earth 6.3.3 — supplied working LiteAPKs input

The user reports that the supplied **Zoom Earth v6.3.3 (Premium).apk** launches
on the phone. Package `com.neave.zoomearth`, version **6.3.3 (52)**, minimum
API **26**. This is a different input from the original Play split archive.

**Input mismatch identified:** the user reported dev.11 unsuccessful, then
supplied the Manager-generated APK. Its DEX matches the original Play archive
with the old startup patch applied, and it still contains `libpairipcore.so`.
The LiteAPKs input's `classes2.dex` and `classes3.dex` are absent. This output was
not built from the supplied working LiteAPKs base; it does not establish a
failure of the LiteAPKs cleanup path. A phone retest using the correct input is
still pending. [Comparison record](zoom-earth-input-diagnosis.json).

The original archive still showed **Get this app from Play** after dev.10.
The working APK has no `libpairipcore.so`, removes the encrypted VM assets, and
provides restored main-activity lifecycle methods in `classes2.dex`, initialized
by its replacement startup launcher. Simply returning from two licensing methods
does not reproduce those changes. No restored app code is copied into this repo
or distributed inside the patch bundle.

## Apply the patches

1. Refresh the `Mlkem/Morphe` **dev** source and enable prereleases and
   **Experimental app versions**.
2. Start a new patch job and manually select the exact supplied
   **Zoom Earth v6.3.3 (Premium).apk** using **Open APK file**. Do not reuse the
   earlier original ZIP, installed original app, saved original copy or exported
   `Zoom_Earth-v6.3.3-mlkemac_patches-v1.0.0-dev.11.apk`. Updating the patch source
   does not replace the chosen input.
3. Select **Remove LiteAPKS nag** or **Remove Zoom Earth LiteAPKs promotions**.
   Selecting both removes the same two startup calls once. The older name also
   supports the matching 6.1 repack. The popup cleanup works on its own.
4. Build, sign and install with your usual Morphe signing key, then test launch,
   live weather/map loading and resume. A differently signed installed APK cannot
   be updated in place; retain/export wanted app data before replacing it.

| Patch | Effect on this input |
| --- | --- |
| Remove Zoom Earth LiteAPKs promotions | Removes the two promotional calls at the beginning of `MainActivity.onCreate`; retains the real activity initialization and restored lifecycle code. |
| Enable Zoom Earth Pro features | Enables local Pro controls. Restores distinct free/pro tier values, then uses the existing genuine-entitlement expression for paid data routes. |
| Remove Zoom Earth ads | Stops the bundled JavaScript banner controller and signals that the ad footer should collapse. |
| 100 Zoom Earth favourites | Raises both the display and add limits to 100 without deleting stored places. |
| Quiet Zoom Earth prompts | Stops automatic subscription and review prompts. |

Local Pro does not create a subscription or guarantee paid radar/model data or
push delivery. The LiteAPKs JavaScript had changed the `FREE` enum value from
`free` to `pro`; selecting our Pro patch removes that ambiguity. Other feature
patches alone preserve the input's existing tier behavior.

## Exact scope

The cleanup verifies all three original DEX hashes before writing. It replaces
the two six-byte void calls to `Xpk8a.StartGame(Context)` and `com.zx.LB.ll(Activity)`
with NOPs, then repairs the DEX checksums. They trigger a promotional toast/update
thread and a promotional dialog. It changes **12 instruction bytes** and header
checksums only; it neither returns early from `onCreate` nor rebuilds DEX pools.
The promotional classes remain packaged but these two startup calls no longer run.

`classes2.dex`, `classes3.dex`, assets and native libraries match the supplied
input after popup cleanup. Current Morphe builds also add the collection's update
provider and rebuild the manifest and resource table. Feature selections edit
`assets/public/assets/js/app.js`. Both verified JavaScript variants normalize to
the exact original asset hash; unrecognized changes are rejected. The cleanup
rejects the original Play archive, modified DEX files and repeated application.

The supplied APK SHA-256 is
`0c928aedb74a441a8d0189f3f2a40d5c749037ba8e4558e15e6ebd2791eaa6f1`.
Original and comparison APKs, extracted app code and signing keys are not
published. [Validation record](zoom-earth-liteapks-validation.json).

## Verification and phone retest

The December 12 test applied each public popup selection separately and both
together to the supplied 6.3.3 APK. Every output had identical app entries.
Its main DEX matched the independently checked two-call edit from November.
Each selection rejected the stock 6.3.3 archive. Applying the cleanup to an
already cleaned APK also failed before creating an output.

On a fresh Android 15 emulator with networking off, the supplied APK displayed
the LiteAPKs download dialog on first launch. The patched copy opened without
the dialog. After switching away and returning, the same process displayed
Zoom Earth's map controls and its “No connection” message. Live imagery and
physical-phone behavior still need a device test.

To repeat the current bundle check with JDK 21 and Morphe Desktop:

```sh
python3 tests/zoomearth/verify_popup_selections.py "$MORPHE_DESKTOP_JAR" "$COLLECTION_MPP" "$WORKING_LITE_APK" "$STOCK_ZOOM_ARCHIVE"
```

### Historical dev.11 tests

The real-APK harness checks every nonempty combination of the four feature
patches and cleanup: **31 combinations**, reverse execution order, input
rejection and Android signing. It verifies exact preservation of all unrelated
app-entry bytes and all DEX bytes outside the two calls and checksum fields.
The restored lifecycle code is therefore unchanged in the output. JavaScript
checks use the actual emitted asset with mocked native/network boundaries.

These desktop checks do not establish phone compatibility. The supplied failing
output used the original Play input, so the LiteAPKs-based output still needs its
own phone test. Confirm launch, resume, live map and
weather data, absence of the two startup promotions and banner, favourites after
restart, and quiet prompts before approving stable publication.

Reproduce with JDK 21, official Morphe Desktop 2.0.0-dev.4 (Patcher 2.2.0-dev.2),
the working APK, an MPP and the original-archive outputs from
[the feature harness](zoom-earth.md#validation):

```sh
mkdir -p build/zoom-tests
javac -cp "$MORPHE_DESKTOP_JAR" -d build/zoom-tests tests/zoomearth/VerifyZoomEarth.java tests/zoomearth/VerifyZoomStartup.java tests/zoomearth/VerifyZoomLite.java
java -Xmx2g -cp "build/zoom-tests:$MORPHE_DESKTOP_JAR" VerifyZoomLite \
  "$WORKING_LITE_APK" "$COLLECTION_MPP" build/zoom-lite-checks build/zoom-checks
node tests/zoomearth/verify-assets.mjs build/zoom-lite-checks
```

## Copying a patch log

For Morphe Manager 2.4.0-dev.4, enable **Expert mode** in **Settings**. After
patching, tap **Logs** on the result screen, then **Copy** in the bottom bar.
Paste that text with the report. The log screen is also available while patching.
The run's log is not retained across Manager process restarts; if it is gone,
copy the log from the next run. A failed-patching error dialog has its own **Copy**
button for the diagnostics and error.
