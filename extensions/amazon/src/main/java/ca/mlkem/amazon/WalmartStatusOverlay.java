package ca.mlkem.amazon;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;
import android.widget.TextView;

/** The review and shopping screens share a position within their own available space. */
final class WalmartStatusOverlay extends FrameLayout implements SharedPreferences.OnSharedPreferenceChangeListener {
    private final TextView status;
    private final SharedPreferences position;
    private final int touchSlop;
    private float fractionX, fractionY;
    private float downX, downY, startX, startY;
    private boolean dragging, tracking;

    WalmartStatusOverlay(Context context, View page, TextView status) {
        super(context);
        this.status = status;
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        position = context.getSharedPreferences("mlkem_walmart_referral_position", Context.MODE_PRIVATE);
        fractionX = position.getFloat("x", 0f);
        fractionY = position.getFloat("y", 0f);
        if (page != null) addView(page, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        addView(status, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.LEFT));
        status.setOnTouchListener(this::touch);
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int maxWidth = Math.round((MeasureSpec.getSize(widthSpec) - getPaddingLeft() - getPaddingRight()) * 0.8f);
        if (maxWidth > 0 && maxWidth != status.getMaxWidth()) status.setMaxWidth(maxWidth);
        super.onMeasure(widthSpec, heightSpec);
    }

    @Override protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        place();
    }

    private int travelX() { return Math.max(0, getWidth() - getPaddingLeft() - getPaddingRight() - status.getWidth()); }
    private int travelY() { return Math.max(0, getHeight() - getPaddingTop() - getPaddingBottom() - status.getHeight()); }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        position.registerOnSharedPreferenceChangeListener(this);
        restorePosition();
    }

    @Override protected void onDetachedFromWindow() {
        position.unregisterOnSharedPreferenceChangeListener(this);
        super.onDetachedFromWindow();
    }

    @Override public void onSharedPreferenceChanged(SharedPreferences prefs, String key) {
        if (!tracking) restorePosition();
    }

    private void restorePosition() {
        fractionX = position.getFloat("x", 0f);
        fractionY = position.getFloat("y", 0f);
        place();
    }

    private void place() {
        status.setTranslationX(travelX() * fractionX);
        status.setTranslationY(travelY() * fractionY);
    }

    private boolean touch(View view, MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = event.getRawX();
                downY = event.getRawY();
                startX = status.getTranslationX();
                startY = status.getTranslationY();
                dragging = false;
                tracking = true;
                status.setPressed(true);
                return true;
            case MotionEvent.ACTION_MOVE:
            case MotionEvent.ACTION_UP:
                if (!tracking) return true;
                float dx = event.getRawX() - downX;
                float dy = event.getRawY() - downY;
                if (!dragging && dx * dx + dy * dy > touchSlop * touchSlop) {
                    dragging = true;
                    status.setPressed(false);
                }
                if (dragging) {
                    if (travelX() > 0) fractionX = Math.max(0f, Math.min(1f, (startX + dx) / travelX()));
                    if (travelY() > 0) fractionY = Math.max(0f, Math.min(1f, (startY + dy) / travelY()));
                    place();
                }
                if (event.getActionMasked() == MotionEvent.ACTION_UP) {
                    tracking = false;
                    status.setPressed(false);
                    if (dragging) position.edit().putFloat("x", fractionX).putFloat("y", fractionY).apply();
                    else status.performClick();
                }
                return true;
            case MotionEvent.ACTION_POINTER_DOWN:
            case MotionEvent.ACTION_CANCEL:
                tracking = false;
                status.setPressed(false);
                restorePosition();
                return true;
            default:
                return tracking;
        }
    }
}
