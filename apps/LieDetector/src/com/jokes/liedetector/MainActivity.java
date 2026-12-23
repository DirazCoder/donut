package com.jokes.liedetector;

import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.os.Bundle;
import com.jokes.common.JokeActivity;

public class MainActivity extends JokeActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        home();
    }

    private void home() {
        newPage("Lie Detector", "Say something out loud, then hold your thumb on the scanner.");
        final Runnable verdict = new Runnable() {
            public void run() {
                newPage("LIE", "Confidence: 100%. Disgraceful.");
                addButton("That was the truth", new Runnable() {
                    public void run() {
                        newPage("ALSO A LIE", "Stop digging.");
                        addButton("Try again", new Runnable() {
                            public void run() {
                                home();
                            }
                        });
                    }
                });
            }
        };
        Button scanner = addButton("HOLD THUMB HERE", new Runnable() {
            public void run() {
            }
        });
        scanner.setMinHeight(160);
        scanner.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    handler.postDelayed(verdict, 2500);
                } else if (event.getAction() == MotionEvent.ACTION_UP
                        || event.getAction() == MotionEvent.ACTION_CANCEL) {
                    handler.removeCallbacks(verdict);
                }
                return false;
            }
        });
    }
}
