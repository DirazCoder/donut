package com.totallysafe.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.View;

class DiscoView extends View {
    private static final int BEAT_MS = 460;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF beam = new RectF();
    private long start;

    DiscoView(Context context) {
        super(context);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setTextAlign(Paint.Align.CENTER);
    }

    void start() {
        start = SystemClock.uptimeMillis();
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        long elapsed = start == 0 ? 0 : SystemClock.uptimeMillis() - start;
        float width = getWidth();
        float height = getHeight();
        float density = getResources().getDisplayMetrics().density;
        int beat = (int) (elapsed / BEAT_MS);

        canvas.drawColor(hsv(beat * 67, 0.85f, 0.35f));
        drawBeams(canvas, width, height, elapsed);
        drawBall(canvas, width / 2, height * 0.17f, 46 * density, elapsed);
        drawBouncing(canvas, "WELCOME TO", height * 0.48f, 38 * density, elapsed);
        drawBouncing(canvas, "COOL ROM", height * 0.66f, 52 * density, elapsed + BEAT_MS / 2);
        drawBouncing(canvas, "made by some random dev", height * 0.85f, 18 * density, elapsed);

        if (start != 0) {
            postInvalidateDelayed(16);
        }
    }

    private void drawBeams(Canvas canvas, float width, float height, long elapsed) {
        float reach = height * 1.3f;
        beam.set(width / 2 - reach, height * 0.17f - reach,
                width / 2 + reach, height * 0.17f + reach);
        for (int i = 0; i < 8; i++) {
            paint.setColor(hsv(i * 45 + elapsed / 8, 1f, 1f));
            paint.setAlpha(70);
            canvas.drawArc(beam, i * 45 + elapsed / 18f, 18, true, paint);
        }
    }

    private void drawBall(Canvas canvas, float x, float y, float radius, long elapsed) {
        paint.setColor(Color.LTGRAY);
        canvas.drawCircle(x, y, radius, paint);
        float tile = radius / 4;
        for (int row = -4; row < 4; row++) {
            for (int column = -4; column < 4; column++) {
                float left = x + column * tile;
                float top = y + row * tile;
                float dx = left + tile / 2 - x;
                float dy = top + tile / 2 - y;
                if (dx * dx + dy * dy < radius * radius * 0.8f) {
                    long glint = (row * 37 + column * 91 + elapsed / 90) % 7;
                    paint.setColor(glint == 0 ? Color.WHITE : hsv(column * 30 + row * 50, 0.2f, 0.7f));
                    canvas.drawRect(left + 1, top + 1, left + tile - 1, top + tile - 1, paint);
                }
            }
        }
    }

    private void drawBouncing(Canvas canvas, String words, float baseline, float size, long elapsed) {
        paint.setTextSize(size);
        float room = getWidth() * 0.92f;
        if (paint.measureText(words) > room) {
            paint.setTextSize(size * room / paint.measureText(words));
        }
        float x = (getWidth() - paint.measureText(words)) / 2;
        for (int i = 0; i < words.length(); i++) {
            String letter = words.substring(i, i + 1);
            float letterWidth = paint.measureText(letter);
            double phase = Math.PI * elapsed / BEAT_MS + i * 0.35;
            float air = (float) Math.abs(Math.sin(phase));
            // Letters squash wide as they land and stretch tall in the air.
            float squash = 0.45f * (float) Math.pow(1 - air, 4);
            float stretch = 0.2f * air;
            float centre = x + letterWidth / 2;
            float y = baseline - air * paint.getTextSize() * 0.9f;

            canvas.save();
            canvas.scale(1 + squash - stretch / 2, 1 - squash + stretch, centre, y);
            paint.setColor(Color.BLACK);
            canvas.drawText(letter, centre + 3, y + 3, paint);
            paint.setColor(hsv(i * 36 + elapsed / 4, 0.55f, 1f));
            canvas.drawText(letter, centre, y, paint);
            canvas.restore();
            x += letterWidth;
        }
    }

    private static int hsv(long hue, float saturation, float value) {
        return Color.HSVToColor(new float[] {hue % 360, saturation, value});
    }
}
