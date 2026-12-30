package com.ironvanguard.vr;

import android.opengl.GLES30;

/** Procedurally generated surface textures (no external assets required). */
final class Textures {
    static final int CONCRETE = 0, SAND = 1, METAL = 2, WOOD = 3, BRICK = 4,
            CAMO = 5, BLOOD = 6, SMOKE = 7, FLARE = 8, GRID = 9, WHITE = 10, COUNT = 11;

    private final int[] ids = new int[COUNT];

    Textures() {
        ids[CONCRETE] = make(128, Textures::concrete, true);
        ids[SAND]     = make(128, Textures::sand, true);
        ids[METAL]    = make(128, Textures::metal, true);
        ids[WOOD]     = make(128, Textures::wood, true);
        ids[BRICK]    = make(128, Textures::brick, true);
        ids[CAMO]     = make(128, Textures::camo, true);
        ids[BLOOD]    = make(64, Textures::blood, false);
        ids[SMOKE]    = make(64, Textures::smoke, false);
        ids[FLARE]    = make(64, Textures::flare, false);
        ids[GRID]     = make(64, Textures::grid, false);
        ids[WHITE]    = GL.texture(1, 1, new int[] {0xFFFFFFFF}, false, false);
    }

    int get(int which) { return ids[which]; }

    private interface PixelFn { int color(float u, float v, float n, float n2); }

    private static int make(int size, PixelFn fn, boolean repeat) {
        int[] px = new int[size * size];
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float u = x / (float) size, v = y / (float) size;
                float n = fbm(u * 8f, v * 8f, 4);
                float n2 = fbm(u * 24f, v * 24f, 3);
                px[y * size + x] = fn.color(u, v, n, n2);
            }
        }
        return GL.texture(size, size, px, repeat, true);
    }

    private static int pack(float r, float g, float b, float a) {
        int R = (int) Math3D.clamp(r * 255f, 0f, 255f);
        int G = (int) Math3D.clamp(g * 255f, 0f, 255f);
        int B = (int) Math3D.clamp(b * 255f, 0f, 255f);
        int A = (int) Math3D.clamp(a * 255f, 0f, 255f);
        return (A << 24) | (B << 16) | (G << 8) | R;
    }

    private static float hash(float x, float y) {
        float s = (float) Math.sin(x * 127.1 + y * 311.7) * 43758.5453f;
        return s - (float) Math.floor(s);
    }

    private static float vnoise(float x, float y) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y);
        float fx = x - ix, fy = y - iy;
        fx = fx * fx * (3f - 2f * fx); fy = fy * fy * (3f - 2f * fy);
        float a = hash(ix, iy), b = hash(ix+1, iy), c = hash(ix, iy+1), d = hash(ix+1, iy+1);
        return Math3D.lerp(Math3D.lerp(a, b, fx), Math3D.lerp(c, d, fx), fy);
    }

    private static float fbm(float x, float y, int oct) {
        float v = 0f, a = 0.5f;
        for (int i = 0; i < oct; i++) { v += a * vnoise(x, y); x *= 2.03f; y *= 2.03f; a *= 0.5f; }
        return v;
    }

    private static int concrete(float u, float v, float n, float n2) {
        float g = 0.68f + (n - 0.5f) * 0.22f + (n2 - 0.5f) * 0.12f;
        float line = (Math.abs(((u * 4f) % 1f) - 0.5f) > 0.485f || Math.abs(((v * 4f) % 1f) - 0.5f) > 0.485f) ? 0.82f : 1f;
        return pack(g * line, (g - 0.01f) * line, (g - 0.03f) * line, 1f);
    }

    private static int sand(float u, float v, float n, float n2) {
        float g = 0.60f + (n - 0.5f) * 0.24f + (n2 - 0.5f) * 0.16f;
        float peb = n2 > 0.76f ? 0.10f : 0f;
        return pack(g + 0.05f + peb, g - 0.02f + peb, g - 0.11f + peb, 1f);
    }

    private static int metal(float u, float v, float n, float n2) {
        float g = 0.55f + (n - 0.5f) * 0.18f;
        float rust = Math3D.smoothstep(0.58f, 0.78f, n2);
        float streak = vnoise(u * 30f, v * 3f) * 0.10f;
        return pack(g + rust * 0.24f + streak, g - 0.02f + rust * 0.03f + streak, g - 0.05f - rust * 0.14f + streak, 1f);
    }

    private static int wood(float u, float v, float n, float n2) {
        float grain = (float) Math.sin((v * 26f + n * 3f) * 3.14159f) * 0.5f + 0.5f;
        float g = 0.42f + grain * 0.13f + (n - 0.5f) * 0.14f;
        return pack(g + 0.08f, g - 0.04f, g - 0.16f, 1f);
    }

    private static int brick(float u, float v, float n, float n2) {
        float row = (float) Math.floor(v * 8f);
        float bu = (u * 4f + (row % 2f) * 0.5f) % 1f;
        float bv = (v * 8f) % 1f;
        boolean mortar = bu < 0.035f || bv < 0.07f;
        float g = 0.55f + (n - 0.5f) * 0.20f + (n2 - 0.5f) * 0.10f;
        if (mortar) return pack(0.48f, 0.46f, 0.43f, 1f);
        return pack(g + 0.14f, g - 0.02f, g - 0.08f, 1f);
    }

    private static int camo(float u, float v, float n, float n2) {
        float a = fbm(u * 6f, v * 6f, 3), b = fbm(u * 6f + 13.7f, v * 6f + 5.2f, 3);
        if (a > 0.58f) return pack(0.24f, 0.27f, 0.19f, 1f);
        if (b > 0.56f) return pack(0.40f, 0.35f, 0.23f, 1f);
        return pack(0.49f, 0.48f, 0.38f, 1f);
    }

    private static int blood(float u, float v, float n, float n2) {
        float dx = u - 0.5f, dy = v - 0.5f;
        float r = (float) Math.sqrt(dx*dx + dy*dy) * 2f;
        float mask = Math3D.smoothstep(0.95f, 0.40f, r + (n - 0.5f) * 0.55f);
        float droplets = Math3D.smoothstep(0.72f, 0.90f, n2) * Math3D.smoothstep(1.25f, 0.75f, r) * 0.4f;
        float a = Math3D.clamp(mask + droplets, 0f, 1f);
        return pack(0.36f + n2 * 0.10f, 0.015f, 0.01f, a);
    }

    private static int smoke(float u, float v, float n, float n2) {
        float dx = u - 0.5f, dy = v - 0.5f;
        float r = (float) Math.sqrt(dx*dx + dy*dy) * 2f;
        float a = Math3D.smoothstep(1.0f, 0.15f, r + (n - 0.5f) * 0.45f) * (0.55f + n2 * 0.45f);
        return pack(0.75f + n2*0.15f, 0.72f + n2*0.15f, 0.68f + n2*0.15f, a);
    }

    private static int flare(float u, float v, float n, float n2) {
        float dx = u - 0.5f, dy = v - 0.5f;
        float r = (float) Math.sqrt(dx*dx + dy*dy) * 2f;
        float core = Math3D.smoothstep(0.42f, 0.0f, r);
        float halo = Math3D.smoothstep(1.0f, 0.05f, r) * 0.55f;
        float spikes = Math.max(0f, 1f - Math.abs(dx) * 14f) + Math.max(0f, 1f - Math.abs(dy) * 14f);
        float a = Math3D.clamp(core + halo + spikes * halo * 0.6f, 0f, 1f);
        return pack(1f, 0.78f + core * 0.22f, 0.32f + core * 0.55f, a);
    }

    private static int grid(float u, float v, float n, float n2) {
        boolean line = u < 0.03f || v < 0.03f || u > 0.97f || v > 0.97f;
        return line ? pack(0.9f, 0.45f, 0.15f, 0.85f) : pack(0.1f, 0.1f, 0.1f, 0.18f);
    }

    static void bindUnit(int unit, int tex) {
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0 + unit);
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex);
    }
}
