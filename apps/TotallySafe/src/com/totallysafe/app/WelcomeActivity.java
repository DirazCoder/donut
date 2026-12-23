package com.totallysafe.app;

import android.app.Activity;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;

public class WelcomeActivity extends Activity {
    private static final int SHOW_MS = 6000;

    private final Handler handler = new Handler();
    private DiscoView disco;
    private MediaPlayer player;
    private boolean started;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        disco = new DiscoView(this);
        disco.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                finish();
            }
        });
        setContentView(disco);
    }

    // The lock screen holds focus at boot, so this waits until someone can actually see us.
    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (!hasFocus || started) {
            return;
        }
        started = true;
        disco.start();
        player = MediaPlayer.create(this, R.raw.salam);
        if (player != null) {
            player.start();
        }
        handler.postDelayed(new Runnable() {
            public void run() {
                finish();
            }
        }, SHOW_MS);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (player != null) {
            player.release();
            player = null;
        }
        super.onDestroy();
    }
}
