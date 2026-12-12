# Wongnai ad cleanup

The opt-in **Disable Wongnai Google ads** patch supports `com.wongnai.android` 12.11.2 (488), 12.11.1 (487) and 12.11.0 (485). On 12.11.2 the rebuilt app skips the five identified Google ad requests and sends photo ads to Wongnai's existing fallback. All 14 original asset and ARM64 library files matched the input. Device testing remains pending. [12.11.2 ARM64 XAPK](https://d.apkpure.net/b/XAPK/com.wongnai.android?versionCode=488&nc=arm64-v8a)

Import this MPP as a local patch bundle, select the original Wongnai
XAPK and enable this patch. It can be used by itself; it already includes the
identified banner, native and interstitial request loaders. The existing
Adobo hosts patch is not required for these six code changes.

This patch checks all five exact Google ad-loader signatures and both photo
entry/fallback signatures before editing. It stops the five request methods
and redirects the photo-ad entry to Wongnai's existing fallback with false.
It refuses other package names/versions or an unexpected method layout.

The original generic Adobo 1.7.0 run reported Google AdMob partially disabled;
its banner/native fingerprints missed the app's obfuscated SDK methods.

Validation: compiled Java + Android DEX. The build and resulting APK are
checked separately for all six changed method bodies. No on-device test has
been performed. Other ad slots may leave empty space; first-party sponsored
restaurant content is outside this patch's scope.

Source is included under source/local/wongnai/patches/WongnaiAdPatch.java.
Build with JDK21 javac --release 8 against the Morphe Desktop 1.19.1 jar, then
D8 --release --min-api 26 with the same jar as classpath. Package classfiles
and classes.dex together with this manifest into an MPP ZIP.
