package de.iobroker.viskiosk;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Random;

public class ScreensaverView extends FrameLayout {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();
    private final LinearLayout cluster;
    private final TextView timeView;
    private final TextView dateView;
    private final TextView hintView;
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.GERMANY);
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("EEEE, d. MMMM yyyy", Locale.GERMANY);

    private ValueAnimator driftAnimator;
    private boolean running;
    private boolean placed;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (!running) {
                return;
            }
            updateClock();
            handler.postDelayed(this, 1000);
        }
    };

    public ScreensaverView(Context context) {
        this(context, null);
    }

    public ScreensaverView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setBackgroundColor(Color.BLACK);
        setClickable(true);
        setFocusable(true);

        cluster = new LinearLayout(context);
        cluster.setOrientation(LinearLayout.VERTICAL);
        cluster.setGravity(Gravity.CENTER_HORIZONTAL);

        timeView = new TextView(context);
        timeView.setTextColor(0xFFD0D0D0);
        timeView.setGravity(Gravity.CENTER);
        timeView.setIncludeFontPadding(false);
        timeView.setTypeface(android.graphics.Typeface.create("sans-serif-light", android.graphics.Typeface.NORMAL));

        dateView = new TextView(context);
        dateView.setTextColor(0xFFA8A8A8);
        dateView.setGravity(Gravity.CENTER);
        dateView.setIncludeFontPadding(false);
        dateView.setPadding(0, dp(10), 0, 0);

        hintView = new TextView(context);
        hintView.setTextColor(Color.WHITE);
        hintView.setGravity(Gravity.CENTER);
        hintView.setIncludeFontPadding(false);
        hintView.setPadding(dp(24), dp(18), dp(24), 0);
        hintView.setVisibility(GONE);

        cluster.addView(timeView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        cluster.addView(dateView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        cluster.addView(hintView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        addView(cluster, new LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    void start() {
        running = true;
        placed = false;
        setVisibility(VISIBLE);
        updateClock();
        post(() -> {
            applyTextSizes();
            placeInitially();
            startDrift();
        });
        handler.removeCallbacks(tick);
        handler.post(tick);
    }

    void stop() {
        running = false;
        placed = false;
        handler.removeCallbacks(tick);
        stopDrift();
        setVisibility(GONE);
    }

    boolean isRunning() {
        return running;
    }

    void setHint(String hint, String colorHex) {
        String text = hint == null ? "" : hint.trim();
        hintView.setText(text);
        hintView.setTextColor(parseColor(colorHex));
        hintView.setVisibility(text.isEmpty() ? GONE : VISIBLE);
        if (running && placed) {
            post(this::keepInsideBounds);
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (running) {
            applyTextSizes();
            if (!placed) {
                placeInitially();
                startDrift();
            } else {
                keepInsideBounds();
            }
        }
    }

    private void updateClock() {
        Date now = new Date();
        timeView.setText(timeFormat.format(now));
        dateView.setText(dateFormat.format(now));
    }

    private void applyTextSizes() {
        int shortest = Math.min(getWidth(), getHeight());
        if (shortest <= 0) {
            return;
        }
        float timeSp = Math.max(64f, shortest / getResources().getDisplayMetrics().scaledDensity * 0.18f);
        float dateSp = Math.max(18f, timeSp * 0.28f);
        float hintSp = Math.max(16f, dateSp * 0.9f);
        timeView.setTextSize(timeSp);
        dateView.setTextSize(dateSp);
        hintView.setTextSize(hintSp);
    }

    private void placeInitially() {
        float[] target = randomTarget();
        if (target == null) {
            return;
        }
        cluster.setX(target[0]);
        cluster.setY(target[1]);
        placed = true;
    }

    private void startDrift() {
        if (!running || !placed) {
            return;
        }
        float[] target = randomTarget();
        if (target == null) {
            return;
        }

        final float startX = cluster.getX();
        final float startY = cluster.getY();
        float dx = target[0] - startX;
        float dy = target[1] - startY;
        float distance = (float) Math.hypot(dx, dy);
        long duration = Math.max(14000L, Math.min(32000L, (long) (distance * 28f)));

        stopDrift();
        driftAnimator = ValueAnimator.ofFloat(0f, 1f);
        driftAnimator.setDuration(duration);
        driftAnimator.setInterpolator(new LinearInterpolator());
        driftAnimator.addUpdateListener(animation -> {
            float t = (float) animation.getAnimatedValue();
            cluster.setX(startX + dx * t);
            cluster.setY(startY + dy * t);
        });
        driftAnimator.addListener(new AnimatorListenerAdapter() {
            private boolean cancelled;

            @Override
            public void onAnimationCancel(Animator animation) {
                cancelled = true;
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                if (!cancelled && running) {
                    startDrift();
                }
            }
        });
        driftAnimator.start();
    }

    private void stopDrift() {
        if (driftAnimator != null) {
            driftAnimator.removeAllListeners();
            driftAnimator.cancel();
            driftAnimator = null;
        }
    }

    private void keepInsideBounds() {
        float[] bounds = bounds();
        if (bounds == null) {
            return;
        }
        float x = Math.max(bounds[0], Math.min(cluster.getX(), bounds[1]));
        float y = Math.max(bounds[2], Math.min(cluster.getY(), bounds[3]));
        cluster.setX(x);
        cluster.setY(y);
    }

    private float[] randomTarget() {
        float[] bounds = bounds();
        if (bounds == null) {
            return null;
        }
        float minX = bounds[0];
        float maxX = bounds[1];
        float minY = bounds[2];
        float maxY = bounds[3];
        float x = minX + (maxX > minX ? random.nextFloat() * (maxX - minX) : 0f);
        float y = minY + (maxY > minY ? random.nextFloat() * (maxY - minY) : 0f);
        return new float[]{x, y};
    }

    private float[] bounds() {
        int width = getWidth();
        int height = getHeight();
        cluster.measure(MeasureSpec.UNSPECIFIED, MeasureSpec.UNSPECIFIED);
        int clusterW = Math.max(cluster.getMeasuredWidth(), cluster.getWidth());
        int clusterH = Math.max(cluster.getMeasuredHeight(), cluster.getHeight());
        if (width <= 0 || height <= 0 || clusterW <= 0 || clusterH <= 0) {
            return null;
        }
        int margin = dp(24);
        float maxX = Math.max(margin, width - clusterW - margin);
        float maxY = Math.max(margin, height - clusterH - margin);
        return new float[]{margin, maxX, margin, maxY};
    }

    static int parseColor(String raw) {
        if (raw == null) {
            return Color.WHITE;
        }
        String value = raw.trim();
        if (value.isEmpty()) {
            return Color.WHITE;
        }
        if (!value.startsWith("#")) {
            value = "#" + value;
        }
        try {
            return Color.parseColor(value);
        } catch (IllegalArgumentException e) {
            return Color.WHITE;
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
