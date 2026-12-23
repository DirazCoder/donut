package com.totallysafe.app;

import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.Handler;

import java.util.Random;

/** Synthesizes the explosion so the app needs no audio file. */
class Boom {
    private static final int RATE = 22050;

    static void play() {
        short[] samples = new short[RATE * 3 / 2];
        Random random = new Random();
        float rumble = 0;
        for (int i = 0; i < samples.length; i++) {
            float fade = 1f - i / (float) samples.length;
            // Low-pass filtered noise sounds like a rumble instead of static.
            rumble += 0.12f * (random.nextFloat() * 2 - 1 - rumble);
            float loud = Math.max(-1f, Math.min(1f, rumble * 4));
            samples[i] = (short) (loud * fade * fade * Short.MAX_VALUE);
        }
        final AudioTrack track = new AudioTrack(AudioManager.STREAM_MUSIC, RATE,
                AudioFormat.CHANNEL_CONFIGURATION_MONO, AudioFormat.ENCODING_PCM_16BIT,
                samples.length * 2, AudioTrack.MODE_STATIC);
        if (track.getState() == AudioTrack.STATE_UNINITIALIZED) {
            track.release();
            return;
        }
        track.write(samples, 0, samples.length);
        track.play();
        new Handler().postDelayed(new Runnable() {
            public void run() {
                track.release();
            }
        }, 2000);
    }
}
