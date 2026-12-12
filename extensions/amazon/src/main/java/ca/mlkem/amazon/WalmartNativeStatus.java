package ca.mlkem.amazon;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

final class WalmartNativeStatus {
    static final String TAG = "ca.mlkem.walmart.referral_status";
    enum State {
        IDLE("No referral seen", "No Aeroplan link has been sent to Walmart in this app session."),
        WAITING("Waiting for link", "The Aeroplan review is waiting for a Walmart shopping link."),
        SENT("Link sent to Walmart", "The helper sent the shopping link to Walmart. Aeroplan confirms points for eligible orders."),
        FAILED("Link could not open", "Walmart could not open the shopping link. You can retry from the Aeroplan review.");

        final String label, details;
        State(String label, String details) { this.label = label; this.details = details; }
    }
    static State state = State.IDLE;

    static void attach(Activity activity) {
        View decor = activity.getWindow().getDecorView();
        if (!(decor instanceof FrameLayout) || decor.findViewWithTag(TAG) != null) return;
        float density = activity.getResources().getDisplayMetrics().density;
        int margin = Math.round(8 * density);
        TextView status = new TextView(activity) {
            @Override public void onWindowFocusChanged(boolean focused) {
                super.onWindowFocusChanged(focused);
                if (focused) setText("Aeroplan · " + state.label);
            }
        };
        status.setText("Aeroplan · " + state.label);
        status.setTextSize(13);
        status.setTextColor(Color.WHITE);
        status.setGravity(Gravity.CENTER);
        status.setFocusable(true);
        status.setMinHeight(Math.round(48 * density));
        status.setPadding(margin * 2, 0, margin * 2, 0);
        GradientDrawable pill = new GradientDrawable();
        pill.setCornerRadius(24 * density);
        pill.setColor(0xff234956);
        status.setBackground(pill);
        status.setOnClickListener(v -> new AlertDialog.Builder(activity)
                .setTitle("Aeroplan referral status").setMessage(state.details)
                .setNegativeButton("Close", null)
                .setPositiveButton("Aeroplan review", (dialog, which) -> ReviewActivity.open(activity)).show());
        WalmartStatusOverlay overlay = new WalmartStatusOverlay(activity, null, status);
        overlay.setTag(TAG);
        overlay.setPadding(margin, margin, margin, margin);
        overlay.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(margin + insets.getSystemWindowInsetLeft(), margin + insets.getSystemWindowInsetTop(),
                    margin + insets.getSystemWindowInsetRight(), margin + insets.getSystemWindowInsetBottom());
            return insets;
        });
        ((FrameLayout) decor).addView(overlay, new FrameLayout.LayoutParams(-1, -1));
        overlay.requestApplyInsets();
    }
}
