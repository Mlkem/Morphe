# App updates beta

Add the [remote source](https://raw.githubusercontent.com/Mlkem/Morphe/dev/beta/app-updates/patches-bundle.json) in Morphe under **Sources → + → Remote** and enable **Experimental app versions**. Pick this source's patches when patching the original complete APK set. For a local import, use [mlkemac-app-updates-1.0.0-beta.1.mpp](mlkemac-app-updates-1.0.0-beta.1.mpp).

| Tested ARM64 app | Build | Verified patch selection |
| --- | --- | --- |
| Walmart Canada 26.41.4 | 26410415 | All 15 Walmart patches applied together, including Patch Tools, price history, stock availability and Aeroplan. The optional Remove Shop patch is off by default. |
| Music League 2.0.0 | 515 | Disable ad SDK manifest components and Hide tab bar ad banner and reserved space. The native tab-bar placement calls both patched layout methods. |
| PushPress Members 3.49.0 | 1850681661 | Workouts: force CrossFit class. |
| Anker eufy 6.1.40_33274 | 33274 | Hide Discover, Smart and Shop, hide promotions, and auto-confirm mobile-data streaming. Use all splits, including the feature asset pack. Each option is independent. |
| GPS Emulator 3.44 | 344 | Disable Play Store updates. |
| Open With 1.5 | 23 | Disable Play Store updates. |

Morphe Desktop rebuilt the listed combinations. Signed-in app behavior and camera streaming still need device testing. The main collection has its own release feed. [Validation details](validation.json).
