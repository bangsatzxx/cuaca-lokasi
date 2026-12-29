package com.bangsatzxx.cuacalokasi;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import android.view.animation.LinearInterpolator;

/**
 * Animasi langit ringan di header: matahari berputar/berdenyut, awan melayang,
 * hujan jatuh, kilat berkedip, bintang berkelip + Bulan saat malam cerah.
 * Berhenti saat view lepas dari window atau activity pause (hemat baterai).
 */
public class SkyHeaderView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private ValueAnimator animator;
    private float phase = 0f;
    private int weatherCode = -1;
    private boolean isDay = true;
    private boolean darkTheme = false;
    private boolean running = false;

    public SkyHeaderView(Context context) {
        super(context);
    }

    public void setCondition(int code, boolean day, boolean dark) {
        weatherCode = code;
        isDay = day;
        darkTheme = dark;
        invalidate();
    }

    public void startAnimation() {
        if (running) return;
        running = true;
        if (animator == null) {
            animator = ValueAnimator.ofFloat(0f, 1f);
            animator.setDuration(14000);
            animator.setRepeatCount(ValueAnimator.INFINITE);
            animator.setInterpolator(new LinearInterpolator());
            animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator animation) {
                    phase = (Float) animation.getAnimatedValue();
                    invalidate();
                }
            });
        }
        animator.start();
    }

    public void stopAnimation() {
        running = false;
        if (animator != null) animator.cancel();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        startAnimation();
    }

    @Override
    protected void onDetachedFromWindow() {
        stopAnimation();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        if (visibility == VISIBLE) startAnimation();
        else stopAnimation();
    }

    private boolean isRain() {
        return (weatherCode >= 51 && weatherCode <= 67)
                || (weatherCode >= 80 && weatherCode <= 82);
    }

    private boolean isThunder() {
        return weatherCode == 95 || weatherCode == 96 || weatherCode == 99;
    }

    private boolean isFog() {
        return weatherCode == 45 || weatherCode == 48;
    }

    private boolean isClear() {
        return weatherCode == 0 || weatherCode == 1;
    }

    private boolean isCloudy() {
        return weatherCode == 2 || weatherCode == 3 || isRain() || isThunder() || isFog();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        // Latar langit: gradien siang / malam / mendung, hormati mode gelap.
        int top;
        int bottom;
        if (!isDay) {
            top = Color.rgb(10, 18, 48);
            bottom = Color.rgb(38, 52, 96);
        } else if (isRain() || isThunder()) {
            top = Color.rgb(84, 104, 128);
            bottom = Color.rgb(148, 168, 188);
        } else if (weatherCode == 3 || isFog()) {
            top = Color.rgb(120, 148, 175);
            bottom = Color.rgb(190, 208, 224);
        } else {
            top = Color.rgb(41, 140, 220);
            bottom = Color.rgb(168, 220, 248);
        }
        if (darkTheme && isDay) {
            top = blend(top, Color.BLACK, 0.25f);
            bottom = blend(bottom, Color.BLACK, 0.25f);
        }
        float radius = dp(20);
        paint.setShader(new LinearGradient(0, 0, 0, h, top, bottom, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(new RectF(0, 0, w, h), radius, radius, paint);
        paint.setShader(null);

        canvas.save();
        Path clip = new Path();
        clip.addRoundRect(new RectF(0, 0, w, h), radius, radius, Path.Direction.CW);
        canvas.clipPath(clip);

        if (!isDay && (isClear() || weatherCode == 2 || weatherCode < 0)) drawStars(canvas, w, h);
        if (isDay && !isRain() && !isThunder() && weatherCode != 3) drawSun(canvas, w, h);
        if (!isDay && !isRain() && !isThunder()) drawMoon(canvas, w, h);
        if (isCloudy() || weatherCode < 0) drawClouds(canvas, w, h);
        if (isFog()) drawFog(canvas, w, h);
        if (isRain() || isThunder()) drawRain(canvas, w, h);
        if (isThunder()) drawLightning(canvas, w, h);

        canvas.restore();
    }

    private void drawSun(Canvas canvas, float w, float h) {
        float cx = w * 0.80f;
        float cy = h * 0.34f;
        float pulse = 1f + 0.06f * (float) Math.sin(phase * Math.PI * 4);
        float r = dp(26) * pulse;

        // Halo berdenyut
        paint.setColor(Color.argb(70, 255, 213, 79));
        canvas.drawCircle(cx, cy, r * 1.9f, paint);
        paint.setColor(Color.argb(90, 255, 224, 130));
        canvas.drawCircle(cx, cy, r * 1.45f, paint);

        // Sinar berputar perlahan
        paint.setColor(Color.rgb(255, 193, 7));
        paint.setStrokeWidth(dp(4));
        paint.setStrokeCap(Paint.Cap.ROUND);
        double base = phase * Math.PI * 2;
        for (int i = 0; i < 8; i++) {
            double angle = base + i * Math.PI / 4;
            float x1 = cx + (float) Math.cos(angle) * r * 1.25f;
            float y1 = cy + (float) Math.sin(angle) * r * 1.25f;
            float x2 = cx + (float) Math.cos(angle) * r * 1.65f;
            float y2 = cy + (float) Math.sin(angle) * r * 1.65f;
            canvas.drawLine(x1, y1, x2, y2, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.rgb(255, 213, 79));
        canvas.drawCircle(cx, cy, r, paint);
        paint.setColor(Color.rgb(255, 236, 179));
        canvas.drawCircle(cx - r * 0.25f, cy - r * 0.25f, r * 0.55f, paint);
    }

    private void drawMoon(Canvas canvas, float w, float h) {
        float cx = w * 0.82f;
        float cy = h * 0.32f;
        float r = dp(24);
        paint.setColor(Color.argb(60, 255, 249, 196));
        canvas.drawCircle(cx, cy, r * 1.7f, paint);
        paint.setColor(Color.rgb(255, 249, 196));
        canvas.drawCircle(cx, cy, r, paint);
        // Bayangan sabit: lingkaran warna langit di atasnya
        paint.setColor(Color.rgb(24, 36, 78));
        canvas.drawCircle(cx + r * 0.45f, cy - r * 0.25f, r * 0.85f, paint);
    }

    private void drawStars(Canvas canvas, float w, float h) {
        paint.setColor(Color.WHITE);
        for (int i = 0; i < 46; i++) {
            float x = frac(i * 0.6180339f) * w;
            float y = frac(i * 0.3819660f + 0.13f) * h * 0.85f;
            double twinkle = 0.35 + 0.65 * Math.abs(Math.sin(phase * Math.PI * 2 * (1 + i % 3) + i));
            paint.setAlpha((int) (255 * twinkle));
            float r = dp(1.4f) + (i % 3) * dp(0.5f);
            canvas.drawCircle(x, y, r, paint);
        }
        paint.setAlpha(255);
    }

    private void drawClouds(Canvas canvas, float w, float h) {
        boolean heavy = isRain() || isThunder() || weatherCode == 3;
        int cloudColor = heavy
                ? (darkTheme ? Color.rgb(90, 104, 122) : Color.rgb(120, 138, 158))
                : Color.WHITE;
        int count = heavy ? 5 : 3;
        for (int i = 0; i < count; i++) {
            float speed = 0.5f + i * 0.22f;
            float travel = frac(phase * speed + i * 0.31f);
            float cx = -dp(70) + travel * (w + dp(140));
            float cy = h * (0.18f + 0.16f * (i % 3)) + (float) Math.sin(phase * Math.PI * 2 + i) * dp(3);
            float scale = 0.8f + (i % 3) * 0.28f;
            drawCloud(canvas, cx, cy, scale, cloudColor, heavy ? 235 : 225);
        }
    }

    private void drawCloud(Canvas canvas, float cx, float cy, float scale, int color, int alpha) {
        paint.setColor(color);
        paint.setAlpha(alpha);
        canvas.drawCircle(cx, cy, dp(22) * scale, paint);
        canvas.drawCircle(cx + dp(24) * scale, cy + dp(4) * scale, dp(17) * scale, paint);
        canvas.drawCircle(cx - dp(24) * scale, cy + dp(5) * scale, dp(15) * scale, paint);
        canvas.drawRoundRect(new RectF(cx - dp(38) * scale, cy, cx + dp(40) * scale, cy + dp(18) * scale),
                dp(12) * scale, dp(12) * scale, paint);
        paint.setAlpha(255);
    }

    private void drawRain(Canvas canvas, float w, float h) {
        paint.setColor(Color.argb(190, 187, 222, 251));
        paint.setStrokeWidth(dp(2.2f));
        paint.setStrokeCap(Paint.Cap.ROUND);
        float slant = dp(5);
        float len = dp(15);
        for (int i = 0; i < 42; i++) {
            float x = frac(i * 0.7548777f) * (w + dp(30)) - dp(15);
            float fall = frac(phase * 3.2f + i * 0.173f);
            float y = fall * (h + dp(30)) - dp(20);
            canvas.drawLine(x, y, x - slant, y + len, paint);
        }
    }

    private void drawLightning(Canvas canvas, float w, float h) {
        double flash = Math.sin(phase * Math.PI * 2 * 3);
        if (flash < 0.55) return;
        int alpha = (int) (255 * Math.min(1.0, (flash - 0.55) / 0.45));
        float cx = w * 0.62f;
        float top = h * 0.30f;
        Path bolt = new Path();
        bolt.moveTo(cx, top);
        bolt.lineTo(cx - dp(14), top + dp(34));
        bolt.lineTo(cx - dp(2), top + dp(34));
        bolt.lineTo(cx - dp(18), top + dp(72));
        bolt.lineTo(cx + dp(16), top + dp(28));
        bolt.lineTo(cx + dp(4), top + dp(28));
        bolt.lineTo(cx + dp(20), top);
        bolt.close();
        paint.setColor(Color.rgb(255, 235, 59));
        paint.setAlpha(alpha);
        canvas.drawPath(bolt, paint);
        paint.setAlpha(Math.min(90, alpha));
        paint.setColor(Color.WHITE);
        canvas.drawRect(0, 0, w, h, paint);
        paint.setAlpha(255);
    }

    private void drawFog(Canvas canvas, float w, float h) {
        paint.setColor(Color.argb(120, 236, 239, 241));
        paint.setStrokeWidth(dp(7));
        paint.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 0; i < 4; i++) {
            float y = h * (0.45f + i * 0.14f);
            float offset = (float) Math.sin(phase * Math.PI * 2 + i * 1.3) * dp(18);
            canvas.drawLine(dp(16) + offset, y, w * 0.55f + offset, y, paint);
            canvas.drawLine(w * 0.45f - offset, y + dp(9), w - dp(16) - offset, y + dp(9), paint);
        }
    }

    private float frac(float value) {
        return value - (float) Math.floor(value);
    }

    private int blend(int color, int target, float ratio) {
        int r = (int) (Color.red(color) * (1 - ratio) + Color.red(target) * ratio);
        int g = (int) (Color.green(color) * (1 - ratio) + Color.green(target) * ratio);
        int b = (int) (Color.blue(color) * (1 - ratio) + Color.blue(target) * ratio);
        return Color.rgb(r, g, b);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
