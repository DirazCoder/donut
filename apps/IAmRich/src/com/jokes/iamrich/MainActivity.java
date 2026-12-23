package com.jokes.iamrich;

import android.os.Bundle;
import com.jokes.common.JokeActivity;

public class MainActivity extends JokeActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        home();
    }

    private void home() {
        newPage("I Am Rich", "Price: $999.99\nYou paid: nothing\nDo not tell anyone.");
        addText("\u2666", 160).setTextColor(0xffe11d48);
        addButton("Admire", new Runnable() {
            private int admirations;

            public void run() {
                admirations++;
                addText("Still rich. Admired " + admirations + " times.", 16);
            }
        });
    }
}
