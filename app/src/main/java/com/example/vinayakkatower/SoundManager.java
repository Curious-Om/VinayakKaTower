package com.example.vinayakkatower;

import android.media.AudioManager;
import android.media.ToneGenerator;

/**
 * ============================================================
 * SoundManager.java — Simple sound effects using ToneGenerator.
 * ============================================================
 *
 * No audio files needed!  We use Android's built-in ToneGenerator
 * to produce short beeps for valid moves, invalid moves, and wins.
 *
 * This keeps the project lightweight and avoids dealing with
 * raw/assets sound files.
 */
public class SoundManager {

    // ToneGenerator produces DTMF-style tones through the speaker
    private ToneGenerator toneGenerator;

    /** Create and initialise the tone generator at 80% volume. */
    public SoundManager() {
        try {
            toneGenerator = new ToneGenerator(AudioManager.STREAM_MUSIC, 80);
        } catch (Exception e) {
            // Some emulators may not support ToneGenerator — fail silently
            toneGenerator = null;
        }
    }

    /**
     * Play a pleasant short tone when a disk is placed successfully.
     */
    public void playValidMove() {
        playTone(ToneGenerator.TONE_PROP_ACK, 100);
    }

    /**
     * Play a low "error" tone when the player tries an illegal move.
     */
    public void playInvalidMove() {
        playTone(ToneGenerator.TONE_PROP_NACK, 150);
    }

    /**
     * Play a celebratory sequence when the puzzle is solved.
     */
    public void playWin() {
        playTone(ToneGenerator.TONE_PROP_BEEP2, 300);
    }

    /**
     * Play a tone when a disk is selected / picked up.
     */
    public void playSelect() {
        playTone(ToneGenerator.TONE_PROP_BEEP, 60);
    }

    /** Internal helper — plays a specific tone for the given duration (ms). */
    private void playTone(int toneType, int durationMs) {
        if (toneGenerator != null) {
            try {
                toneGenerator.startTone(toneType, durationMs);
            } catch (Exception ignored) {
                // Silently ignore if audio isn't available
            }
        }
    }

    /** Release the audio resource when no longer needed. */
    public void release() {
        if (toneGenerator != null) {
            toneGenerator.release();
            toneGenerator = null;
        }
    }
}
