package com.ironvanguard.vr;

/** Procedural high-detail 3D weapon models (receiver, barrel, optics, stock, magazine). */
final class WeaponModels {
    private static final float[] STEEL  = GL.color(0x2b3034);
    private static final float[] POLY   = GL.color(0x1c1f21);
    private static final float[] WOOD   = GL.color(0x7b4f2d);
    private static final float[] TAN    = GL.color(0x8c7c5c);
    private static final float[] OLIVE  = GL.color(0x4c573d);
    private static final float[] ACCENT = GL.color(0xc8a24a);
    private static final float[] GLASS  = GL.color(0x2d5866);

    final GL.Mesh[] models = new GL.Mesh[WeaponDef.COUNT];
    GL.Mesh minigunBarrels;

    WeaponModels() {
        for (int i = 0; i < WeaponDef.COUNT; i++) models[i] = build(WeaponDef.ALL[i]);
        minigunBarrels = buildMinigunBarrels();
    }

    private static void rail(GL.MeshBuilder b, float y, float z0, float z1) {
        b.box(0, y, (z0+z1)*0.5f, 0.024f, 0.014f, z1-z0, STEEL, 0.85f, 0f);
        for (float z = z0 + 0.02f; z < z1; z += 0.035f) {
            b.box(0, y+0.012f, z, 0.032f, 0.012f, 0.014f, STEEL, 0.85f, 0f);
        }
    }

    private static void ironsights(GL.MeshBuilder b, float y, float zFront, float zRear) {
        b.box(0, y+0.018f, zRear, 0.03f, 0.036f, 0.02f, STEEL, 0.8f, 0f);
        b.box(0, y+0.025f, zFront, 0.012f, 0.05f, 0.012f, STEEL, 0.8f, 0f);
        b.box(0, y+0.048f, zFront, 0.022f, 0.01f, 0.018f, ACCENT, 0.5f, 0.25f);
    }

    private static void scope(GL.MeshBuilder b, float y, float z, float len, float radius) {
        b.cylinder(0, y, z, radius, radius, len, 14, 'Z', POLY, 0.7f, 0f);
        b.cylinder(0, y, z + len*0.5f + 0.012f, radius*1.18f, radius*1.18f, 0.03f, 14, 'Z', STEEL, 0.85f, 0f);
        b.cylinder(0, y, z - len*0.5f - 0.012f, radius*1.30f, radius*1.30f, 0.03f, 14, 'Z', STEEL, 0.85f, 0f);
        b.cylinder(0, y, z - len*0.5f - 0.029f, radius*1.05f, radius*1.05f, 0.006f, 14, 'Z', GLASS, 0.9f, 0.2f);
        b.cylinder(0, y - radius - 0.018f, z - len*0.18f, 0.011f, 0.011f, 0.045f, 8, 'Y', STEEL, 0.8f, 0f);
        b.cylinder(0, y - radius - 0.018f, z + len*0.22f, 0.011f, 0.011f, 0.045f, 8, 'Y', STEEL, 0.8f, 0f);
        b.box(0, y + 0.028f, z - len*0.18f, 0.032f, 0.022f, 0.022f, STEEL, 0.8f, 0f);
        b.box(0, y + 0.028f, z + len*0.22f, 0.032f, 0.022f, 0.022f, STEEL, 0.8f, 0f);
    }

    private static void pistolGrip(GL.MeshBuilder b, float z, float length) {
        pistolGrip(b, z, length, POLY);
    }

    private static void pistolGrip(GL.MeshBuilder b, float z, float length, float[] mat) {
        b.push();
        b.translate(0, -0.075f, z);
        b.rotateX(-0.28f);
        b.box(0, -length*0.5f, 0, 0.042f, length, 0.055f, mat, 0.2f, 0f);
        b.box(0, -length - 0.006f, 0, 0.045f, 0.014f, 0.058f, STEEL, 0.8f, 0f);
        b.pop();
    }

    private static void triggerGuard(GL.MeshBuilder b, float z) {
        b.box(0, -0.05f, z - 0.05f, 0.012f, 0.01f, 0.10f, STEEL, 0.8f, 0f);
        b.box(0, -0.025f, z - 0.10f, 0.012f, 0.05f, 0.01f, STEEL, 0.8f, 0f);
        b.box(0, -0.022f, z - 0.045f, 0.008f, 0.032f, 0.006f, ACCENT, 0.8f, 0f);
    }

    private static void stock(GL.MeshBuilder b, float z0, float len, float[] mat, boolean skeleton) {
        if (skeleton) {
            b.box(0, 0.005f, z0 + len*0.5f, 0.028f, 0.03f, len, STEEL, 0.75f, 0f);
            b.box(0, -0.045f, z0 + len*0.55f, 0.028f, 0.025f, len*0.85f, STEEL, 0.75f, 0f);
            b.box(0, -0.02f, z0 + len, 0.040f, 0.135f, 0.022f, POLY, 0.2f, 0f);
        } else {
            b.push();
            b.translate(0, -0.018f, z0 + len*0.5f);
            b.rotateX(0.05f);
            b.box(0, 0, 0, 0.048f, 0.09f, len, mat, 0.15f, 0f);
            b.box(0, -0.045f, len*0.35f, 0.042f, 0.02f, len*0.55f, mat, 0.15f, 0f);
            b.box(0, 0, len*0.5f + 0.008f, 0.052f, 0.115f, 0.018f, STEEL, 0.6f, 0f);
            b.pop();
        }
    }

    private static void magazine(GL.MeshBuilder b, float z, float len, float width, float[] mat, boolean curved) {
        b.push();
        b.translate(0, -0.09f - len*0.5f, z);
        if (curved) b.rotateX(-0.13f);
        b.box(0, 0, 0, width, len, 0.075f, mat, 0.55f, 0f);
        b.box(0, -len*0.5f - 0.008f, 0, width*1.05f, 0.016f, 0.08f, STEEL, 0.8f, 0f);
        b.pop();
    }

    private static void muzzle(GL.MeshBuilder b, float z, float r, boolean brake) {
        if (brake) {
            b.cylinder(0, 0.025f, z, r*1.3f, r*1.3f, 0.09f, 10, 'Z', STEEL, 0.9f, 0f);
            b.box(0, 0.025f, z, r*2.7f, r*2.7f, 0.02f, POLY, 0.9f, 0f);
        } else {
            b.cylinder(0, 0.025f, z, r*1.15f, r*1.15f, 0.055f, 10, 'Z', STEEL, 0.9f, 0f);
        }
    }

    private static GL.Mesh build(WeaponDef d) {
        GL.MeshBuilder b = new GL.MeshBuilder();
        int id = d.id;
        if (id == WeaponDef.KNIFE) {
            b.box(0, -0.05f, 0.02f, 0.032f, 0.13f, 0.034f, POLY, 0.2f, 0f);
            b.box(0, -0.115f, 0.02f, 0.045f, 0.012f, 0.045f, STEEL, 0.9f, 0f);
            b.push();
            b.translate(0, 0.025f, -0.16f);
            b.box(0, 0, 0, 0.008f, 0.045f, 0.24f, GL.color(0x9ba3a8), 0.98f, 0f);
            b.rotateX(0.0f);
            b.pop();
            return b.build();
        }
        if (id == WeaponDef.M79) {
            b.cylinder(0, 0.030f, -0.34f, 0.028f, 0.028f, 0.62f, 14, 'Z', OLIVE, 0.5f, 0f);
            b.cylinder(0, 0.030f, -0.66f, 0.034f, 0.034f, 0.06f, 14, 'Z', STEEL, 0.85f, 0f);
            b.box(0, 0.055f, -0.30f, 0.060f, 0.030f, 0.10f, STEEL, 0.7f, 0f);
            ironsights(b, 0.075f, -0.60f, -0.10f);
            pistolGrip(b, -0.04f, 0.13f, WOOD);
            triggerGuard(b, -0.04f);
            stock(b, -0.05f, 0.24f, WOOD, false);
            return b.build();
        }
        if (id == WeaponDef.KATANA) {
            b.box(0, -0.06f, 0.06f, 0.034f, 0.14f, 0.036f, POLY, 0.2f, 0f);
            b.cylinder(0, -0.005f, 0.04f, 0.048f, 0.048f, 0.012f, 12, 'Y', ACCENT, 0.85f, 0.2f);
            b.push();
            b.translate(0, 0.0f, -0.35f);
            b.rotateX(-0.08f);
            b.box(0, 0, 0, 0.010f, 0.048f, 0.66f, GL.color(0xc8d0d6), 0.98f, 0f);
            b.box(0, 0.026f, 0, 0.004f, 0.008f, 0.66f, GL.color(0xe6edf2), 0.99f, 0f);
            b.pop();
            return b.build();
        }
        if (id == WeaponDef.RPG7) {
            b.cylinder(0, 0.045f, -0.42f, 0.043f, 0.043f, 1.05f, 16, 'Z', OLIVE, 0.65f, 0f);
            b.cylinder(0, 0.045f, -0.98f, 0.055f, 0.038f, 0.12f, 14, 'Z', STEEL, 0.8f, 0f);
            b.cylinder(0, 0.045f, -1.10f, 0.062f, 0.062f, 0.22f, 14, 'Z', GL.color(0x6c7552), 0.5f, 0f);
            b.cylinder(0, 0.045f, -1.24f, 0.062f, 0.0f, 0.10f, 14, 'Z', C_RED(), 0.4f, 0f);
            b.cylinder(0, -0.02f, -0.18f, 0.022f, 0.032f, 0.16f, 10, 'Y', WOOD, 0f, 0f);
            pistolGrip(b, -0.02f, 0.12f);
            b.box(0, 0.13f, -0.55f, 0.012f, 0.12f, 0.03f, STEEL, 0.7f, 0f);
            b.box(0, 0.19f, -0.55f, 0.024f, 0.012f, 0.03f, ACCENT, 0.3f, 0.4f);
            return b.build();
        }

        switch (id) {
            case WeaponDef.PISTOL:
            case WeaponDef.DEAGLE:
            case WeaponDef.GLOCK18: {
                boolean glock = id == WeaponDef.GLOCK18;
                boolean heavy = id == WeaponDef.DEAGLE;
                float len = heavy ? 0.30f : (glock ? 0.23f : 0.22f);
                float w = heavy ? 0.048f : 0.036f;
                b.box(0, 0.018f, -len*0.35f, w, heavy?0.062f:0.048f, len*0.72f, STEEL, 0.85f, 0f);
                b.box(0, -0.010f, -len*0.30f, w*0.9f, 0.032f, len*0.62f, POLY, 0.4f, 0f);
                b.cylinder(0, 0.032f, -len*0.78f, heavy?0.018f:0.012f, heavy?0.018f:0.012f,
                        len*0.36f, 12, 'Z', STEEL, 0.9f, 0f);
                muzzle(b, -len*0.97f, heavy?0.018f:0.012f, heavy);
                pistolGrip(b, -0.01f, heavy?0.13f:0.115f);
                triggerGuard(b, -0.01f);
                b.box(0, 0.052f, -0.02f, 0.014f, 0.012f, 0.018f, ACCENT, 0.6f, 0f);
                b.box(0, 0.054f, -len*0.70f, 0.008f, 0.014f, 0.010f, ACCENT, 0.6f, 0.3f);
                if (glock) {
                    magazine(b, -0.01f, 0.19f, 0.032f, POLY, false);
                    b.box(0, -0.015f, -len*0.45f, 0.040f, 0.016f, len*0.45f, POLY, 0.4f, 0f);
                }
                break;
            }
            case WeaponDef.MP5:
            case WeaponDef.UMP:
            case WeaponDef.BIZON:
            case WeaponDef.VECTOR:
            case WeaponDef.P90: {
                boolean ump = id == WeaponDef.UMP;
                boolean bizon = id == WeaponDef.BIZON;
                boolean vector = id == WeaponDef.VECTOR;
                boolean p90 = id == WeaponDef.P90;
                if (bizon) {
                    b.box(0, 0.02f, -0.24f, 0.058f, 0.085f, 0.34f, POLY, 0.4f, 0f);
                    b.cylinder(0, 0.022f, -0.50f, 0.016f, 0.016f, 0.12f, 10, 'Z', STEEL, 0.85f, 0f);
                    muzzle(b, -0.57f, 0.016f, false);
                    b.cylinder(0, -0.055f, -0.24f, 0.042f, 0.042f, 0.27f, 12, 'Z', POLY, 0.4f, 0f);
                    rail(b, 0.066f, -0.38f, -0.10f);
                    ironsights(b, 0.07f, -0.52f, -0.08f);
                    pistolGrip(b, -0.06f, 0.12f);
                    stock(b, -0.06f, 0.22f, STEEL, true);
                    break;
                }
                if (vector) {
                    b.box(0, 0.035f, -0.25f, 0.060f, 0.11f, 0.36f, POLY, 0.4f, 0f);
                    b.box(0, -0.055f, -0.16f, 0.048f, 0.14f, 0.12f, POLY, 0.3f, 0f);
                    b.cylinder(0, 0.025f, -0.52f, 0.014f, 0.014f, 0.16f, 10, 'Z', STEEL, 0.85f, 0f);
                    muzzle(b, -0.61f, 0.014f, true);
                    rail(b, 0.093f, -0.42f, -0.08f);
                    scope(b, 0.135f, -0.28f, 0.14f, 0.022f);
                    pistolGrip(b, -0.04f, 0.12f);
                    magazine(b, -0.18f, 0.22f, 0.038f, STEEL, false);
                    stock(b, -0.06f, 0.24f, POLY, true);
                    break;
                }
                if (p90) {
                    b.box(0, 0.030f, -0.22f, 0.070f, 0.105f, 0.40f, POLY, 0.35f, 0f);
                    b.box(0, 0.060f, -0.02f, 0.055f, 0.032f, 0.26f, GL.color(0x2d5866), 0.35f, 0.1f);
                    b.cylinder(0, 0.030f, -0.52f, 0.014f, 0.014f, 0.18f, 10, 'Z', STEEL, 0.85f, 0f);
                    muzzle(b, -0.62f, 0.014f, false);
                    rail(b, 0.086f, -0.38f, -0.06f);
                    scope(b, 0.125f, -0.22f, 0.14f, 0.024f);
                    b.box(0, -0.05f, -0.10f, 0.044f, 0.022f, 0.11f, GL.color(0x2d5866), 0.2f, 0.1f);
                    break;
                }
                float[] body = ump ? POLY : STEEL;
                b.box(0, 0.02f, -0.24f, 0.056f, 0.085f, 0.34f, body, 0.6f, 0f);
                b.cylinder(0, 0.022f, -0.47f, 0.016f, 0.016f, 0.14f, 10, 'Z', STEEL, 0.85f, 0f);
                muzzle(b, -0.55f, 0.016f, false);
                b.box(0, -0.025f, -0.40f, 0.052f, 0.05f, 0.14f, POLY, 0.3f, 0f);
                rail(b, 0.066f, -0.38f, -0.10f);
                ironsights(b, 0.07f, -0.52f, -0.08f);
                pistolGrip(b, -0.06f, 0.12f);
                triggerGuard(b, -0.06f);
                magazine(b, -0.25f, ump?0.20f:0.22f, 0.04f, POLY, false);
                stock(b, -0.07f, 0.24f, POLY, !ump);
                break;
            }
            case WeaponDef.AK74:
            case WeaponDef.AKM:
            case WeaponDef.G36C:
            case WeaponDef.M16A4: {
                if (id == WeaponDef.G36C || id == WeaponDef.M16A4) {
                    boolean g36 = id == WeaponDef.G36C;
                    float[] body = g36 ? POLY : STEEL;
                    b.box(0, 0.025f, -0.24f, 0.060f, 0.092f, 0.36f, body, 0.45f, 0f);
                    b.box(0, 0.020f, -0.50f, 0.056f, 0.062f, 0.22f, body, 0.45f, 0f);
                    b.cylinder(0, 0.025f, -0.70f, 0.012f, 0.012f, 0.22f, 10, 'Z', STEEL, 0.9f, 0f);
                    muzzle(b, -0.80f, 0.012f, !g36);
                    rail(b, 0.074f, -0.60f, -0.08f);
                    if (g36) {
                        b.box(0, 0.125f, -0.24f, 0.055f, 0.048f, 0.16f, POLY, 0.4f, 0f);
                        b.cylinder(0, 0.125f, -0.325f, 0.018f, 0.018f, 0.01f, 10, 'Z', GLASS, 0.9f, 0.2f);
                    } else scope(b, 0.135f, -0.24f, 0.16f, 0.023f);
                    pistolGrip(b, -0.06f, 0.125f);
                    triggerGuard(b, -0.06f);
                    magazine(b, -0.25f, 0.22f, 0.042f, g36 ? TAN : STEEL, false);
                    stock(b, -0.06f, 0.26f, body, true);
                    break;
                }
                boolean akm = id == WeaponDef.AKM;
                float[] wood = akm ? WOOD : GL.color(0x8c5a36);
                b.box(0, 0.025f, -0.26f, 0.058f, 0.09f, 0.38f, STEEL, 0.7f, 0f);
                b.box(0, -0.025f, -0.25f, 0.050f, 0.04f, 0.30f, STEEL, 0.7f, 0f);
                b.box(0, 0.002f, -0.50f, 0.062f, 0.065f, 0.24f, wood, 0.05f, 0f);
                b.cylinder(0, 0.025f, -0.70f, 0.014f, 0.014f, 0.22f, 10, 'Z', STEEL, 0.85f, 0f);
                muzzle(b, -0.81f, 0.014f, akm);
                b.box(0, 0.0f, -0.61f, 0.018f, 0.11f, 0.02f, wood, 0f, 0f); // front sight block
                b.box(0, 0.062f, -0.61f, 0.016f, 0.03f, 0.012f, STEEL, 0.8f, 0f);
                ironsights(b, 0.073f, -0.61f, -0.12f);
                pistolGrip(b, -0.05f, 0.125f, wood);
                triggerGuard(b, -0.05f);
                magazine(b, -0.26f, 0.24f, 0.044f, akm?wood:GL.color(0x533b2a), true);
                stock(b, -0.07f, 0.27f, wood, false);
                break;
            }
            case WeaponDef.M4A1:
            case WeaponDef.SCARH: {
                boolean scar = id == WeaponDef.SCARH;
                float[] body = scar ? TAN : POLY;
                b.box(0, 0.025f, -0.24f, 0.062f, 0.095f, 0.36f, body, 0.45f, 0f);
                b.box(0, -0.025f, -0.24f, 0.052f, 0.04f, 0.30f, body, 0.45f, 0f);
                b.box(0, 0.02f, -0.51f, 0.058f, 0.065f, 0.22f, scar?TAN:POLY, 0.4f, 0f);
                rail(b, 0.075f, -0.60f, -0.08f);
                b.cylinder(0, 0.022f, -0.72f, 0.012f, 0.012f, 0.22f, 10, 'Z', STEEL, 0.9f, 0f);
                muzzle(b, -0.83f, 0.012f, true);
                scope(b, 0.115f, -0.30f, scar?0.22f:0.16f, 0.024f);
                pistolGrip(b, -0.06f, 0.125f);
                triggerGuard(b, -0.06f);
                magazine(b, -0.25f, scar?0.20f:0.22f, 0.042f, STEEL, scar);
                stock(b, -0.06f, 0.26f, body, !scar);
                break;
            }
            case WeaponDef.SPAS12:
            case WeaponDef.M870:
            case WeaponDef.AA12: {
                if (id == WeaponDef.AA12) {
                    b.box(0, 0.030f, -0.24f, 0.076f, 0.115f, 0.40f, POLY, 0.55f, 0f);
                    b.cylinder(0, 0.042f, -0.58f, 0.024f, 0.024f, 0.38f, 12, 'Z', STEEL, 0.85f, 0f);
                    b.box(0, -0.02f, -0.48f, 0.070f, 0.060f, 0.26f, OLIVE, 0.4f, 0f);
                    muzzle(b, -0.78f, 0.024f, true);
                    rail(b, 0.090f, -0.42f, -0.06f);
                    ironsights(b, 0.095f, -0.72f, -0.08f);
                    b.box(0, -0.095f, -0.24f, 0.080f, 0.13f, 0.24f, POLY, 0.4f, 0f); // drum
                    pistolGrip(b, -0.06f, 0.12f);
                    stock(b, -0.06f, 0.26f, POLY, true);
                    break;
                }
                boolean spas = id == WeaponDef.SPAS12;
                b.box(0, 0.025f, -0.25f, 0.062f, 0.085f, 0.36f, STEEL, 0.7f, 0f);
                b.cylinder(0, 0.038f, -0.56f, 0.019f, 0.019f, 0.34f, 12, 'Z', STEEL, 0.85f, 0f);
                b.cylinder(0, 0.005f, -0.56f, 0.016f, 0.016f, 0.30f, 10, 'Z', POLY, 0.5f, 0f);
                b.box(0, -0.02f, -0.48f, 0.058f, 0.05f, 0.20f, spas?POLY:WOOD, spas?0.3f:0.05f, 0f);
                muzzle(b, -0.74f, 0.019f, false);
                ironsights(b, 0.072f, -0.70f, -0.10f);
                pistolGrip(b, -0.05f, 0.12f, spas?POLY:WOOD);
                triggerGuard(b, -0.05f);
                stock(b, -0.07f, 0.28f, spas?POLY:WOOD, spas);
                break;
            }
            case WeaponDef.AWP:
            case WeaponDef.M82:
            case WeaponDef.SVD: {
                if (id == WeaponDef.SVD) {
                    float[] wood = GL.color(0x8c5a36);
                    b.box(0, 0.025f, -0.26f, 0.060f, 0.090f, 0.40f, STEEL, 0.7f, 0f);
                    b.box(0, 0.002f, -0.50f, 0.058f, 0.062f, 0.22f, wood, 0.05f, 0f);
                    b.cylinder(0, 0.025f, -0.76f, 0.013f, 0.013f, 0.30f, 10, 'Z', STEEL, 0.9f, 0f);
                    muzzle(b, -0.91f, 0.013f, true);
                    rail(b, 0.074f, -0.48f, -0.08f);
                    scope(b, 0.135f, -0.28f, 0.26f, 0.026f);
                    pistolGrip(b, -0.06f, 0.12f, wood);
                    triggerGuard(b, -0.06f);
                    magazine(b, -0.25f, 0.13f, 0.042f, STEEL, false);
                    stock(b, -0.06f, 0.28f, wood, true);
                    break;
                }
                boolean barrett = id == WeaponDef.M82;
                float[] body = barrett ? OLIVE : GL.color(0x546046);
                float L = barrett ? 1.25f : 1.12f;
                b.box(0, 0.025f, -0.28f, 0.072f, 0.10f, 0.44f, body, 0.4f, 0f);
                b.box(0, -0.025f, -0.28f, 0.06f, 0.04f, 0.34f, body, 0.4f, 0f);
                b.cylinder(0, 0.032f, -0.72f, 0.017f, 0.017f, L*0.48f, 12, 'Z', STEEL, 0.9f, 0f);
                muzzle(b, -0.72f - L*0.24f, 0.020f, true);
                rail(b, 0.080f, -0.55f, -0.05f);
                scope(b, 0.145f, barrett?-0.42f:-0.32f, barrett?0.36f:0.30f, barrett?0.035f:0.028f);
                b.box(0, 0.045f, -0.78f, 0.05f, 0.08f, 0.025f, POLY, 0.5f, 0f); // bipod folded
                pistolGrip(b, -0.05f, 0.125f);
                triggerGuard(b, -0.05f);
                magazine(b, -0.25f, 0.13f, 0.055f, STEEL, false);
                stock(b, -0.06f, barrett?0.34f:0.30f, body, barrett);
                if (barrett) b.box(0, -0.05f, -0.10f, 0.10f, 0.03f, 0.10f, POLY, 0.3f, 0f); // cheek riser
                break;
            }
            case WeaponDef.M249:
            case WeaponDef.PKM: {
                if (id == WeaponDef.PKM) {
                    b.box(0, 0.025f, -0.26f, 0.080f, 0.110f, 0.44f, STEEL, 0.7f, 0f);
                    b.cylinder(0, 0.030f, -0.70f, 0.016f, 0.016f, 0.40f, 10, 'Z', STEEL, 0.9f, 0f);
                    muzzle(b, -0.90f, 0.016f, true);
                    b.box(0, -0.10f, -0.28f, 0.13f, 0.14f, 0.26f, WOOD, 0.05f, 0f); // ammo box
                    ironsights(b, 0.084f, -0.80f, -0.10f);
                    pistolGrip(b, -0.06f, 0.13f, WOOD);
                    stock(b, -0.05f, 0.28f, WOOD, false);
                    break;
                }
                b.box(0, 0.025f, -0.26f, 0.075f, 0.105f, 0.42f, OLIVE, 0.5f, 0f);
                b.cylinder(0, 0.028f, -0.66f, 0.014f, 0.014f, 0.35f, 10, 'Z', STEEL, 0.9f, 0f);
                muzzle(b, -0.84f, 0.014f, true);
                b.box(0, -0.04f, -0.54f, 0.075f, 0.075f, 0.24f, POLY, 0.3f, 0f);
                rail(b, 0.082f, -0.48f, -0.08f);
                ironsights(b, 0.088f, -0.76f, -0.10f);
                b.cylinder(0, -0.13f, -0.26f, 0.11f, 0.11f, 0.12f, 14, 'X', OLIVE, 0.4f, 0f); // drum mag
                pistolGrip(b, -0.06f, 0.13f);
                triggerGuard(b, -0.06f);
                stock(b, -0.05f, 0.28f, POLY, true);
                break;
            }
            case WeaponDef.M134: {
                b.box(0, 0.025f, -0.20f, 0.11f, 0.12f, 0.30f, STEEL, 0.85f, 0f);
                b.cylinder(0, 0.025f, -0.50f, 0.075f, 0.075f, 0.34f, 14, 'Z', POLY, 0.85f, 0f);
                b.cylinder(0, 0.025f, -0.70f, 0.078f, 0.078f, 0.04f, 14, 'Z', STEEL, 0.9f, 0f);
                b.box(0, -0.09f, -0.10f, 0.04f, 0.16f, 0.05f, POLY, 0.3f, 0f);
                b.box(0, 0.13f, -0.20f, 0.05f, 0.05f, 0.08f, STEEL, 0.8f, 0f);
                pistolGrip(b, 0.02f, 0.13f);
                break;
            }
            default:
                b.box(0, 0.02f, -0.3f, 0.06f, 0.08f, 0.4f, STEEL, 0.7f, 0f);
                break;
        }
        return b.build();
    }

    private static float[] C_RED() { return GL.color(0xa83226); }

    private static GL.Mesh buildMinigunBarrels() {
        GL.MeshBuilder b = new GL.MeshBuilder();
        for (int i = 0; i < 6; i++) {
            float a = Math3D.TAU * i / 6f;
            b.cylinder((float) Math.cos(a)*0.038f, 0.025f + (float) Math.sin(a)*0.038f,
                    -0.70f, 0.011f, 0.011f, 0.44f, 8, 'Z', STEEL, 0.9f, 0f);
        }
        b.cylinder(0, 0.025f, -0.49f, 0.072f, 0.072f, 0.03f, 14, 'Z', POLY, 0.85f, 0f);
        b.cylinder(0, 0.025f, -0.92f, 0.072f, 0.072f, 0.03f, 14, 'Z', POLY, 0.85f, 0f);
        return b.build();
    }

    void dispose() {
        for (GL.Mesh m : models) if (m != null) m.dispose();
        if (minigunBarrels != null) minigunBarrels.dispose();
    }
}
