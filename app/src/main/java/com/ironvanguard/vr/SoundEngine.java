package com.ironvanguard.vr;

import android.media.AudioManager;
import android.media.AudioTrack;
import android.content.Context;

/** Synthesizes gunshots, impacts, explosions and UI sounds on the fly — zero audio assets. */
final class SoundEngine {
    static final int PISTOL = 0, SMG = 1, RIFLE = 2, SHOTGUN = 3, SNIPER = 4,
            LMG = 5, ROCKET = 6, DRY = 7, RELOAD = 8, FLESH = 9, METAL = 10,
            DIRT = 11, EXPLOSION = 12, HIT = 13, FOOTSTEP = 14, COUNT = 15;

    private final short[][] clips = new short[COUNT][];
    private final AudioTrack[] pool = new AudioTrack[10];
    private final short[] scratch = new short[24000];
    private final short[] stereo = new short[48000];
    private final int rate;
    private int cursor = 0;
    private boolean enabled = true;
    private final Math3D.Rng rng = new Math3D.Rng(918273);

    SoundEngine(Context ctx) {
        AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
        int r = 44100;
        if (am != null) {
            try { r = Integer.parseInt(am.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)); } catch (Exception ignored) {}
        }
        rate = r > 8000 ? r : 44100;
        for (int i = 0; i < pool.length; i++) {
            pool[i] = new AudioTrack(AudioManager.STREAM_MUSIC, rate,
                    android.media.AudioFormat.CHANNEL_OUT_STEREO,
                    android.media.AudioFormat.ENCODING_PCM_16BIT, 48000 * 2, AudioTrack.MODE_STATIC);
        }
        generate();
    }

    void setEnabled(boolean on) { enabled = on; }

    private void generate() {
        clips[PISTOL]    = gunshot(0.19f, 190f, 0.85f, 0.55f, 0.35f);
        clips[SMG]       = gunshot(0.13f, 230f, 0.70f, 0.45f, 0.28f);
        clips[RIFLE]     = gunshot(0.28f, 155f, 1.00f, 0.70f, 0.55f);
        clips[SHOTGUN]   = gunshot(0.42f, 110f, 1.25f, 0.85f, 0.75f);
        clips[SNIPER]    = gunshot(0.58f,  95f, 1.35f, 0.95f, 1.05f);
        clips[LMG]       = gunshot(0.25f, 140f, 0.95f, 0.75f, 0.60f);
        clips[ROCKET]    = whoosh(0.65f, 420f, 90f, 0.9f);
        clips[DRY]       = click(0.045f, 2200f, 0.45f);
        clips[RELOAD]    = click(0.12f, 950f, 0.55f);
        clips[FLESH]     = thud(0.12f, 130f, 0.55f);
        clips[METAL]     = ping(0.22f, 1650f, 0.35f);
        clips[DIRT]      = noiseBurst(0.10f, 600f, 0.28f);
        clips[EXPLOSION] = explosion(0.95f);
        clips[HIT]       = ping(0.06f, 2400f, 0.22f);
        clips[FOOTSTEP]  = thud(0.08f, 95f, 0.22f);
    }

    private short[] gunshot(float dur, float bodyHz, float noiseAmt, float crack, float echo) {
        int n = (int) (dur * rate);
        short[] out = new short[n];
        float lp = 0f, hpPrev = 0f, prevIn = 0f;
        float phase = 0f;
        for (int i = 0; i < n; i++) {
            float t = i / (float) rate;
            float env = (float) Math.exp(-t * (5f / Math.max(dur, 0.05f)));
            float attack = Math3D.clamp(t * 2200f, 0f, 1f);
            float white = rng.range(-1f, 1f);
            lp += (white - lp) * 0.42f;
            float high = white - prevIn * 0.85f;
            prevIn = white;
            hpPrev += (high - hpPrev) * 0.65f;
            float freq = bodyHz * (1f + 1.8f * (float) Math.exp(-t * 40f));
            phase += Math3D.TAU * freq / rate;
            float thump = (float) Math.sin(phase) * (float) Math.exp(-t * 28f);
            float tail = ((float) Math.sin(Math3D.TAU * 88f * t) * 0.18f +
                    (float) Math.sin(Math3D.TAU * 141f * t) * 0.12f) * (float) Math.exp(-t * 6f) * echo;
            float s = (lp * noiseAmt + hpPrev * crack * 0.45f + thump * 0.95f + tail) * env * attack;
            s = (float) Math.tanh(s * 1.7f) * 0.85f;
            out[i] = (short) (Math3D.clamp(s, -1f, 1f) * 30000f);
        }
        return out;
    }

    private short[] whoosh(float dur, float f0, float f1, float amt) {
        int n = (int) (dur * rate);
        short[] out = new short[n];
        float lp = 0f;
        for (int i = 0; i < n; i++) {
            float t = i / (float) rate;
            float k = t / dur;
            float f = Math3D.lerp(f0, f1, k);
            lp += (rng.range(-1f, 1f) - lp) * Math3D.clamp(f / rate * 6f, 0.02f, 0.6f);
            float env = (float) Math.sin(k * Math3D.PI) * (1f - k * 0.4f);
            out[i] = (short) (Math3D.clamp(lp * amt * env * 1.8f, -1f, 1f) * 26000f);
        }
        return out;
    }

    private short[] explosion(float dur) {
        int n = (int) (dur * rate);
        short[] out = new short[n];
        float lp = 0f;
        for (int i = 0; i < n; i++) {
            float t = i / (float) rate;
            float env = (float) Math.exp(-t * 3.6f) * Math3D.clamp(t * 160f, 0f, 1f);
            lp += (rng.range(-1f, 1f) - lp) * 0.14f;
            float sub = (float) Math.sin(Math3D.TAU * (44f - 22f * t) * t) * (float) Math.exp(-t * 3f);
            float s = (float) Math.tanh((lp * 2.6f + sub * 1.1f) * env * 1.3f);
            out[i] = (short) (Math3D.clamp(s, -1f, 1f) * 30000f);
        }
        return out;
    }

    private short[] click(float dur, float freq, float amt) {
        int n = (int) (dur * rate);
        short[] out = new short[n];
        for (int i = 0; i < n; i++) {
            float t = i / (float) rate;
            float env = (float) Math.exp(-t * 90f);
            float s = ((float) Math.sin(Math3D.TAU * freq * t) * 0.5f + rng.range(-1f, 1f) * 0.5f) * env * amt;
            out[i] = (short) (Math3D.clamp(s, -1f, 1f) * 24000f);
        }
        return out;
    }

    private short[] thud(float dur, float hz, float amt) {
        int n = (int) (dur * rate);
        short[] out = new short[n];
        float phase = 0f, lp = 0f;
        for (int i = 0; i < n; i++) {
            float t = i / (float) rate;
            phase += Math3D.TAU * hz * (1f + 1.2f * (float) Math.exp(-t * 45f)) / rate;
            lp += (rng.range(-1f, 1f) - lp) * 0.25f;
            float s = ((float) Math.sin(phase) * 0.75f + lp * 0.35f) * (float) Math.exp(-t * 26f) * amt;
            out[i] = (short) (Math3D.clamp(s, -1f, 1f) * 26000f);
        }
        return out;
    }

    private short[] ping(float dur, float hz, float amt) {
        int n = (int) (dur * rate);
        short[] out = new short[n];
        for (int i = 0; i < n; i++) {
            float t = i / (float) rate;
            float env = (float) Math.exp(-t * 20f);
            float s = ((float) Math.sin(Math3D.TAU * hz * t) +
                    0.4f * (float) Math.sin(Math3D.TAU * hz * 1.63f * t)) * env * amt;
            out[i] = (short) (Math3D.clamp(s, -1f, 1f) * 22000f);
        }
        return out;
    }

    private short[] noiseBurst(float dur, float cutoff, float amt) {
        int n = (int) (dur * rate);
        short[] out = new short[n];
        float lp = 0f;
        float a = Math3D.clamp(cutoff / rate, 0.01f, 0.7f);
        for (int i = 0; i < n; i++) {
            float t = i / (float) rate;
            lp += (rng.range(-1f, 1f) - lp) * a;
            float s = lp * (float) Math.exp(-t * 30f) * amt;
            out[i] = (short) (Math3D.clamp(s, -1f, 1f) * 22000f);
        }
        return out;
    }

    void play(int id, float volume, float pan, float pitch) {
        if (!enabled || id < 0 || id >= COUNT) return;
        short[] src = clips[id];
        if (src == null || src.length == 0) return;
        AudioTrack track = pool[cursor];
        cursor = (cursor + 1) % pool.length;
        try {
            track.stop();
            int n = Math.min(scratch.length, (int) (src.length / Math.max(pitch, 0.5f)));
            if (Math.abs(pitch - 1f) < 0.02f) {
                n = Math.min(src.length, scratch.length);
                System.arraycopy(src, 0, scratch, 0, n);
            } else {
                for (int i = 0; i < n; i++) {
                    float idx = i * pitch;
                    int a = (int) idx;
                    float f = idx - a;
                    int b = Math.min(a + 1, src.length - 1);
                    a = Math.min(a, src.length - 1);
                    scratch[i] = (short) (src[a] * (1f - f) + src[b] * f);
                }
            }
            track.setVolume(Math3D.clamp(volume, 0f, 1f));
            float p = Math3D.clamp(pan, -1f, 1f);
            float gainL = (float) Math.sqrt((1f - p) * 0.5f) * 1.4142f;
            float gainR = (float) Math.sqrt((1f + p) * 0.5f) * 1.4142f;
            for (int i = 0; i < n; i++) {
                int s = scratch[i];
                stereo[i*2] = (short) Math3D.clamp(s * gainL, -32768f, 32767f);
                stereo[i*2+1] = (short) Math3D.clamp(s * gainR, -32768f, 32767f);
            }
            track.write(stereo, 0, n * 2);
            track.play();
        } catch (Exception ignored) {}
    }

    void release() {
        for (AudioTrack t : pool) {
            try { t.stop(); t.release(); } catch (Exception ignored) {}
        }
    }
}
