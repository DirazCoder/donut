package com.jokes.common;

import android.app.Activity;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

public abstract class JokeActivity extends Activity {
    protected final Handler handler = new Handler();
    protected LinearLayout page;

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    protected void newPage(String title, String body) {
        // Leaving a page also cancels its pending timers.
        handler.removeCallbacksAndMessages(null);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER);
        page.setPadding(24, 24, 24, 24);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(0xff121212);
        scroll.addView(page);
        setContentView(scroll);
        addText(title, 26);
        addText(body, 16);
    }

    protected TextView addText(String text, int size) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(0xffffffff);
        view.setGravity(Gravity.CENTER);
        view.setPadding(0, 0, 0, 20);
        page.addView(view);
        return view;
    }

    protected Button addButton(String label, final Runnable action) {
        Button button = new Button(this);
        button.setText(label);
        button.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                action.run();
            }
        });
        page.addView(button);
        return button;
    }

    protected ProgressBar addBar(int filled) {
        ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        page.addView(bar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        bar.setProgress(filled);
        return bar;
    }

    // Shows each line for a moment while the bar fills, then runs done.
    protected void fakeWork(String title, final String[] lines, final Runnable done) {
        newPage(title, "");
        final ProgressBar bar = addBar(0);
        final TextView status = addText("", 16);
        handler.post(new Runnable() {
            private int step;

            public void run() {
                if (step == lines.length) {
                    done.run();
                    return;
                }
                status.setText(lines[step]);
                step++;
                bar.setProgress(step * 100 / lines.length);
                handler.postDelayed(this, 1300);
            }
        });
    }
}
