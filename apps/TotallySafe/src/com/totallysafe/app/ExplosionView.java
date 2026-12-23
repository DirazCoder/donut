package com.totallysafe.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;

import java.util.Random;

class ExplosionView extends View {
    private static final int DURATION_MS = 1800;
    private static final int PEAK_MS = 350;
    private static final int[] COLORS = {
        Color.WHITE, Color.YELLOW, Color.rgb(255, 140, 0), Color.RED, Color.DKGRAY,
    };

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[][] sparks = new float[160][4];
    private final Runnable atPeak;
    private final Runnable atEnd;
    private long start;
    private boolean peaked;
    private boolean ended;

    ExplosionView(Context context, Runnable atPeak, Runnable atEnd) {
        super(context);
        this.atPeak = atPeak;
        this.atEnd = atEnd;
        Random random = new Random();
        for (float[] spark : sparks) {
            double angle = random.nextDouble() * Math.PI * 2;
            float speed = 0.15f + random.nextFloat() * 0.85f;
            spark[0] = (float) Math.cos(angle) * speed;
            spark[1] = (float) Math.sin(angle) * speed;
            spark[2] = 3 + random.nextFloat() * 12;
            spark[3] = random.nextInt(COLORS.length);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (start == 0) {
            start = SystemClock.uptimeMillis();
        }
        long elapsed = SystemClock.uptimeMillis() - start;
        float t = Math.min(1f, elapsed / (float) DURATION_MS);
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float reach = getHeight() * 0.8f;
        float density = getResources().getDisplayMetrics().density;

        float flash = elapsed < PEAK_MS
                ? elapsed / (float) PEAK_MS
                : Math.max(0f, 1f - (elapsed - PEAK_MS) / 600f);
        canvas.drawColor(Color.argb((int) (255 * flash), 255, 240, 200));

        float eased = 1 - (1 - t) * (1 - t) * (1 - t);
        for (float[] spark : sparks) {
            paint.setColor(COLORS[(int) spark[3]]);
            paint.setAlpha((int) (255 * (1 - t)));
            canvas.drawCircle(cx + spark[0] * reach * eased,
                    cy + spark[1] * reach * eased + reach * 0.25f * t * t,
                    spark[2] * density * (1 - t * 0.6f), paint);
        }
        paint.setColor(Color.rgb(255, 120, 0));
        paint.setAlpha((int) (200 * Math.max(0f, 1 - t * 2)));
        canvas.drawCircle(cx, cy, reach * eased, paint);

        // Post the callbacks: changing the view tree from inside a draw pass is unsafe.
        if (!peaked && elapsed >= PEAK_MS) {
            peaked = true;
            post(atPeak);
        }
        if (t < 1f) {
            invalidate();
        } else if (!ended) {
            ended = true;
            post(atEnd);
        }
    }
}
