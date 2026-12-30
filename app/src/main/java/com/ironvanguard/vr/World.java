package com.ironvanguard.vr;

import android.opengl.GLES30;

import java.util.ArrayList;
import java.util.List;

/** Procedural 3D combat arena: buildings, cover, vehicles, props, colliders, spawns. */
final class World {
    static final float HALF = 56f;

    static final class Collider {
        final Math3D.AABB box;
        final boolean explosive;
        float health = 100f;
        boolean destroyed;
        Collider(Math3D.AABB b, boolean explosive) { box = b; this.explosive = explosive; }
    }

    static final class Hit {
        float t;
        float[] point = new float[3];
        Collider collider;
    }

    GL.Mesh groundMesh, padMesh, staticMesh;
    final List<Collider> colliders = new ArrayList<>();
    final List<float[]> spawns = new ArrayList<>();
    final List<float[]> coverPoints = new ArrayList<>();
    final Math3D.Rng rng = new Math3D.Rng(4242);

    private final GL.MeshBuilder b = new GL.MeshBuilder();
    private static final float[] C_CONCRETE = GL.color(0x9a9892);
    private static final float[] C_CONCRETE_D = GL.color(0x6e6d69);
    private static final float[] C_STEEL = GL.color(0x566068);
    private static final float[] C_DARK = GL.color(0x2d3236);
    private static final float[] C_RUST = GL.color(0x8a4c30);
    private static final float[] C_SAND = GL.color(0xc2a97f);
    private static final float[] C_WOOD = GL.color(0x8c6844);
    private static final float[] C_OLIVE = GL.color(0x4e5a3c);
    private static final float[] C_RED = GL.color(0xb23c2e);
    private static final float[] C_BLUE = GL.color(0x38628c);
    private static final float[] C_YELLOW = GL.color(0xd0a736);
    private static final float[] C_GLASS = GL.color(0x2b3840);
    private static final float[] C_GLOW = GL.color(0xffc978);

    World() {
        buildGround();
        buildPerimeter();
        buildWarehouse(-25, -18, 16, 12, 6.2f, C_OLIVE);
        buildWarehouse(25, 20, 16, 12, 6.2f, C_STEEL);
        buildContainers();
        buildCover();
        buildTowers();
        buildVehicles();
        buildTargetRange();
        buildDecor();
        staticMesh = b.build();
    }

    private void addSolid(float x, float y, float z, float sx, float sy, float sz,
                          float[] col, float metal, float emis, boolean explosive) {
        b.box(x, y, z, sx, sy, sz, col, metal, emis);
        colliders.add(new Collider(new Math3D.AABB(x-sx*0.5f, y-sy*0.5f, z-sz*0.5f,
                x+sx*0.5f, y+sy*0.5f, z+sz*0.5f), explosive));
    }

    private void addBox(float x, float y, float z, float sx, float sy, float sz,
                        float[] col, float metal, float emis) {
        b.box(x, y, z, sx, sy, sz, col, metal, emis);
    }

    private void buildGround() {
        GL.MeshBuilder g = new GL.MeshBuilder();
        float h = HALF + 14f;
        g.quad(new float[]{-h,0,h}, new float[]{h,0,h}, new float[]{h,0,-h}, new float[]{-h,0,-h},
                new float[]{0,1,0}, 0,0,1,1, new float[]{1,1,1}, 0f, 0f);
        groundMesh = g.build();

        GL.MeshBuilder p = new GL.MeshBuilder();
        p.quad(new float[]{-34,0.02f,34}, new float[]{34,0.02f,34},
                new float[]{34,0.02f,-34}, new float[]{-34,0.02f,-34},
                new float[]{0,1,0}, 0,0,1,1, new float[]{1,1,1}, 0f, 0f);
        // Asphalt road strips
        p.quad(new float[]{-4,0.03f,HALF}, new float[]{4,0.03f,HALF},
                new float[]{4,0.03f,-HALF}, new float[]{-4,0.03f,-HALF},
                new float[]{0,1,0}, 0,0,1,1, new float[]{0.42f,0.41f,0.39f}, 0f, 0f);
        p.quad(new float[]{-HALF,0.03f,4}, new float[]{HALF,0.03f,4},
                new float[]{HALF,0.03f,-4}, new float[]{-HALF,0.03f,-4},
                new float[]{0,1,0}, 0,0,1,1, new float[]{0.42f,0.41f,0.39f}, 0f, 0f);
        padMesh = p.build();
    }

    private void buildPerimeter() {
        float h = HALF;
        addSolid(0, 2.2f, -h, h*2, 4.4f, 1.2f, C_CONCRETE_D, 0.05f, 0f, false);
        addSolid(0, 2.2f,  h, h*2, 4.4f, 1.2f, C_CONCRETE_D, 0.05f, 0f, false);
        addSolid(-h, 2.2f, 0, 1.2f, 4.4f, h*2, C_CONCRETE_D, 0.05f, 0f, false);
        addSolid( h, 2.2f, 0, 1.2f, 4.4f, h*2, C_CONCRETE_D, 0.05f, 0f, false);
        // Concrete pillars + razor-wire posts
        for (float t = -h + 6; t < h; t += 11f) {
            addBox(t, 2.6f, -h, 0.7f, 5.2f, 1.5f, C_CONCRETE, 0f, 0f);
            addBox(t, 2.6f,  h, 0.7f, 5.2f, 1.5f, C_CONCRETE, 0f, 0f);
            addBox(-h, 2.6f, t, 1.5f, 5.2f, 0.7f, C_CONCRETE, 0f, 0f);
            addBox( h, 2.6f, t, 1.5f, 5.2f, 0.7f, C_CONCRETE, 0f, 0f);
        }
    }

    private void buildWarehouse(float cx, float cz, float w, float d, float h, float[] wallCol) {
        float t = 0.45f;
        // Four walls with two wide doorways on inner sides
        float door = 4.2f;
        float seg = (d - door) * 0.5f;
        addSolid(cx - w*0.5f, h*0.5f, cz - d*0.5f + seg*0.5f, t, h, seg, wallCol, 0.3f, 0f, false);
        addSolid(cx - w*0.5f, h*0.5f, cz + d*0.5f - seg*0.5f, t, h, seg, wallCol, 0.3f, 0f, false);
        addSolid(cx + w*0.5f, h*0.5f, cz - d*0.5f + seg*0.5f, t, h, seg, wallCol, 0.3f, 0f, false);
        addSolid(cx + w*0.5f, h*0.5f, cz + d*0.5f - seg*0.5f, t, h, seg, wallCol, 0.3f, 0f, false);
        addSolid(cx, h*0.5f, cz - d*0.5f, w, h, t, wallCol, 0.3f, 0f, false);
        // Lintel above doorways
        addBox(cx - w*0.5f, h - 0.6f, cz, t, 1.2f, door, wallCol, 0.3f, 0f);
        addBox(cx + w*0.5f, h - 0.6f, cz, t, 1.2f, door, wallCol, 0.3f, 0f);
        // Roof with beams
        addSolid(cx, h + 0.18f, cz, w + 1f, 0.36f, d + 1f, C_DARK, 0.5f, 0f, false);
        for (float z = cz - d*0.4f; z <= cz + d*0.4f; z += 3f) {
            addBox(cx, h - 0.1f, z, w + 0.6f, 0.35f, 0.3f, C_STEEL, 0.6f, 0f);
        }
        // Windows (dark glass panes)
        addBox(cx, h*0.62f, cz - d*0.5f - 0.24f, w*0.35f, 1.1f, 0.08f, C_GLASS, 0.85f, 0f);
        addBox(cx, h*0.62f, cz + d*0.5f + 0.24f, w*0.35f, 1.1f, 0.08f, C_GLASS, 0.85f, 0f);
        // Interior cover
        addSolid(cx - w*0.22f, 0.65f, cz - d*0.18f, 1.8f, 1.3f, 1.8f, C_WOOD, 0.05f, 0f, false);
        addSolid(cx + w*0.22f, 0.65f, cz + d*0.18f, 1.8f, 1.3f, 1.8f, C_WOOD, 0.05f, 0f, false);
        coverPoints.add(new float[]{cx - w*0.5f - 1.6f, 0f, cz + d*0.28f});
        coverPoints.add(new float[]{cx + w*0.5f + 1.6f, 0f, cz - d*0.28f});
    }

    private void container(float x, float z, float len, float[] col) {
        float w = 2.55f, h = 2.65f;
        addSolid(x, h*0.5f, z, w, h, len, col, 0.55f, 0f, false);
        // Corrugation ribs
        for (float zz = z - len*0.5f + 0.35f; zz < z + len*0.5f; zz += 0.55f) {
            addBox(x - w*0.5f - 0.03f, h*0.5f, zz, 0.06f, h - 0.2f, 0.14f, C_STEEL, 0.6f, 0f);
            addBox(x + w*0.5f + 0.03f, h*0.5f, zz, 0.06f, h - 0.2f, 0.14f, C_STEEL, 0.6f, 0f);
        }
        addBox(x, h + 0.05f, z, w + 0.1f, 0.1f, len + 0.1f, C_DARK, 0.6f, 0f);
        coverPoints.add(new float[]{x - w*0.5f - 1.1f, 0f, z});
        coverPoints.add(new float[]{x + w*0.5f + 1.1f, 0f, z});
    }

    private void buildContainers() {
        container(-8, -26, 6.2f, C_RED);
        container(-8, -19.3f, 6.2f, C_BLUE);
        container(10, 26, 6.2f, C_OLIVE);
        container(13, 10, 6.2f, C_RUST);
        container(-34, 26, 6.2f, C_BLUE);
        container(34, -28, 6.2f, C_RED);
    }

    private void sandbagWall(float x, float z, float len, boolean alongX) {
        int count = (int) (len / 0.75f);
        for (int row = 0; row < 3; row++) {
            for (int i = 0; i < count; i++) {
                float t = (i - (count-1)*0.5f) * 0.75f + (row % 2) * 0.18f;
                float sx = alongX ? 0.78f : 0.58f;
                float sz = alongX ? 0.58f : 0.78f;
                addBox(x + (alongX ? t : 0), 0.18f + row*0.32f, z + (alongX ? 0 : t),
                        sx, 0.30f, sz, C_SAND, 0f, 0f);
            }
        }
        addSolid(x, 0.5f, z, alongX ? len : 0.9f, 1.0f, alongX ? 0.9f : len, C_SAND, 0f, 0f, false);
        coverPoints.add(new float[]{x + (alongX ? 0 : 1.4f), 0f, z + (alongX ? 1.4f : 0)});
    }

    private void crate(float x, float z, float s) {
        addSolid(x, s*0.5f, z, s, s, s, C_WOOD, 0.05f, 0f, false);
        // Frame edges
        float e = 0.08f;
        addBox(x, s*0.5f, z + s*0.5f, s, e, e, C_DARK, 0.3f, 0f);
        addBox(x, s*0.5f, z - s*0.5f, s, e, e, C_DARK, 0.3f, 0f);
        addBox(x + s*0.5f, s*0.5f, z, e, e, s, C_DARK, 0.3f, 0f);
        addBox(x - s*0.5f, s*0.5f, z, e, e, s, C_DARK, 0.3f, 0f);
    }

    private void barrel(float x, float z) {
        b.cylinder(x, 0.55f, z, 0.34f, 0.34f, 1.1f, 12, 'Y', C_RED, 0.45f, 0f);
        b.cylinder(x, 0.35f, z, 0.355f, 0.355f, 0.08f, 12, 'Y', C_DARK, 0.6f, 0f);
        b.cylinder(x, 0.78f, z, 0.355f, 0.355f, 0.08f, 12, 'Y', C_DARK, 0.6f, 0f);
        colliders.add(new Collider(new Math3D.AABB(x-0.34f, 0, z-0.34f, x+0.34f, 1.1f, z+0.34f), true));
    }

    private void barrier(float x, float z, boolean alongX) {
        float sx = alongX ? 2.6f : 0.65f, sz = alongX ? 0.65f : 2.6f;
        addSolid(x, 0.55f, z, sx, 1.1f, sz, C_CONCRETE, 0f, 0f, false);
        addBox(x, 1.12f, z, sx*0.98f, 0.08f, sz*0.98f, C_YELLOW, 0f, 0f);
        coverPoints.add(new float[]{x + (alongX ? 0 : 1.4f), 0f, z + (alongX ? 1.4f : 0)});
    }

    private void buildCover() {
        sandbagWall(-2, -10, 8f, true);
        sandbagWall(4, 12, 8f, true);
        sandbagWall(-16, 8, 7f, false);
        sandbagWall(17, -6, 7f, false);
        barrier(-6, 0, true);
        barrier(6, 0, true);
        barrier(0, -20, true);
        barrier(0, 20, true);
        barrier(-18, -34, false);
        barrier(18, 34, false);
        crate(-12, -4, 1.5f);
        crate(12, 5, 1.7f);
        crate(-20, 30, 1.6f);
        crate(20, -32, 1.8f);
        crate(7, -34, 1.3f);
        crate(-7, 34, 1.3f);
        barrel(-14, -13); barrel(-15.2f, -13.4f);
        barrel(14, 14); barrel(15.1f, 13.2f);
        barrel(28, -6); barrel(-28, 6);
        barrel(0, -28); barrel(1.1f, -28);
    }

    private void watchtower(float x, float z) {
        float h = 6.2f, w = 2.6f;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                addSolid(x + sx*w*0.5f, h*0.5f, z + sz*w*0.5f, 0.3f, h, 0.3f, C_DARK, 0.7f, 0f, false);
            }
        }
        addSolid(x, h + 0.12f, z, w+1f, 0.25f, w+1f, C_WOOD, 0.05f, 0f, false);
        for (int s = -1; s <= 1; s += 2) {
            addBox(x, h + 0.7f, z + s*(w*0.5f+0.4f), w+1f, 1.0f, 0.12f, C_WOOD, 0.05f, 0f);
            addBox(x + s*(w*0.5f+0.4f), h + 0.7f, z, 0.12f, 1.0f, w+1f, C_WOOD, 0.05f, 0f);
        }
        addBox(x, h + 1.5f, z, w+1.4f, 0.18f, w+1.4f, C_DARK, 0.6f, 0f);
        // Ladder
        for (float y = 0.5f; y < h; y += 0.45f) {
            addBox(x, y, z + w*0.5f + 0.2f, 0.75f, 0.06f, 0.06f, C_STEEL, 0.7f, 0f);
        }
    }

    private void buildTowers() {
        watchtower(-40, -40);
        watchtower(40, 40);
        watchtower(-40, 40);
        watchtower(40, -40);
    }

    private void truck(float x, float z, boolean alongX) {
        float len = 5.4f, wid = 2.3f;
        float sx = alongX ? len : wid, sz = alongX ? wid : len;
        // Chassis
        addSolid(x, 0.85f, z, sx, 0.9f, sz, C_OLIVE, 0.4f, 0f, false);
        // Cab
        float cabX = x + (alongX ? 1.6f : 0), cabZ = z + (alongX ? 0 : 1.6f);
        addSolid(cabX, 1.7f, cabZ, alongX ? 1.8f : wid, 1.2f, alongX ? wid : 1.8f, C_OLIVE, 0.4f, 0f, false);
        addBox(cabX + (alongX ? 0.92f : 0), 1.9f, cabZ + (alongX ? 0 : 0.92f),
                alongX ? 0.06f : wid*0.8f, 0.55f, alongX ? wid*0.8f : 0.06f, C_GLASS, 0.9f, 0f);
        // Cargo canvas
        float cargoX = x - (alongX ? 1.0f : 0), cargoZ = z - (alongX ? 0 : 1.0f);
        addSolid(cargoX, 1.75f, cargoZ, alongX ? 3.0f : wid*0.95f, 1.3f, alongX ? wid*0.95f : 3.0f,
                C_SAND, 0.05f, 0f, false);
        // Wheels
        for (int i = -1; i <= 1; i += 2) {
            for (int j = -1; j <= 1; j += 2) {
                float wx = x + (alongX ? i*1.8f : j*1.1f);
                float wz = z + (alongX ? j*1.1f : i*1.8f);
                b.cylinder(wx, 0.48f, wz, 0.48f, 0.48f, 0.32f, 12, alongX ? 'Z' : 'X', C_DARK, 0.1f, 0f);
            }
        }
    }

    private void buildVehicles() {
        truck(-34, -4, true);
        truck(32, 4, false);
        truck(4, -40, true);
    }

    private void buildTargetRange() {
        // Shooting range at the north end: static target stands
        for (int i = -3; i <= 3; i++) {
            float x = i * 4.2f;
            addBox(x, 0.75f, -46f, 0.12f, 1.5f, 0.12f, C_DARK, 0.5f, 0f);
            addBox(x, 1.5f, -46f, 1.1f, 1.3f, 0.08f, C_YELLOW, 0f, 0f);
            addBox(x, 1.55f, -46.05f, 0.5f, 0.5f, 0.09f, C_RED, 0f, 0f);
            spawns.add(new float[]{x, 0f, -46f});
        }
        // Direction signs / lights
        addBox(0, 2.6f, -49f, 10f, 0.5f, 0.2f, C_DARK, 0.4f, 0f);
        addBox(0, 2.6f, -48.85f, 8f, 0.12f, 0.06f, C_GLOW, 0f, 1.4f);
    }

    private void palm(float x, float z) {
        float h = rng.range(5.5f, 8f);
        b.cylinder(x, h*0.5f, z, 0.28f, 0.18f, h, 8, 'Y', C_WOOD, 0f, 0f);
        for (int i = 0; i < 7; i++) {
            float a = Math3D.TAU * i / 7f + rng.range(-0.2f, 0.2f);
            b.push();
            b.translate(x, h - 0.2f, z);
            b.rotateY(a);
            b.rotateZ(0.65f + rng.range(-0.15f, 0.2f));
            b.box(0, 1.5f, 0, 0.45f, 3.1f, 0.09f, C_OLIVE, 0f, 0f);
            b.pop();
        }
        colliders.add(new Collider(new Math3D.AABB(x-0.3f, 0, z-0.3f, x+0.3f, h, z+0.3f), false));
    }

    private void lamp(float x, float z) {
        b.cylinder(x, 3.4f, z, 0.11f, 0.08f, 6.8f, 8, 'Y', C_STEEL, 0.7f, 0f);
        b.box(x, 6.85f, z, 0.9f, 0.16f, 0.4f, C_DARK, 0.6f, 0f);
        b.box(x, 6.72f, z, 0.6f, 0.08f, 0.25f, C_GLOW, 0f, 1.8f);
    }

    private void buildDecor() {
        float[][] trees = {
            {-48,-48},{-48,-32},{-48,10},{-48,44},{-32,48},{-10,48},{20,48},{46,46},
            {48,24},{48,-12},{48,-44},{28,-48},{12,-48},{-22,-48},{-40,-22}
        };
        for (float[] t : trees) palm(t[0] + rng.range(-2,2), t[1] + rng.range(-2,2));
        lamp(-18, -24); lamp(18, 24); lamp(-18, 24); lamp(18, -24);
        // Small rubble & debris (visual only)
        for (int i = 0; i < 55; i++) {
            float x = rng.range(-HALF+3, HALF-3), z = rng.range(-HALF+3, HALF-3);
            if (Math.abs(x) < 5 || Math.abs(z) < 5) continue;
            float s = rng.range(0.18f, 0.55f);
            addBox(x, s*0.35f, z, s, s*0.7f, s*rng.range(0.7f, 1.4f), C_CONCRETE_D, 0f, 0f);
        }
        // Bot spawn locations around the arena
        float[][] botSpawns = {
            {-30,-38},{30,-38},{-30,38},{30,38},{-42,0},{42,0},{0,-42},{0,42},
            {-22,-22},{22,22},{-38,18},{38,-18},{-12,32},{12,-32},{-44,-14},{44,14}
        };
        for (float[] s : botSpawns) spawns.add(new float[]{s[0], 0f, s[1]});
    }

    /** Nearest ray hit against static world colliders, or null. */
    Hit raycast(float[] ro, float[] rd, float maxT) {
        Hit best = null;
        for (Collider c : colliders) {
            if (c.destroyed) continue;
            float t = Math3D.rayAABB(ro, rd, c.box, maxT);
            if (t >= 0 && (best == null || t < best.t)) {
                best = new Hit();
                best.t = t;
                best.collider = c;
                best.point[0] = ro[0] + rd[0]*t;
                best.point[1] = ro[1] + rd[1]*t;
                best.point[2] = ro[2] + rd[2]*t;
            }
        }
        return best;
    }

    /** True if the straight segment a→b is unobstructed. */
    boolean hasLineOfSight(float[] a, float[] b) {
        float[] d = new float[] {b[0]-a[0], b[1]-a[1], b[2]-a[2]};
        float len = Math3D.len3(d);
        if (len < 0.01f) return true;
        Math3D.scale3(d, 1f/len);
        Hit h = raycast(a, d, len - 0.05f);
        return h == null;
    }

    /** Circle-vs-AABB horizontal push-out, keeps player/bots out of solid props. */
    void resolveHorizontal(float[] pos, float radius, float height) {
        pos[0] = Math3D.clamp(pos[0], -HALF + 1.2f, HALF - 1.2f);
        pos[2] = Math3D.clamp(pos[2], -HALF + 1.2f, HALF - 1.2f);
        for (int iter = 0; iter < 2; iter++) {
            for (Collider c : colliders) {
                if (c.destroyed) continue;
                Math3D.AABB box = c.box;
                if (box.max[1] < 0.35f || box.min[1] > height) continue;
                float cx = Math3D.clamp(pos[0], box.min[0], box.max[0]);
                float cz = Math3D.clamp(pos[2], box.min[2], box.max[2]);
                float dx = pos[0] - cx, dz = pos[2] - cz;
                float d2 = dx*dx + dz*dz;
                if (d2 >= radius*radius) continue;
                float d = (float) Math.sqrt(d2);
                if (d > 0.0001f) {
                    float push = radius - d;
                    pos[0] += dx / d * push;
                    pos[2] += dz / d * push;
                } else {
                    // Inside box: push out along the shallowest axis
                    float px = Math.min(pos[0] - box.min[0], box.max[0] - pos[0]);
                    float pz = Math.min(pos[2] - box.min[2], box.max[2] - pos[2]);
                    if (px < pz) pos[0] = (pos[0] - box.min[0] < box.max[0] - pos[0]) ? box.min[0] - radius : box.max[0] + radius;
                    else pos[2] = (pos[2] - box.min[2] < box.max[2] - pos[2]) ? box.min[2] - radius : box.max[2] + radius;
                }
            }
        }
    }

    void dispose() {
        groundMesh.dispose(); padMesh.dispose(); staticMesh.dispose();
    }
}
