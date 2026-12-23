package com.jokes.antivirusultra;

import android.os.Bundle;
import com.jokes.common.JokeActivity;

public class MainActivity extends JokeActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        home();
    }

    private void home() {
        newPage("Antivirus Ultra", "Your phone is probably fine. Let us fix that.");
        addButton("SCAN NOW", new Runnable() {
            public void run() {
                fakeWork("Scanning", new String[] {
                    "Checking photos (nice ones)", "Judging your ringtone",
                    "Reading nothing, we promise", "Interrogating the calculator",
                    "THREAT DETECTED"
                }, new Runnable() {
                    public void run() {
                        verdict();
                    }
                });
            }
        });
    }

    private void verdict() {
        newPage("1 threat found", "Name: Antivirus Ultra\nDanger: extremely annoying");
        addButton("Remove threat", new Runnable() {
            public void run() {
                newPage("Removal failed", "The threat is hiding inside itself.");
            }
        });
        addButton("Ignore", new Runnable() {
            public void run() {
                newPage("Wise choice", "The threat thanks you and has made itself a sandwich.");
            }
        });
    }
}
