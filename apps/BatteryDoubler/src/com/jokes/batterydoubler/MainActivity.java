package com.jokes.batterydoubler;

import android.os.Bundle;
import com.jokes.common.JokeActivity;

public class MainActivity extends JokeActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        home();
    }

    private void home() {
        newPage("Battery Doubler", "You have one battery. Embarrassing.");
        addBar(40);
        addButton("DOUBLE IT", new Runnable() {
            public void run() {
                doubled();
            }
        });
    }

    private void doubled() {
        newPage("Battery doubled!", "You now have two batteries. Visually.");
        addBar(40);
        addBar(40);
        addText("Battery life gained: none. Battery pictures gained: one.", 16);
    }
}
