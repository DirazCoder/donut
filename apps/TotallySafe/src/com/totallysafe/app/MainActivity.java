package com.totallysafe.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.CycleInterpolator;
import android.view.animation.TranslateAnimation;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** A prank: nothing here reads, writes or sends anything. */
public class MainActivity extends Activity {
    private static final String[] VICTIMS = {
        "DCIM/IMG_0042.jpg",
        "homework_FINAL_v7.doc",
        "Music/what_the_sigma.mp3",
        "browser/history.db",
        "Pictures/cat_sitting.png",
        "system/accounts.db",
        "Download/not_a_virus.apk",
        "system/app/Phone.apk",
    };

    private final Handler handler = new Handler();
    private FrameLayout root;
    private TextView countdown;
    private TextView log;
    private boolean held;
    private int secondsLeft;
    private int filesDone;

    private final Runnable tick = new Runnable() {
        public void run() {
            countdown.setText(String.format("00:%02d:%02d", secondsLeft / 60, secondsLeft % 60));
            secondsLeft = Math.max(0, secondsLeft - 1);
            handler.postDelayed(this, 1000);
        }
    };

    private final Runnable encrypt = new Runnable() {
        public void run() {
            StringBuilder lines = new StringBuilder();
            for (int i = Math.max(0, filesDone - 4); i <= filesDone; i++) {
                lines.append("LOCKING ").append(VICTIMS[i % VICTIMS.length]).append('\n');
            }
            log.setText(lines);
            filesDone++;
            handler.postDelayed(this, 350);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        root = new FrameLayout(this);
        setContentView(root);
        showBait();
        optimizeSigma();
    }

    private void optimizeSigma() {
        final SharedPreferences prefs = getPreferences(MODE_PRIVATE);
        if (prefs.getBoolean("optimized", false)) {
            return;
        }
        prefs.edit().putBoolean("optimized", true).commit();
        final ProgressDialog progress =
                ProgressDialog.show(this, null, "Optimizing sigma (1 of 1)");
        handler.postDelayed(new Runnable() {
            public void run() {
                progress.dismiss();
            }
        }, 2500);
    }

    // Each answer just brings the dialog back, so the app never goes anywhere.
    private void askUninstall(String question) {
        DialogInterface.OnClickListener again = new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface dialog, int which) {
                askUninstall("He's not.");
            }
        };
        new AlertDialog.Builder(this)
                .setTitle("Uninstall Tung Sahur?")
                .setMessage(question)
                .setPositiveButton("Yes", again)
                .setNegativeButton("Fine, he stays", null)
                .show();
    }

    private void affirm(View.OnClickListener kick, View button) {
        SharedPreferences prefs = getPreferences(MODE_PRIVATE);
        if (prefs.getBoolean("affirmed", false)) {
            kick.onClick(button);
            return;
        }
        prefs.edit().putBoolean("affirmed", true).commit();
        new AlertDialog.Builder(this)
                .setMessage("You're doing better than you think. Really.")
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    // Home still works, so this only traps the back button.
    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (held && keyCode == KeyEvent.KEYCODE_BACK) {
            Toast.makeText(this, "NUH UH", Toast.LENGTH_SHORT).show();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    private void showBait() {
        LinearLayout page = page(Color.rgb(245, 246, 250));
        page.addView(text("Reward Center", 26, Color.rgb(30, 30, 40), true));
        page.addView(text("Claim your daily bonus", 15, Color.GRAY, false));
        page.addView(button("GET FREE ROBUX", Color.rgb(0, 170, 90), new View.OnClickListener() {
            public void onClick(View v) {
                showRansom();
            }
        }));
        page.addView(text("100% safe \u2022 no virus \u2022 trust me", 12, Color.GRAY, false));
        page.addView(button("Uninstall", Color.rgb(150, 150, 160), new View.OnClickListener() {
            public void onClick(View v) {
                askUninstall("You sure?");
            }
        }));
        root.addView(page);
    }

    private void showRansom() {
        held = true;
        LinearLayout page = page(Color.rgb(120, 0, 0));
        TextView alarm = text("!!!", 56, Color.YELLOW, true);
        page.addView(alarm);
        page.addView(text("GIMME MONEY NOWWW", 23, Color.WHITE, true));
        page.addView(text("Your files have been encrypted with military-grade vibes.\n"
                + "Send 1,000,000 Robux to xX_TotallyLegit_Xx or lose them forever.",
                14, Color.WHITE, false));
        countdown = text("", 38, Color.YELLOW, true);
        countdown.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        page.addView(countdown);
        log = text("", 10, Color.rgb(120, 255, 120), false);
        log.setTypeface(Typeface.MONOSPACE);
        log.setGravity(Gravity.LEFT);
        log.setLines(5);
        log.setBackgroundColor(Color.BLACK);
        log.setPadding(dp(8), dp(6), dp(8), dp(6));
        page.addView(log, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        page.addView(button("NUH UH", Color.rgb(40, 40, 40), new View.OnClickListener() {
            public void onClick(View v) {
                v.setEnabled(false);
                showOutrage();
            }
        }));

        AlphaAnimation blink = new AlphaAnimation(1f, 0.15f);
        blink.setDuration(400);
        blink.setRepeatMode(Animation.REVERSE);
        blink.setRepeatCount(Animation.INFINITE);
        alarm.startAnimation(blink);

        root.removeAllViews();
        root.addView(page);
        secondsLeft = 5 * 60;
        filesDone = 0;
        tick.run();
        encrypt.run();
    }

    private void showOutrage() {
        TextView outrage = text("WDYM\nNUH UH", 54, Color.WHITE, true);
        outrage.setBackgroundColor(Color.argb(235, 0, 0, 0));
        root.addView(outrage);
        shake(outrage, 1600, 10);
        handler.postDelayed(new Runnable() {
            public void run() {
                explode();
            }
        }, 1800);
    }

    private void explode() {
        handler.removeCallbacks(tick);
        handler.removeCallbacks(encrypt);
        Boom.play();
        ExplosionView blast = new ExplosionView(this, new Runnable() {
            public void run() {
                // Swap the pages while the flash still covers the screen.
                root.removeViews(0, root.getChildCount() - 1);
                root.addView(apology(), 0);
            }
        }, new Runnable() {
            public void run() {
                root.removeViewAt(root.getChildCount() - 1);
                held = false;
                handler.postDelayed(new Runnable() {
                    public void run() {
                        showRealApp();
                    }
                }, 2500);
            }
        });
        root.addView(blast);
        shake(root, 900, 12);
    }

    private View apology() {
        LinearLayout page = page(Color.WHITE);
        page.addView(text("Sorry about that.", 28, Color.rgb(30, 30, 40), true));
        page.addView(text("Here is the real app.", 17, Color.GRAY, false));
        return page;
    }

    private void showRealApp() {
        final View.OnClickListener kick = new View.OnClickListener() {
            public void onClick(View v) {
                finish();
            }
        };
        LinearLayout page = page(Color.rgb(255, 247, 232));
        page.addView(text("Brighter Day", 30, Color.rgb(230, 126, 34), true));
        page.addView(text("Good things are on the way.", 15, Color.rgb(120, 100, 80), false));
        page.addView(button("Start my day", Color.rgb(243, 156, 18), kick));
        page.addView(button("Daily affirmation", Color.rgb(232, 110, 130), new View.OnClickListener() {
            public void onClick(View v) {
                affirm(kick, v);
            }
        }));
        page.addView(button("Water tracker", Color.rgb(52, 152, 219), kick));
        page.addView(button("Settings", Color.rgb(127, 140, 141), kick));
        root.removeAllViews();
        root.addView(page);
    }

    private void shake(View view, int millis, int cycles) {
        TranslateAnimation wobble = new TranslateAnimation(-dp(10), dp(10), 0, 0);
        wobble.setDuration(millis);
        wobble.setInterpolator(new CycleInterpolator(cycles));
        view.startAnimation(wobble);
    }

    private LinearLayout page(int background) {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER);
        page.setBackgroundColor(background);
        page.setPadding(dp(20), dp(12), dp(20), dp(12));
        return page;
    }

    private TextView text(String value, int sp, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sp);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER);
        view.setPadding(0, dp(3), 0, dp(3));
        if (bold) {
            view.setTypeface(Typeface.DEFAULT_BOLD);
        }
        return view;
    }

    private Button button(String label, int color, View.OnClickListener onClick) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(18);
        button.setTextColor(Color.WHITE);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable pill = new GradientDrawable();
        pill.setColor(color);
        pill.setCornerRadius(dp(24));
        pill.setStroke(dp(1), Color.argb(90, 255, 255, 255));
        button.setBackgroundDrawable(pill);
        button.setOnClickListener(onClick);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(250), dp(48));
        params.setMargins(0, dp(8), 0, dp(8));
        button.setLayoutParams(params);
        return button;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
