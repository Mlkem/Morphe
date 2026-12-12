package ca.mlkem.amazon;

import android.app.Activity;
import android.app.AlertDialog;
import android.view.MotionEvent;
import android.view.View;
import android.widget.TextView;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 35)
public class WalmartStatusOverlayTest {
    Activity activity;
    WalmartStatusOverlay overlay;
    TextView status;
    int reviews, pageClicks;

    @Before public void setUp() {
        activity = Robolectric.buildActivity(Activity.class).setup().get();
        mount();
    }

    private void mount() {
        status = new TextView(activity);
        status.setText("Referral status");
        status.setOnClickListener(v -> reviews++);
        View page = new View(activity);
        page.setOnClickListener(v -> pageClicks++);
        overlay = new WalmartStatusOverlay(activity, page, status);
        activity.setContentView(overlay);
        layout(600, 900);
    }

    private void layout(int width, int height) {
        overlay.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        overlay.layout(0, 0, width, height);
    }

    private void touch(int action, int x, int y) {
        MotionEvent event = MotionEvent.obtain(10, 30, action, x, y, 0);
        try { overlay.dispatchTouchEvent(event); } finally { event.recycle(); }
    }

    @Test public void dragsInBothAxesAndKeepsTheFullBarVisibleAfterResizeAndReopen() {
        touch(MotionEvent.ACTION_DOWN, 5, 5);
        touch(MotionEvent.ACTION_MOVE, 145, 355);
        assertEquals(140, status.getX(), 1);
        assertEquals(350, status.getY(), 1);
        touch(MotionEvent.ACTION_MOVE, 1200, 1400);
        touch(MotionEvent.ACTION_UP, 1200, 1400);
        assertEquals(0, reviews);
        mount();
        assertEquals(600, status.getX() + status.getWidth(), 1);
        assertEquals(900, status.getY() + status.getHeight(), 1);
        status.setText("A longer tracking status that wraps as the available space changes");
        layout(350, 200);
        assertEquals(350, status.getX() + status.getWidth(), 1);
        assertEquals(200, status.getY() + status.getHeight(), 1);
    }

    @Test public void tapsAndSmallMotionsOpenReviewAndOutsideTapsReachThePage() {
        touch(MotionEvent.ACTION_DOWN, 5, 5);
        touch(MotionEvent.ACTION_MOVE, 6, 6);
        touch(MotionEvent.ACTION_UP, 6, 6);
        assertEquals(1, reviews);
        assertEquals(0, status.getX(), 0);
        touch(MotionEvent.ACTION_DOWN, 300, 500);
        touch(MotionEvent.ACTION_UP, 300, 500);
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertEquals(1, pageClicks);
        assertEquals(1, reviews);
    }

    @Test public void cancelledDragRestoresThePreviousPositionWithoutOpeningReview() {
        touch(MotionEvent.ACTION_DOWN, 5, 5);
        touch(MotionEvent.ACTION_MOVE, 155, 355);
        touch(MotionEvent.ACTION_CANCEL, 155, 355);
        assertEquals(0, status.getX(), 0);
        assertEquals(0, status.getY(), 0);
        assertEquals(0, reviews);
    }

    @Test public void nativeAndReviewOverlaysSharePositionAndNativeTapShowsHandoffDetails() {
        WalmartNativeStatus.state = WalmartNativeStatus.State.IDLE;
        AeroplanBridge.suppressStartupOffer();
        AeroplanBridge.onWalmartStart(activity);
        shadowOf(android.os.Looper.getMainLooper()).idle();
        WalmartStatusOverlay nativeOverlay = activity.getWindow().getDecorView().findViewWithTag(WalmartNativeStatus.TAG);
        assertNotNull(nativeOverlay);
        AeroplanBridge.onWalmartStart(activity);
        shadowOf(android.os.Looper.getMainLooper()).idle();
        assertSame(nativeOverlay, activity.getWindow().getDecorView().findViewWithTag(WalmartNativeStatus.TAG));
        TextView nativeStatus = (TextView) nativeOverlay.getChildAt(0);
        nativeOverlay.measure(View.MeasureSpec.makeMeasureSpec(600, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(900, View.MeasureSpec.EXACTLY));
        nativeOverlay.layout(0, 0, 600, 900);
        touch(MotionEvent.ACTION_DOWN, 5, 5);
        touch(MotionEvent.ACTION_MOVE, 500, 850);
        touch(MotionEvent.ACTION_UP, 500, 850);
        shadowOf(android.os.Looper.getMainLooper()).idle();
        assertTrue(nativeStatus.getTranslationX() > 0);
        assertTrue(nativeStatus.getTranslationY() > 0);
        assertTrue(NativeWalmart.open(activity, "https://www.walmart.ca/"));
        nativeStatus.onWindowFocusChanged(true);
        assertTrue(nativeStatus.getText().toString().contains("Link sent to Walmart"));
        assertTrue(nativeStatus.performClick());
        AlertDialog dialog = org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
        assertTrue(shadowOf(dialog).getMessage().toString().contains("Aeroplan confirms points"));
    }

    @Test public void nativeOverlayLetsShoppingControlsReceiveTouchesOutsideTheChip() {
        android.widget.FrameLayout shopping = new android.widget.FrameLayout(activity);
        View item = new View(activity);
        item.setOnClickListener(v -> pageClicks++);
        shopping.addView(item);
        shopping.addView(new WalmartStatusOverlay(activity, null, new TextView(activity)));
        activity.setContentView(shopping);
        int exact = View.MeasureSpec.makeMeasureSpec(600, View.MeasureSpec.EXACTLY);
        shopping.measure(exact, exact);
        shopping.layout(0, 0, 600, 600);
        for (int action : new int[]{MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP}) {
            MotionEvent event = MotionEvent.obtain(10, 20, action, 400, 400, 0);
            try { shopping.dispatchTouchEvent(event); } finally { event.recycle(); }
        }
        shadowOf(android.os.Looper.getMainLooper()).idle();
        assertEquals(1, pageClicks);
    }
}
