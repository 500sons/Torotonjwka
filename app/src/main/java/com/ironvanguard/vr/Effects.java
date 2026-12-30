package com.ironvanguard.vr;

import android.opengl.GLES30;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;

/** Particles, tracers, shell casings, blood decals, explosions and muzzle-flash lighting. */
final class Effects {
    static final int SPARK = 0, BLOOD = 1, DUST = 2, SMOKE = 3, FIRE = 4, SHELL = 5;

    static final class Particle {
        final float[] pos = new float[3], vel = new float[3];
        float life, maxLife, size, spin;
        int type;
    }

    static final class Tracer {
        final float[] a = new float[3], b = new float[3];
        float life, maxLife, width;
        float[] color;
    }

    static final class Decal {
        final float[] pos = new float[3], up = new float[3], right = new float[3];
        float size, life, alpha;
        boolean blood;
    }

    private final List<Particle> particles = new ArrayList<>();
    private final List<Tracer> tracers = new ArrayList<>();
    private final List<Decal> decals = new ArrayList<>();
    private final Math3D.Rng rng = new Math3D.Rng(7771);
    private boolean bloodEnabled = true;
    int maxParticles = 420;

    final float[] flashPos = new float[]{0,0,0};
    final float[] flashColor = new float[]{0,0,0};
    float flashIntensity;
    float shake;

    void setBloodEnabled(boolean on) { bloodEnabled = on; }

    void muzzleFlash(float[] pos, float size, float[] tint) {
        flashPos[0] = pos[0]; flashPos[1] = pos[1]; flashPos[2] = pos[2];
        flashColor[0] = tint[0] * size * 5.5f;
        flashColor[1] = tint[1] * size * 4.2f;
        flashColor[2] = tint[2] * size * 2.0f;
        flashIntensity = 0.055f;
        shake = Math.min(1f, shake + size * 0.6f);
        for (int i = 0; i < 6; i++) {
            spawn(pos, new float[]{rng.range(-2,2), rng.range(-1,2), rng.range(-2,2)},
                    0.12f, 0.045f * size, FIRE);
        }
        for (int i = 0; i < 3; i++) {
            spawn(pos, new float[]{rng.range(-0.8f,0.8f), rng.range(0.2f,1f), rng.range(-0.8f,0.8f)},
                    0.45f, 0.22f * size, SMOKE);
        }
    }

    void tracer(float[] a, float[] b, float width, float[] color) {
        if (tracers.size() > 90) tracers.remove(0);
        Tracer t = new Tracer();
        t.a[0]=a[0]; t.a[1]=a[1]; t.a[2]=a[2];
        t.b[0]=b[0]; t.b[1]=b[1]; t.b[2]=b[2];
        t.life = t.maxLife = 0.11f;
        t.width = width;
        t.color = color;
        tracers.add(t);
    }

    void impact(float[] pos, float[] dir, boolean flesh, boolean metal) {
        if (flesh && bloodEnabled) {
            for (int i = 0; i < 12; i++) {
                float[] v = new float[]{dir[0]*1.8f + rng.range(-2.4f,2.4f),
                        Math.abs(dir[1]) + rng.range(0.5f,2.8f),
                        dir[2]*1.8f + rng.range(-2.4f,2.4f)};
                spawn(pos, v, rng.range(0.35f,0.7f), rng.range(0.03f,0.07f), BLOOD);
            }
            addDecal(pos, new float[]{0,1,0}, 0.55f, true);
        } else {
            int n = metal ? 10 : 7;
            for (int i = 0; i < n; i++) {
                float[] v = new float[]{rng.range(-3,3) - dir[0]*2f, rng.range(0.8f,4f), rng.range(-3,3) - dir[2]*2f};
                spawn(pos, v, rng.range(0.2f,0.45f), rng.range(0.015f,0.035f), SPARK);
            }
            for (int i = 0; i < 4; i++) {
                spawn(pos, new float[]{rng.range(-1,1), rng.range(0.2f,1.2f), rng.range(-1,1)},
                        0.7f, rng.range(0.12f,0.28f), DUST);
            }
            if (!metal) addDecal(pos, new float[]{0,1,0}, 0.22f, false);
        }
    }

    void explosion(float[] pos, float radius) {
        for (int i = 0; i < 46; i++) {
            float[] v = new float[]{rng.range(-1,1), rng.range(0.1f,1.3f), rng.range(-1,1)};
            Math3D.normalize3(v);
            Math3D.scale3(v, rng.range(2f, 9f));
            spawn(pos, v, rng.range(0.35f,0.95f), rng.range(0.25f,0.85f), i % 3 == 0 ? FIRE : SMOKE);
        }
        for (int i = 0; i < 24; i++) {
            spawn(pos, new float[]{rng.range(-7,7), rng.range(2,10), rng.range(-7,7)},
                    rng.range(0.4f,1.0f), rng.range(0.02f,0.05f), SPARK);
        }
        flashPos[0] = pos[0]; flashPos[1] = pos[1] + 0.6f; flashPos[2] = pos[2];
        flashColor[0] = 16f; flashColor[1] = 8f; flashColor[2] = 2f;
        flashIntensity = 0.35f;
        shake = 1.4f;
        addDecal(pos, new float[]{0,1,0}, radius * 0.65f, false);
    }

    void shellCasing(float[] pos, float[] right, float[] up) {
        if (particles.size() > maxParticles) return;
        Particle p = new Particle();
        p.pos[0]=pos[0]; p.pos[1]=pos[1]; p.pos[2]=pos[2];
        p.vel[0] = right[0]*rng.range(1.4f,2.6f) + up[0]*1.2f;
        p.vel[1] = right[1]*rng.range(1.4f,2.6f) + up[1]*1.2f + 0.6f;
        p.vel[2] = right[2]*rng.range(1.4f,2.6f) + up[2]*1.2f;
        p.life = p.maxLife = 2.2f;
        p.size = 0.022f;
        p.type = SHELL;
        p.spin = rng.range(0, Math3D.TAU);
        particles.add(p);
    }

    void addDecal(float[] pos, float[] up, float size, boolean blood) {
        if (blood && !bloodEnabled) return;
        if (decals.size() > 70) decals.remove(0);
        Decal d = new Decal();
        d.pos[0]=pos[0]; d.pos[1]=pos[1]; d.pos[2]=pos[2];
        d.up[0]=up[0]; d.up[1]=up[1]; d.up[2]=up[2];
        float ang = rng.range(0, Math3D.TAU);
        d.right[0] = (float) Math.cos(ang); d.right[1] = 0f; d.right[2] = (float) Math.sin(ang);
        d.size = size;
        d.life = blood ? 35f : 45f;
        d.alpha = 0.85f;
        d.blood = blood;
        decals.add(d);
    }

    private void spawn(float[] pos, float[] vel, float life, float size, int type) {
        if (particles.size() >= maxParticles) particles.remove(0);
        Particle p = new Particle();
        p.pos[0]=pos[0]; p.pos[1]=pos[1]; p.pos[2]=pos[2];
        p.vel[0]=vel[0]; p.vel[1]=vel[1]; p.vel[2]=vel[2];
        p.life = p.maxLife = life;
        p.size = size;
        p.type = type;
        particles.add(p);
    }

    void update(float dt) {
        flashIntensity = Math.max(0f, flashIntensity - dt);
        shake *= (float) Math.exp(-dt * 9f);
        if (flashIntensity <= 0f) {
            flashColor[0] = flashColor[1] = flashColor[2] = 0f;
        }
        for (int i = particles.size() - 1; i >= 0; i--) {
            Particle p = particles.get(i);
            p.life -= dt;
            if (p.life <= 0f) { particles.remove(i); continue; }
            float drag = (p.type == SMOKE || p.type == DUST) ? 2.2f : (p.type == SHELL ? 0.4f : 1.1f);
            float d = (float) Math.exp(-drag * dt);
            p.vel[0] *= d; p.vel[2] *= d;
            p.vel[1] = p.vel[1] * d - (p.type == SMOKE ? -0.4f : 9.8f) * dt;
            p.pos[0] += p.vel[0] * dt;
            p.pos[1] += p.vel[1] * dt;
            p.pos[2] += p.vel[2] * dt;
            if (p.type == SHELL && p.pos[1] < 0.025f) {
                p.pos[1] = 0.025f;
                p.vel[1] = Math.abs(p.vel[1]) * 0.38f;
                p.vel[0] *= 0.7f; p.vel[2] *= 0.7f;
            }
            if (p.type == SMOKE || p.type == FIRE) p.size += dt * (p.type == SMOKE ? 0.35f : -0.25f);
        }
        for (int i = tracers.size() - 1; i >= 0; i--) {
            tracers.get(i).life -= dt;
            if (tracers.get(i).life <= 0f) tracers.remove(i);
        }
        for (int i = decals.size() - 1; i >= 0; i--) {
            decals.get(i).life -= dt;
            if (decals.get(i).life <= 0f) decals.remove(i);
        }
    }

    void clear() { particles.clear(); tracers.clear(); decals.clear(); shake = 0f; flashIntensity = 0f; }

    /** Draws particles, decals and tracers using the provided sprite batch and camera basis. */
    void render(SpriteBatch batch, float[] camRight, float[] camUp, Textures tex, float[] viewProj) {
        // Blood decals
        batch.begin();
        for (Decal d : decals) {
            if (!d.blood) continue;
            float a = Math3D.clamp(d.life / 4f, 0f, 1f) * d.alpha;
            groundQuad(batch, d, a);
        }
        batch.flush(viewProj, tex.get(Textures.BLOOD), false, 1f);

        // Scorch decals
        batch.begin();
        for (Decal d : decals) {
            if (d.blood) continue;
            float a = Math3D.clamp(d.life / 4f, 0f, 1f) * d.alpha * 0.55f;
            groundQuad(batch, d, a);
        }
        batch.flush(viewProj, tex.get(Textures.SMOKE), false, 1f);

        // Smoke & dust billboards
        batch.begin();
        for (Particle p : particles) {
            if (p.type != SMOKE && p.type != DUST) continue;
            float t = p.life / p.maxLife;
            float a = p.type == SMOKE ? t * 0.35f : t * 0.55f;
            float s = p.size;
            billboard(batch, p.pos, camRight, camUp, s, new float[]{0.72f,0.68f,0.62f,a});
        }
        batch.flush(viewProj, tex.get(Textures.SMOKE), false, 1f);

        // Sparks, fire, blood droplets, casings (white 1x1 tinted)
        batch.begin();
        for (Particle p : particles) {
            if (p.type == SMOKE || p.type == DUST) continue;
            float t = p.life / p.maxLife;
            float[] c;
            float s = p.size;
            switch (p.type) {
                case BLOOD: c = new float[]{0.55f,0.02f,0.02f,t}; break;
                case FIRE:  c = new float[]{1f,0.55f + t*0.35f,0.12f,t * 0.95f}; break;
                case SPARK: c = new float[]{1f,0.86f,0.42f,t}; s *= 0.6f; break;
                case SHELL: c = new float[]{0.92f,0.72f,0.28f,1f}; s *= 1.3f; break;
                default: c = new float[]{1f,1f,1f,t}; break;
            }
            billboard(batch, p.pos, camRight, camUp, s, c);
        }
        batch.flush(viewProj, tex.get(Textures.WHITE), false, 1f);

        // Tracers (additive streaks)
        batch.begin();
        for (Tracer tr : tracers) {
            float[] d = new float[] {tr.b[0]-tr.a[0], tr.b[1]-tr.a[1], tr.b[2]-tr.a[2]};
            float len = Math3D.len3(d);
            if (len < 0.01f) continue;
            float[] dir = new float[] {d[0]/len, d[1]/len, d[2]/len};
            float[] side = new float[3];
            Math3D.cross3(side, dir, camUp);
            if (Math3D.len3(side) < 0.01f) Math3D.cross3(side, dir, camRight);
            Math3D.normalize3(side);
            float w = tr.width;
            float t = tr.life / tr.maxLife;
            float[] c = new float[] {tr.color[0], tr.color[1], tr.color[2], t};
            float[] p0 = {tr.a[0]-side[0]*w, tr.a[1]-side[1]*w, tr.a[2]-side[2]*w};
            float[] p1 = {tr.a[0]+side[0]*w, tr.a[1]+side[1]*w, tr.a[2]+side[2]*w};
            float[] p2 = {tr.b[0]+side[0]*w*0.35f, tr.b[1]+side[1]*w*0.35f, tr.b[2]+side[2]*w*0.35f};
            float[] p3 = {tr.b[0]-side[0]*w*0.35f, tr.b[1]-side[1]*w*0.35f, tr.b[2]-side[2]*w*0.35f};
            batch.quad(p0, p1, p2, p3, c);
        }
        batch.flush(viewProj, tex.get(Textures.WHITE), true, 1f);
    }

    private static void groundQuad(SpriteBatch batch, Decal d, float alpha) {
        float s = d.size;
        // Tangent along ground perpendicular to right vector
        float tx = -d.right[2], tz = d.right[0];
        float[] p0 = {d.pos[0]-d.right[0]*s-tx*s, d.pos[1]+0.025f, d.pos[2]-d.right[2]*s-tz*s};
        float[] p1 = {d.pos[0]+d.right[0]*s-tx*s, d.pos[1]+0.025f, d.pos[2]+d.right[2]*s-tz*s};
        float[] p2 = {d.pos[0]+d.right[0]*s+tx*s, d.pos[1]+0.025f, d.pos[2]+d.right[2]*s+tz*s};
        float[] p3 = {d.pos[0]-d.right[0]*s+tx*s, d.pos[1]+0.025f, d.pos[2]-d.right[2]*s+tz*s};
        batch.quad(p0, p1, p2, p3, new float[]{1f,1f,1f,alpha});
    }

    private static void billboard(SpriteBatch batch, float[] center, float[] right, float[] up,
                                  float size, float[] rgba) {
        float s = size * 0.5f;
        float[] p0 = {center[0]-right[0]*s-up[0]*s, center[1]-right[1]*s-up[1]*s, center[2]-right[2]*s-up[2]*s};
        float[] p1 = {center[0]+right[0]*s-up[0]*s, center[1]+right[1]*s-up[1]*s, center[2]+right[2]*s-up[2]*s};
        float[] p2 = {center[0]+right[0]*s+up[0]*s, center[1]+right[1]*s+up[1]*s, center[2]+right[2]*s+up[2]*s};
        float[] p3 = {center[0]-right[0]*s+up[0]*s, center[1]-right[1]*s+up[1]*s, center[2]-right[2]*s+up[2]*s};
        batch.quad(p0, p1, p2, p3, rgba);
    }
}
