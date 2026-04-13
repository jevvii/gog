package com.gotg.audio;

import javax.sound.sampled.*;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Sound effects manager using javax.sound.sampled.
 * Supports overlapping playback by creating new clip instances per play.
 */
public class AudioManager {
    private static AudioManager instance;
    private final Map<SoundEffect, byte[]> soundDataCache;
    private boolean enabled = true;
    private float volume = 0.8f;
    private final ExecutorService executor = Executors.newCachedThreadPool();

    private AudioManager() {
        soundDataCache = new HashMap<>();
        preloadSounds();
    }

    public static synchronized AudioManager getInstance() {
        if (instance == null) {
            instance = new AudioManager();
        }
        return instance;
    }

    private void preloadSounds() {
        for (SoundEffect effect : SoundEffect.values()) {
            try {
                loadSound(effect);
            } catch (Exception e) {
                System.err.println("Failed to load sound: " + effect.getFilename());
            }
        }
    }

    private void loadSound(SoundEffect effect) {
        String path = "/sounds/" + effect.getFilename();
        try (InputStream is = getClass().getResourceAsStream(path)) {
            if (is == null) {
                System.err.println("Sound not found: " + path);
                return;
            }
            byte[] data = is.readAllBytes();
            soundDataCache.put(effect, data);
        } catch (IOException e) {
            System.err.println("Failed to read sound: " + path);
        }
    }

    public void play(SoundEffect effect) {
        if (!enabled) return;

        byte[] data = soundDataCache.get(effect);
        if (data == null) return;

        // Play on a background thread so we don't block the EDT
        executor.submit(() -> {
            try {
                AudioInputStream audioIn = AudioSystem.getAudioInputStream(
                    new java.io.ByteArrayInputStream(data));
                Clip clip = AudioSystem.getClip();
                clip.open(audioIn);
                setVolume(clip, volume);
                clip.start();

                // Close the clip when done playing
                clip.addLineListener(event -> {
                    if (event.getType() == LineEvent.Type.STOP) {
                        clip.close();
                    }
                });
            } catch (Exception e) {
                // Sound playback failed, ignore
            }
        });
    }

    private void setVolume(Clip clip, float volume) {
        try {
            FloatControl gainControl = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            float dB = (float) (Math.log(Math.max(volume, 0.01)) / Math.log(10.0) * 20.0);
            gainControl.setValue(dB);
        } catch (Exception e) {
            // Volume control not available, ignore
        }
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public void setVolume(float volume) {
        this.volume = Math.max(0f, Math.min(1f, volume));
    }

    public boolean isEnabled() {
        return enabled;
    }

    public float getVolume() {
        return volume;
    }
}
