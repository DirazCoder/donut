package com.jokes.phonecooler;

import android.os.Bundle;
import com.jokes.common.JokeActivity;

public class MainActivity extends JokeActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        home();
    }

    private void home() {
        newPage("Phone Cooler", "Blow on the screen, then press the button. We trust you.");
        addButton("I am blowing", new Runnable() {
            public void run() {
                fakeWork("Cooling", new String[] {
                    "Keep blowing", "Harder", "People are looking. Ignore them",
                    "Measuring with no thermometer"
                }, new Runnable() {
                    public void run() {
                        newPage("Cooled!", "Temperature: cooler (vibes)\n"
                                + "Technique: outstanding\nScreen: slightly damp");
                    }
                });
            }
        });
    }
}
