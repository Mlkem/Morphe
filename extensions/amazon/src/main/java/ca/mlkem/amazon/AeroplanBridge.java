package ca.mlkem.amazon;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.drawable.Icon;
import android.graphics.Color;
import android.content.res.Configuration;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import java.util.Collections;

/** Entry point injected into the tested Amazon MainActivity resume method. */
public final class AeroplanBridge {
    private static boolean offered;
    private AeroplanBridge() {}

    static void suppressStartupOffer() { offered = true; }

    public static void onResume(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        activity.runOnUiThread(() -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            try {
                NativeReferralStatus.register(activity);
                NativeReferralStatus.attach(activity);
                if (offered) return;
                offered = true;
                publishShortcut(activity);
                ProfileStore.Profile profile;
                try { profile = ProfileStore.load(activity); }
                catch (Exception unavailable) { profile = ProfileStore.empty(); }
                if (profile.configured() && profile.autoOpen) {
                    open(activity, true);
                    return;
                }
                new AlertDialog.Builder(activity)
                        .setTitle("Shop with Aeroplan")
                        .setMessage("Activate Aeroplan to shop in the Amazon app, or open a separate web cart review.")
                        .setPositiveButton("Activate for Amazon", (dialog, which) -> open(activity, true))
                        .setNeutralButton("Web cart review", (dialog, which) -> ReviewActivity.open(activity))
                        .setNegativeButton("Continue in Amazon", null)
                        .show();
            } catch (RuntimeException ignored) {
                // An unavailable shortcut or window must never break Amazon's launch.
            }
        });
    }

    public static void onWalmartStart(Activity activity) {
        if (activity == null || activity.isFinishing()) return;
        activity.getWindow().getDecorView().post(() -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            WalmartNativeStatus.attach(activity);
            if (offered) return;
            offered = true;
            publishShortcut(activity);
            new AlertDialog.Builder(activity).setTitle("Shop with Aeroplan")
                    .setMessage("Activate the eStore offer, then shop in the Walmart app.")
                    .setPositiveButton("Activate for Walmart", (d, w) -> ReviewActivity.open(activity))
                    .setNegativeButton("Continue in Walmart", null).show();
        });
    }

    /** Keeps Amazon's search query and hint readable when its theme background changes. */
    public static void fixSearchContrast(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        activity.getWindow().getDecorView().post(() -> {
            boolean dark = (activity.getResources().getConfiguration().uiMode &
                    Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
            int text = dark ? Color.WHITE : Color.BLACK;
            int hint = dark ? 0xFFBDBDBD : 0xFF616161;
            applySearchContrast(activity.getWindow().getDecorView(), text, hint);
        });
    }

    private static void applySearchContrast(View view, int text, int hint) {
        if (view instanceof EditText) {
            EditText input = (EditText) view;
            input.setTextColor(text);
            input.setHintTextColor(hint);
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++)
                applySearchContrast(group.getChildAt(i), text, hint);
        }
    }

    static void open(Activity activity, boolean start) {
        Intent intent = new Intent(activity, AeroplanActivity.class);
        intent.setAction(start ? AeroplanActivity.ACTION_START : AeroplanActivity.ACTION_SETTINGS);
        activity.startActivity(intent);
    }

    private static void publishShortcut(Activity activity) {
        try {
            ShortcutManager manager = activity.getSystemService(ShortcutManager.class);
            if (manager == null || manager.isRateLimitingActive()) return;
            ShortcutInfo shortcut = new ShortcutInfo.Builder(activity, "aeroplan_helper_settings")
                    .setShortLabel("Aeroplan")
                    .setLongLabel("Aeroplan referral and settings")
                    .setIcon(Icon.createWithResource(activity, android.R.drawable.ic_menu_compass))
                    .setIntent(("ca.walmart.ecommerceapp".equals(activity.getPackageName())
                            ? new Intent(activity, ReviewActivity.class).setAction(Intent.ACTION_VIEW)
                            : new Intent(activity, AeroplanActivity.class).setAction(AeroplanActivity.ACTION_SETTINGS)))
                    .build();
            for (ShortcutInfo existing : manager.getDynamicShortcuts()) {
                if (existing.getId().equals(shortcut.getId())) {
                    manager.updateShortcuts(Collections.singletonList(shortcut));
                    return;
                }
            }
            if (manager.getDynamicShortcuts().size() + manager.getManifestShortcuts().size()
                    < manager.getMaxShortcutCountPerActivity()) {
                manager.addDynamicShortcuts(Collections.singletonList(shortcut));
            }
        } catch (RuntimeException ignored) {
            // Amazon's shortcuts remain untouched if the launcher has no room.
        }
    }
}

