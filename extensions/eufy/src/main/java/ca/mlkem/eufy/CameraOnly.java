package ca.mlkem.eufy;

import android.app.Activity;
import android.app.Application;
import android.content.res.Resources;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.inspector.WindowInspector;
import android.widget.Checkable;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayDeque;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.WeakHashMap;

/** Version-specific UI IDs verified by resource name in the original bundles. No network/camera API calls. */
public final class CameraOnly implements Application.ActivityLifecycleCallbacks {
    static final int NAV = 1, PROMOTIONS = 2, MOBILE_STREAMING = 4;
    static final int MAIN_TABS = 0x7f0a1719;
    static final int HOME_BANNER = 0x7f0a0c04, AI_BANNER = 0x7f0a0c03;
    static final int SHOP_IMAGE = 0x7f0a1a01, SHOP_CLOSE = 0x7f0a19ff;
    static final int SOLAR_IMAGE = 0x7f0a1284, SOLAR_CLOSE = 0x7f0a1285, SOLAR_MORE = 0x7f0a1e2b;
    private static final int DISCOVER = 0x7f14082b, SMART = 0x7f1439fa, SHOP = 0x7f1437dd, HOME = 0x7f1439f9;
    // 6.1.30 (32823) remappings are name-verified in the original APK's resource
    // table. Old numeric values now identify *different* views/strings, so the
    // source version selects the correct entry points at patch time.
    static final int MAIN_TABS_32823 = 0x7f0a1739;
    static final int HOME_BANNER_32823 = 0x7f0a0c0b, AI_BANNER_32823 = 0x7f0a0c0a;
    static final int SHOP_IMAGE_32823 = 0x7f0a1a22, SHOP_CLOSE_32823 = 0x7f0a1a20;
    static final int SOLAR_IMAGE_32823 = 0x7f0a1298, SOLAR_CLOSE_32823 = 0x7f0a1299, SOLAR_MORE_32823 = 0x7f0a1e56;
    static final int DISCOVER_32823 = 0x7f140858, SMART_32823 = 0x7f143a42, SHOP_32823 = 0x7f143825, HOME_32823 = 0x7f143a41;
    private static final int MAIN_TABS_33274 = 0x7f0a173e;
    private static final int HOME_BANNER_33274 = 0x7f0a0c0c;
    private static final int AI_BANNER_33274 = 0x7f0a0c0b;
    private static final int SHOP_IMAGE_33274 = 0x7f0a1a27;
    private static final int SHOP_CLOSE_33274 = 0x7f0a1a25;
    private static final int SOLAR_IMAGE_33274 = 0x7f0a129b;
    private static final int SOLAR_CLOSE_33274 = 0x7f0a129c;
    private static final int SOLAR_MORE_33274 = 0x7f0a1e5b;
    private static final int DISCOVER_33274 = 0x7f14086b;
    private static final int SMART_33274 = 0x7f143a64;
    private static final int SHOP_33274 = 0x7f143839;
    private static final int HOME_33274 = 0x7f143a63;
    private static final int MAIN_TABS_33652 = 0x7f0a174f;
    private static final int HOME_BANNER_33652 = 0x7f0a0c15;
    private static final int AI_BANNER_33652 = 0x7f0a0c14;
    private static final int SHOP_IMAGE_33652 = 0x7f0a1a42;
    private static final int SHOP_CLOSE_33652 = 0x7f0a1a40;
    private static final int SOLAR_IMAGE_33652 = 0x7f0a12a9;
    private static final int SOLAR_CLOSE_33652 = 0x7f0a12aa;
    private static final int SOLAR_MORE_33652 = 0x7f0a1e78;
    private static final int DISCOVER_33652 = 0x7f140883;
    private static final int SMART_33652 = 0x7f143a82;
    private static final int SHOP_33652 = 0x7f143857;
    private static final int HOME_33652 = 0x7f143a81;
    private static final int BUILD_31181 = 31181, BUILD_32823 = 32823, BUILD_33274 = 33274, BUILD_33652 = 33652;
    private static final String PACKAGE = "com.oceanwing.battery.cam";
    private static final String BUSINESS_CARD = "com.oceanwing.battery.cam.account.ui.ItemBusinessBannerView";
    private static CameraOnly instance;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<Activity, Observer> active = new IdentityHashMap<>();
    private final WeakHashMap<Activity, Boolean> registered = new WeakHashMap<>();
    private final WeakHashMap<View, HiddenState> hidden = new WeakHashMap<>();
    private final WeakHashMap<View, Long> acceptedMobileData = new WeakHashMap<>();
    private int flags;
    private int targetBuild = BUILD_31181;
    private boolean applying;

    public static void enableNavigation(Activity activity) { enable(activity, NAV, BUILD_31181); }
    public static void enablePromotions(Activity activity) { enable(activity, PROMOTIONS, BUILD_31181); }
    public static void enableNavigation32823(Activity activity) { enable(activity, NAV, BUILD_32823); }
    public static void enablePromotions32823(Activity activity) { enable(activity, PROMOTIONS, BUILD_32823); }
    public static void enableMobileStreaming(Activity activity) { enable(activity, MOBILE_STREAMING, BUILD_31181); }
    public static void enableMobileStreaming32823(Activity activity) { enable(activity, MOBILE_STREAMING, BUILD_32823); }

    public static void enableNavigation33274(Activity activity) { enable(activity, NAV, BUILD_33274); }
    public static void enablePromotions33274(Activity activity) { enable(activity, PROMOTIONS, BUILD_33274); }
    public static void enableMobileStreaming33274(Activity activity) { enable(activity, MOBILE_STREAMING, BUILD_33274); }

    public static void enableNavigation33652(Activity activity) { enable(activity, NAV, BUILD_33652); }
    public static void enablePromotions33652(Activity activity) { enable(activity, PROMOTIONS, BUILD_33652); }
    public static void enableMobileStreaming33652(Activity activity) { enable(activity, MOBILE_STREAMING, BUILD_33652); }

    private int resourceId(int legacy, int build32823, int build33274, int build33652) {
        switch (targetBuild) {
            case BUILD_31181: return legacy;
            case BUILD_32823: return build32823;
            case BUILD_33274: return build33274;
            case BUILD_33652: return build33652;
            default: throw new IllegalStateException("Unknown Eufy resource table");
        }
    }

    private static void enable(Activity activity, int flag, int versionCode) {
        if (activity == null) return;
        // AppComponentFactory returns an unattached Activity. Registration is
        // explicitly supported before onCreate (API 29); Context APIs are not.
        // The protected loader bypasses shell Application.onCreate entirely on
        // its modern path. Register on the actual Activity on BOTH factory paths.
        if (instance == null) instance = new CameraOnly();
        instance.flags |= flag;
        instance.targetBuild = versionCode;
        if (!instance.registered.containsKey(activity)) {
            activity.registerActivityLifecycleCallbacks(instance);
            instance.registered.put(activity, Boolean.TRUE);
        }
    }

    // Layout callbacks handle dynamic/rebound activity views before painting. A single
    // foreground-only check also discovers separate Dialog/PopupWindow roots,
    // which don't dispatch Activity lifecycle callbacks. No background polling.
    private final Runnable windows = new Runnable() {
        @Override public void run() {
            if (active.isEmpty()) return;
            if (Build.VERSION.SDK_INT >= 29) {
                for (View root : WindowInspector.getGlobalWindowViews()) safeApply(root);
            }
            handler.postDelayed(this, (flags & MOBILE_STREAMING) != 0 ? 200 : 600);
        }
    };

    private void safeApply(View root) {
        if (applying) return;
        applying = true;
        try {
            if (root != null && PACKAGE.equals(root.getContext().getPackageName())) apply(root);
        } catch (RuntimeException ignored) {
            // A changing/detached UI must never interrupt camera operation.
        } finally {
            applying = false;
        }
    }

    void apply(View root) {
        if ((flags & MOBILE_STREAMING) != 0) autoConfirmMobileData(root);
        // A new build reuses the old IDs for unrelated views. Never search the
        // old IDs when running 32823, even if the correct targets are absent.
        if ((flags & NAV) != 0) {
            View bar = root.findViewById(resourceId(MAIN_TABS, MAIN_TABS_32823, MAIN_TABS_33274, MAIN_TABS_33652));
            if (bar instanceof ViewGroup) {
                Resources res = root.getResources();
                hideTabs((ViewGroup) bar,
                    new String[]{
                        text(res, resourceId(DISCOVER, DISCOVER_32823, DISCOVER_33274, DISCOVER_33652), "Discover"),
                        text(res, resourceId(SMART, SMART_32823, SMART_33274, SMART_33652), "Smart"),
                        text(res, resourceId(SHOP, SHOP_32823, SHOP_33274, SHOP_33652), "Shop")
                    }, text(res, resourceId(HOME, HOME_32823, HOME_33274, HOME_33652), "Home"));
            }
        }
        if ((flags & PROMOTIONS) == 0) return;
        ArrayDeque<View> queue = new ArrayDeque<>();
        queue.add(root);
        int visited = 0;
        while (!queue.isEmpty() && visited++ < 4096) {
            View view = queue.removeFirst();
            int id = view.getId();
            if (id == resourceId(HOME_BANNER, HOME_BANNER_32823, HOME_BANNER_33274, HOME_BANNER_33652) ||
                id == resourceId(AI_BANNER, AI_BANNER_32823, AI_BANNER_33274, AI_BANNER_33652) ||
                BUSINESS_CARD.equals(view.getClass().getName())) {
                collapse(view);
                continue;
            }
            if (view instanceof ViewGroup) {
                ViewGroup group = (ViewGroup) view;
                for (int i = 0; i < group.getChildCount(); i++) queue.addLast(group.getChildAt(i));
            }
        }
        // Exact multi-view signatures. Only the native close control is invoked;
        // no generic dialog dismissal, Back action or purchase button is used.
        closeOffer(root, resourceId(SHOP_IMAGE, SHOP_IMAGE_32823, SHOP_IMAGE_33274, SHOP_IMAGE_33652),
            resourceId(SHOP_CLOSE, SHOP_CLOSE_32823, SHOP_CLOSE_33274, SHOP_CLOSE_33652), 0);
        closeOffer(root, resourceId(SOLAR_IMAGE, SOLAR_IMAGE_32823, SOLAR_IMAGE_33274, SOLAR_IMAGE_33652),
            resourceId(SOLAR_CLOSE, SOLAR_CLOSE_32823, SOLAR_CLOSE_33274, SOLAR_CLOSE_33652), resourceId(SOLAR_MORE, SOLAR_MORE_32823, SOLAR_MORE_33274, SOLAR_MORE_33652));
    }


    /**
     * Exact-title UI workaround for Eufy's recurring mobile-data prompt.
     * Does not alter Wi-Fi, network permissions, or other security dialogs.
     * A separate dialog may briefly render before the foreground scan finds it.
     */
    private void autoConfirmMobileData(View root) {
        if (root == null) return;
        ArrayDeque<View> queue = new ArrayDeque<>();
        queue.add(root);
        boolean title = false, message = false, rememberLabel = false;
        View continueLabel = null;
        Checkable checkbox = null;
        int checkboxCount = 0, visited = 0;
        while (!queue.isEmpty() && visited++ < 2048) {
            View view = queue.removeFirst();
            if (view instanceof TextView) {
                String s = ((TextView) view).getText().toString().replace('\n', ' ').trim();
                if ("Mobile Data Consuming".equals(s) || "Cellular Data Consuming".equals(s))
                    title = true;
                else if (s.contains("Continue using mobile data for streaming?"))
                    message = true;
                else if ("Don't show again".equals(s) || "Don’t show again".equals(s))
                    rememberLabel = true;
                else if ("Continue".equals(s))
                    continueLabel = view;
            }
            if (view instanceof Checkable) {
                checkbox = (Checkable) view;
                checkboxCount++;
            }
            if (view instanceof ViewGroup) {
                ViewGroup group = (ViewGroup) view;
                for (int i = 0; i < group.getChildCount(); i++)
                    queue.addLast(group.getChildAt(i));
            }
        }
        // All labels must match; unrelated warnings, incomplete prompts and
        // ambiguous multiple-checkbox dialogs must be left alone.
        if (!title || !message || !rememberLabel || continueLabel == null || checkboxCount > 1)
            return;
        View action = clickTarget(continueLabel);
        if (action == null || !action.isShown()) return;
        if (checkbox != null && !checkbox.isChecked()) {
            View control = (View) checkbox;
            if (!control.isEnabled()) return;
            if (control.isClickable() && control.hasOnClickListeners())
                control.performClick();
            else
                checkbox.setChecked(true);
            if (!checkbox.isChecked()) return;
        }
        // Some Eufy variants use an image-based checkmark. Never blindly
        // toggle an unknown state: the photographed box was already checked.
        long now = SystemClock.uptimeMillis();
        Long last = acceptedMobileData.get(action);
        if (last != null && now - last < 1500) return;
        acceptedMobileData.put(action, now);
        if (!action.performClick()) acceptedMobileData.remove(action);
    }

    private static View clickTarget(View label) {
        View action = label;
        for (int i = 0; action != null && i < 4; i++) {
            if (action.isEnabled() && action.isClickable() && action.hasOnClickListeners())
                return action;
            action = action.getParent() instanceof View ? (View) action.getParent() : null;
        }
        return null;
    }

    private void closeOffer(View root, int marker, int closeId, int secondMarker) {
        View image = root.findViewById(marker), close = root.findViewById(closeId);
        if (image == null || close == null || !(close.getParent() instanceof ViewGroup)) return;
        ViewGroup card = (ViewGroup) close.getParent();
        if (card.findViewById(marker) != image ||
            (secondMarker != 0 && card.findViewById(secondMarker) == null)) return;
        if (close.isShown() && close.isEnabled() && close.hasOnClickListeners()) close.performClick();
    }

    private static String text(Resources res, int id, String fallback) {
        try { return res.getString(id); } catch (Resources.NotFoundException ignored) { return fallback; }
    }

    // Material TabLayout owns a single strip, whose direct children are TabViews.
    // Keep those objects in place so fragment positions/listeners stay aligned.
    void hideTabs(ViewGroup bar, String[] blockedTitles, String homeTitle) {
        if (bar.getChildCount() != 1 || !(bar.getChildAt(0) instanceof ViewGroup)) return;
        ViewGroup strip = (ViewGroup) bar.getChildAt(0);
        View home = null;
        boolean blockedSelected = false;
        for (int i = 0; i < strip.getChildCount(); i++) {
            View tab = strip.getChildAt(i);
            if (containsTitle(tab, new String[]{homeTitle})) home = tab;
            if (containsTitle(tab, blockedTitles) && tab.isSelected()) blockedSelected = true;
        }
        if (blockedSelected && home != null && home.isEnabled()) home.performClick();
        for (int i = 0; i < strip.getChildCount(); i++) {
            View tab = strip.getChildAt(i);
            if (containsTitle(tab, blockedTitles)) collapse(tab);
            else restore(tab); // A reused TabView may now represent Events/Profile.
        }
    }

    private static boolean containsTitle(View root, String[] titles) {
        ArrayDeque<View> queue = new ArrayDeque<>();
        queue.add(root);
        int visited = 0;
        while (!queue.isEmpty() && visited++ < 128) {
            View view = queue.removeFirst();
            if (view instanceof TextView) {
                String label = ((TextView) view).getText().toString().trim();
                for (String title : titles) if (title.equals(label)) return true;
            }
            if (view instanceof ViewGroup) {
                ViewGroup group = (ViewGroup) view;
                for (int i = 0; i < group.getChildCount(); i++) queue.addLast(group.getChildAt(i));
            }
        }
        return false;
    }

    private void collapse(View view) {
        if (!hidden.containsKey(view)) hidden.put(view, new HiddenState(view));
        ViewGroup.LayoutParams lp = view.getLayoutParams();
        boolean changed = false;
        if (lp != null) {
            if (lp.height != 0) { lp.height = 0; changed = true; }
            if (lp instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams margins = (ViewGroup.MarginLayoutParams) lp;
                if (margins.topMargin != 0 || margins.bottomMargin != 0) {
                    margins.topMargin = margins.bottomMargin = 0; changed = true;
                }
            }
            if (lp instanceof LinearLayout.LayoutParams && ((LinearLayout.LayoutParams) lp).weight != 0) {
                ((LinearLayout.LayoutParams) lp).weight = 0; changed = true;
            }
            if (changed) view.setLayoutParams(lp);
        }
        if (view.getVisibility() != View.GONE) view.setVisibility(View.GONE);
        view.setClickable(false);
        view.setFocusable(false);
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
    }

    private void restore(View view) {
        HiddenState state = hidden.remove(view);
        if (state != null) state.restore(view);
    }

    private static final class HiddenState {
        final int height, top, bottom, visibility, accessibility;
        final float weight;
        final boolean clickable, focusable;
        HiddenState(View view) {
            ViewGroup.LayoutParams lp = view.getLayoutParams();
            height = lp == null ? 0 : lp.height;
            top = lp instanceof ViewGroup.MarginLayoutParams ? ((ViewGroup.MarginLayoutParams) lp).topMargin : 0;
            bottom = lp instanceof ViewGroup.MarginLayoutParams ? ((ViewGroup.MarginLayoutParams) lp).bottomMargin : 0;
            weight = lp instanceof LinearLayout.LayoutParams ? ((LinearLayout.LayoutParams) lp).weight : 0;
            visibility = view.getVisibility(); accessibility = view.getImportantForAccessibility();
            clickable = view.isClickable(); focusable = view.isFocusable();
        }
        void restore(View view) {
            ViewGroup.LayoutParams lp = view.getLayoutParams();
            if (lp != null) {
                lp.height = height;
                if (lp instanceof ViewGroup.MarginLayoutParams) {
                    ((ViewGroup.MarginLayoutParams) lp).topMargin = top;
                    ((ViewGroup.MarginLayoutParams) lp).bottomMargin = bottom;
                }
                if (lp instanceof LinearLayout.LayoutParams) ((LinearLayout.LayoutParams) lp).weight = weight;
                view.setLayoutParams(lp);
            }
            view.setVisibility(visibility); view.setClickable(clickable); view.setFocusable(focusable);
            view.setImportantForAccessibility(accessibility);
        }
    }

    private final class Observer implements ViewTreeObserver.OnGlobalLayoutListener {
        final View root;
        Observer(View root) { this.root = root; }
        @Override public void onGlobalLayout() { safeApply(root); }
        void detach() {
            if (root.getViewTreeObserver().isAlive()) root.getViewTreeObserver().removeOnGlobalLayoutListener(this);
        }
    }

    @Override public void onActivityResumed(Activity activity) {
        onActivityPaused(activity);
        View root = activity.getWindow().getDecorView();
        Observer observer = new Observer(root);
        active.put(activity, observer);
        root.getViewTreeObserver().addOnGlobalLayoutListener(observer);
        safeApply(root);
        handler.removeCallbacks(windows);
        handler.post(windows);
    }
    @Override public void onActivityPaused(Activity activity) {
        Observer observer = active.remove(activity);
        if (observer != null) observer.detach();
        if (active.isEmpty()) handler.removeCallbacks(windows);
    }
    @Override public void onActivityDestroyed(Activity activity) {
        onActivityPaused(activity);
        registered.remove(activity);
        activity.unregisterActivityLifecycleCallbacks(this);
    }
    @Override public void onActivityStopped(Activity activity) { onActivityPaused(activity); }
    @Override public void onActivityCreated(Activity activity, Bundle state) {}
    @Override public void onActivityStarted(Activity activity) {}
    @Override public void onActivitySaveInstanceState(Activity activity, Bundle state) {}

    // Package-scoped constructor for Android view regression tests.
    CameraOnly() {}
    void setTestFlags(int flags) { this.flags = flags; }
    void setTestBuild(int versionCode) {
        if (versionCode != BUILD_31181 && versionCode != BUILD_32823
                && versionCode != BUILD_33274 && versionCode != BUILD_33652) throw new IllegalArgumentException("Unsupported test build");
        this.targetBuild = versionCode;
    }
}
