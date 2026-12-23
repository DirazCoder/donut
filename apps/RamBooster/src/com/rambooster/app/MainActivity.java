package com.rambooster.app;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final String[] STEPS = {
        "Locating RAM...",
        "RAM located. Probably.",
        "Boosting blindly...",
        "Yelling at background apps...",
        "Downloading more RAM from a guy...",
        "Blowing into the charging port...",
        "Almost there (we say this to everyone)",
    };

    private final Handler handler = new Handler();
    private LinearLayout page;
    private ProgressBar bar;
    private TextView status;
    private int percent;
    private boolean boosting;
    private boolean droppedRam;
    private boolean beggedToStay;

    private final Runnable boost = new Runnable() {
        public void run() {
            if (percent == 73 && !droppedRam) {
                droppedRam = true;
                percent = 12;
                bar.setProgress(percent);
                status.setText("oh no. we dropped the RAM. picking it up...");
                handler.postDelayed(this, 2500);
                return;
            }
            percent++;
            bar.setProgress(percent);
            status.setText(STEPS[percent * STEPS.length / 100] + "  " + percent + "%");
            if (percent < 99) {
                handler.postDelayed(this, 70);
            } else {
                // The long stall at 99% is the joke.
                handler.postDelayed(new Runnable() {
                    public void run() {
                        showResults();
                    }
                }, 4000);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        showWelcome();
    }

    @Override
    protected void onDestroy() {
        // Drops the pending tick and the 99% stall so neither touches a dead activity.
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private void showWelcome() {
        newPage("Welcome to RAM Booster",
                "Professional memory optimisation for your device.");
        addButton("Get started", new View.OnClickListener() {
            public void onClick(View v) {
                showSales();
            }
        });
    }

    private void showSales() {
        newPage("Recommended for you",
                "Especially if your phone has said nothing about RAM. That is how you know "
                + "it's serious.\n\n"
                + "We are here to boost your RAM. Blindly.\n\n"
                + "2M customers defo experienced higher performance, even on absolute "
                + "dogshit devices.\n\n"
                + "\"my phone is same but i feel different\" - Kevin, verified human");
        addButton("BOOST MY RAM", new View.OnClickListener() {
            public void onClick(View v) {
                startBoost();
            }
        });
    }

    private void startBoost() {
        newPage("Boosting", "Do not look directly at the RAM.");
        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        page.addView(bar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        status = addText("", 16, 0xffbbbbbb);
        percent = 0;
        boosting = true;
        droppedRam = false;
        beggedToStay = false;
        handler.post(boost);
    }

    // Activity.onBackPressed() doesn't exist until API 5. Only the first press is swallowed.
    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK && boosting && !beggedToStay) {
            beggedToStay = true;
            Toast.makeText(this, "pls. the RAM can see you leaving", Toast.LENGTH_LONG).show();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    private void showResults() {
        boosting = false;
        newPage("Boost complete!",
                "RAM before: yes\nRAM after: yes\nGained: -3 MB (that's us, we live here now)"
                + "\n\nFeels faster though, right?");
        addButton("omg yes", new View.OnClickListener() {
            public void onClick(View v) {
                newPage("Thank you", "You are now customer 2,000,001. You cannot leave the "
                        + "statistic.");
            }
        });
        addButton("no", new View.OnClickListener() {
            private final String[] pleas = {"are you sure", "think of Kevin", "Kevin is crying"};
            private int refusals;

            public void onClick(View v) {
                if (refusals < pleas.length) {
                    ((Button) v).setText(pleas[refusals++]);
                } else {
                    showUpsell();
                }
            }
        });
    }

    private void showUpsell() {
        newPage("Skill issue",
                "Have you tried believing harder?\n\nOr upgrade to RAM Booster Pro Max Ultra: "
                + "the same nothing, but the bar is gold. Only $0.00, billed to your dignity.");
        addButton("Boost again, with belief", new View.OnClickListener() {
            public void onClick(View v) {
                startBoost();
            }
        });
    }

    private void newPage(String title, String body) {
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER);
        page.setPadding(24, 24, 24, 24);
        addText(title, 26, 0xffffffff);
        addText(body, 16, 0xffbbbbbb);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(0xff121212);
        scroll.addView(page);
        setContentView(scroll);
    }

    private TextView addText(String text, int size, int colour) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(colour);
        view.setGravity(Gravity.CENTER);
        view.setPadding(0, 0, 0, 20);
        page.addView(view);
        return view;
    }

    private void addButton(String label, View.OnClickListener listener) {
        Button button = new Button(this);
        button.setText(label);
        button.setOnClickListener(listener);
        page.addView(button);
    }
}
