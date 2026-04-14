package com.gotg.audio;

import javax.sound.sampled.*;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import com.gotg.data.GameSettings;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Sound effects and ambient music manager using javax.sound.sampled.
 * Supports overlapping SFX playback by creating new clip instances per play,
 * and a looping ambient music track synthesized in memory.
 */
public class AudioManager {
    private static AudioManager instance;
    private final Map<SoundEffect, byte[]> soundDataCache;
    private boolean enabled = true;
    private boolean ambientEnabled = true;
    private float volume = 0.8f;
    private float ambientVolume = 0.3f;
    private final ExecutorService executor = Executors.newCachedThreadPool();

    // Ambient music state
    private Clip ambientClip;
    private boolean ambientPlaying = false;

    private AudioManager() {
        soundDataCache = new HashMap<>();
        // Restore persisted audio settings
        GameSettings settings = GameSettings.getInstance();
        this.enabled = settings.isSoundEnabled();
        this.ambientEnabled = settings.isAmbientEnabled();
        this.volume = settings.getVolume();
        this.ambientVolume = settings.getAmbientVolume();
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

        executor.submit(() -> {
            try {
                AudioInputStream audioIn = AudioSystem.getAudioInputStream(
                    new ByteArrayInputStream(data));
                Clip clip = AudioSystem.getClip();
                clip.open(audioIn);
                setVolume(clip, volume);
                clip.start();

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

    // ---- Ambient music ----

    /**
     * Starts the ambient background music loop. If already playing, this is a no-op.
     * The ambient track is a gentle synthesized drone generated in memory.
     */
    public synchronized void startAmbient() {
        if (ambientPlaying || !ambientEnabled) return;
        try {
            byte[] wavData = generateAmbientWav();
            AudioInputStream audioIn = AudioSystem.getAudioInputStream(
                new ByteArrayInputStream(wavData));
            ambientClip = AudioSystem.getClip();
            ambientClip.open(audioIn);
            setVolume(ambientClip, ambientVolume);
            ambientClip.loop(Clip.LOOP_CONTINUOUSLY);
            ambientPlaying = true;
        } catch (Exception e) {
            System.err.println("Failed to start ambient music: " + e.getMessage());
        }
    }

    /**
     * Stops the ambient background music loop.
     */
    public synchronized void stopAmbient() {
        if (ambientClip != null) {
            ambientPlaying = false;
            ambientClip.stop();
            ambientClip.close();
            ambientClip = null;
        }
    }

    /**
     * Generates a 16-second Spanish colonial war march WAV in memory.
     * Phrygian-mode chord progression (Am-G-F-E) with marching snare rhythm,
     * bass drone, and brass-like harmonics for a martial colonial atmosphere.
     */
    private byte[] generateAmbientWav() {
        float sampleRate = 44100f;
        int durationSeconds = 16;
        int numSamples = (int) (sampleRate * durationSeconds);
        int channels = 1;
        int bitsPerSample = 16;

        // Chord frequencies for the Spanish Phrygian progression: Am - G - F - E
        // Each chord lasts 4 seconds (4 beats at 60 BPM march tempo)
        double[][] chords = {
            {110.0, 130.81, 164.81, 220.0, 329.63},  // Am: A2, C3, E3, A3, E4
            {98.0, 123.47, 146.83, 196.0, 293.66},   // G:  G2, B2, D3, G3, D4
            {87.31, 110.0, 130.81, 174.61, 261.63},  // F:  F2, A2, C3, F3, C4
            {82.41, 103.83, 123.47, 164.81, 246.94},  // E:  E2, G#2, B2, E3, B3
        };
        double[][] chordAmps = {
            {0.20, 0.15, 0.18, 0.12, 0.08},   // Am balance
            {0.20, 0.15, 0.18, 0.12, 0.08},   // G balance
            {0.20, 0.15, 0.18, 0.12, 0.08},   // F balance
            {0.22, 0.14, 0.16, 0.14, 0.09},   // E (dominant) — slightly brighter
        };
        double chordDuration = 4.0; // seconds per chord

        // Marching snare pattern: 2-beat feel per chord (8 beats total)
        double bpm = 60.0;
        double beatDuration = 60.0 / bpm;

        short[] samples = new short[numSamples];
        for (int i = 0; i < numSamples; i++) {
            double t = i / sampleRate;
            double sample = 0.0;

            // Determine which chord we're on
            int chordIdx = (int) (t / chordDuration) % 4;
            double chordTime = t - chordIdx * chordDuration;
            double[] freqs = chords[chordIdx];
            double[] amps = chordAmps[chordIdx];

            // --- Harmonic pad (brass-like with odd harmonics) ---
            for (int h = 0; h < freqs.length; h++) {
                double f = freqs[h];
                double a = amps[h];
                // Add odd harmonics for brass timbre
                sample += a * 1.0 * Math.sin(2 * Math.PI * f * t);             // fundamental
                sample += a * 0.35 * Math.sin(2 * Math.PI * f * 3 * t);        // 3rd harmonic
                sample += a * 0.15 * Math.sin(2 * Math.PI * f * 5 * t);        // 5th harmonic
                sample += a * 0.06 * Math.sin(2 * Math.PI * f * 7 * t);         // 7th harmonic
            }

            // --- Sub-bass drone on the chord root ---
            sample += 0.12 * Math.sin(2 * Math.PI * freqs[0] * 0.5 * t);  // root an octave lower

            // --- Slow swell LFO on the pad ---
            double padLfo = 0.7 + 0.3 * Math.sin(2 * Math.PI * 0.5 * t);
            sample *= padLfo;

            // --- Marching snare drum ---
            double beatPos = t % beatDuration;
            double beatIdx = t / beatDuration;
            boolean isDownbeat = ((int) beatIdx) % 2 == 0;

            // Snare hit: short burst of filtered noise with fast decay
            double snareAttack = 0.008;  // 8ms attack
            double snareDecay = 0.08;    // 80ms decay
            if (beatPos < snareAttack + snareDecay) {
                double snareEnv;
                if (beatPos < snareAttack) {
                    snareEnv = beatPos / snareAttack;
                } else {
                    snareEnv = Math.exp(-(beatPos - snareAttack) / (snareDecay * 0.3));
                }
                // Pseudo-random noise using a simple hash
                long noiseSeed = (long)(t * sampleRate);
                double noise = ((double)((noiseSeed * 1103515245L + 12345L) & 0x7fffffff) / 0x7fffffff - 0.5) * 2.0;
                // Mix in a low thump for the drum body
                double drumBody = Math.sin(2 * Math.PI * 150.0 * t) * Math.exp(-beatPos / 0.03);
                double snareVol = isDownbeat ? 0.12 : 0.08;
                sample += snareVol * snareEnv * (0.6 * noise + 0.4 * drumBody);
            }

            // --- Off-beat bass drum (on beats 2 and 4) ---
            if (!isDownbeat) {
                double kickEnv = Math.exp(-beatPos / 0.06);
                sample += 0.15 * kickEnv * Math.sin(2 * Math.PI * 55.0 * t);
            }

            // --- Chord transition crossfade (0.3s overlap) ---
            double crossfade = 0.3;
            if (chordTime < crossfade) {
                // Fade in current chord
                double fadeIn = chordTime / crossfade;
                // Blend with previous chord tail
                int prevChordIdx = (chordIdx + 3) % 4;
                double[] prevFreqs = chords[prevChordIdx];
                double[] prevAmps = chordAmps[prevChordIdx];
                double prevSample = 0.0;
                for (int h = 0; h < prevFreqs.length; h++) {
                    double f = prevFreqs[h];
                    double a = prevAmps[h];
                    prevSample += a * 1.0 * Math.sin(2 * Math.PI * f * t);
                    prevSample += a * 0.35 * Math.sin(2 * Math.PI * f * 3 * t);
                    prevSample += a * 0.15 * Math.sin(2 * Math.PI * f * 5 * t);
                }
                prevSample += 0.12 * Math.sin(2 * Math.PI * prevFreqs[0] * 0.5 * t);
                prevSample *= padLfo * (1.0 - fadeIn);
                sample = sample * fadeIn + prevSample;
            }

            // --- Loop crossfade (first and last 0.5s) ---
            double loopFadeIn = Math.min(1.0, t / 0.5);
            double loopFadeOut = Math.min(1.0, (durationSeconds - t) / 0.5);
            sample *= loopFadeIn * loopFadeOut;

            // Clamp and convert to 16-bit
            int val = (int) (sample * Short.MAX_VALUE);
            val = Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, val));
            samples[i] = (short) val;
        }

        return encodeWav(samples, (int) sampleRate, channels, bitsPerSample);
    }

    /**
     * Encodes PCM sample data into a WAV file byte array.
     */
    private byte[] encodeWav(short[] samples, int sampleRate, int channels, int bitsPerSample) {
        int byteRate = sampleRate * channels * bitsPerSample / 8;
        int blockAlign = channels * bitsPerSample / 8;
        int dataSize = samples.length * blockAlign;
        int fileSize = 36 + dataSize;

        ByteArrayOutputStream out = new ByteArrayOutputStream(44 + dataSize);

        writeString(out, "RIFF");
        writeLEInt(out, fileSize);
        writeString(out, "WAVE");

        writeString(out, "fmt ");
        writeLEInt(out, 16);
        writeLEShort(out, (short) 1);
        writeLEShort(out, (short) channels);
        writeLEInt(out, sampleRate);
        writeLEInt(out, byteRate);
        writeLEShort(out, (short) blockAlign);
        writeLEShort(out, (short) bitsPerSample);

        writeString(out, "data");
        writeLEInt(out, dataSize);
        for (short s : samples) {
            writeLEShort(out, s);
        }

        return out.toByteArray();
    }

    private void writeString(ByteArrayOutputStream out, String s) {
        for (byte b : s.getBytes()) out.write(b);
    }

    private void writeLEInt(ByteArrayOutputStream out, int v) {
        out.write(v & 0xFF);
        out.write((v >> 8) & 0xFF);
        out.write((v >> 16) & 0xFF);
        out.write((v >> 24) & 0xFF);
    }

    private void writeLEShort(ByteArrayOutputStream out, short v) {
        out.write(v & 0xFF);
        out.write((v >> 8) & 0xFF);
    }

    private void setVolume(Clip clip, float volume) {
        try {
            FloatControl gainControl = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            float dB = (float) (Math.log(Math.max(volume, 0.001)) / Math.log(10.0) * 20.0);
            gainControl.setValue(dB);
        } catch (Exception e) {
            // Volume control not available, ignore
        }
    }

    // ---- Setters / Getters ----

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        GameSettings.getInstance().setSoundEnabled(enabled);
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setVolume(float volume) {
        this.volume = Math.max(0f, Math.min(1f, volume));
        GameSettings.getInstance().setVolume(this.volume);
        if (ambientClip != null && ambientPlaying) {
            setVolume(ambientClip, ambientVolume);
        }
    }

    public float getVolume() {
        return volume;
    }

    public void setAmbientEnabled(boolean enabled) {
        this.ambientEnabled = enabled;
        GameSettings.getInstance().setAmbientEnabled(enabled);
        if (!enabled) {
            stopAmbient();
        }
    }

    public boolean isAmbientEnabled() {
        return ambientEnabled;
    }

    public void setAmbientVolume(float volume) {
        this.ambientVolume = Math.max(0f, Math.min(1f, volume));
        GameSettings.getInstance().setAmbientVolume(this.ambientVolume);
        if (ambientClip != null && ambientPlaying) {
            setVolume(ambientClip, ambientVolume);
        }
    }

    public float getAmbientVolume() {
        return ambientVolume;
    }

    public boolean isAmbientPlaying() {
        return ambientPlaying;
    }
}
