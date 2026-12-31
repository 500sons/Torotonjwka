package com.ironvanguard.vr;

/** Realistic weapon catalogue (27 weapons) and per-instance magazine/reload state. */
final class WeaponDef {
    static final int PISTOL = 0, DEAGLE = 1, MP5 = 2, UMP = 3, AK74 = 4, M4A1 = 5,
            SCARH = 6, AKM = 7, SPAS12 = 8, M870 = 9, AWP = 10, M82 = 11,
            M249 = 12, M134 = 13, RPG7 = 14, KNIFE = 15,
            GLOCK18 = 16, BIZON = 17, VECTOR = 18, P90 = 19, G36C = 20,
            M16A4 = 21, SVD = 22, AA12 = 23, PKM = 24, M79 = 25, KATANA = 26, COUNT = 27;

    final int id;
    final String name, category, caliber;
    final float damage;
    final float headMult;
    final float rpm;
    final int magSize;
    final int maxReserve;
    final float reloadSec;
    final float spreadHip;
    final float spreadAds;
    final float recoilPitch;
    final float recoilYaw;
    final int pellets;
    final float velocity;
    final float gravityScale;
    final float range;
    final int sound;
    final boolean automatic;
    final float zoomFov;
    final float splash;
    final float mass;
    final float muzzleSize;

    private WeaponDef(int id, String name, String category, String caliber, float damage,
                      float headMult, float rpm, int magSize, int maxReserve, float reloadSec,
                      float spreadHip, float spreadAds, float recoilPitch, float recoilYaw,
                      int pellets, float velocity, float gravityScale, float range, int sound,
                      boolean automatic, float zoomFov, float splash, float mass, float muzzleSize) {
        this.id = id; this.name = name; this.category = category; this.caliber = caliber;
        this.damage = damage; this.headMult = headMult; this.rpm = rpm; this.magSize = magSize;
        this.maxReserve = maxReserve; this.reloadSec = reloadSec;
        this.spreadHip = spreadHip; this.spreadAds = spreadAds;
        this.recoilPitch = recoilPitch; this.recoilYaw = recoilYaw;
        this.pellets = pellets; this.velocity = velocity; this.gravityScale = gravityScale;
        this.range = range; this.sound = sound; this.automatic = automatic;
        this.zoomFov = zoomFov; this.splash = splash; this.mass = mass;
        this.muzzleSize = muzzleSize;
    }

    static final WeaponDef[] ALL = new WeaponDef[COUNT];
    static {
        ALL[PISTOL]  = new WeaponDef(PISTOL, "M9 Beretta", "Пистолет", "9x19mm", 26, 2.4f, 420, 15, 120, 1.7f,
                0.016f, 0.004f, 0.020f, 0.005f, 1, 390, 1f, 90, SoundEngine.PISTOL, false, 58f, 0, 0.45f, 0.09f);
        ALL[DEAGLE]  = new WeaponDef(DEAGLE, "Desert Eagle", "Пистолет", ".50 AE", 62, 2.6f, 210, 7, 56, 2.1f,
                0.018f, 0.004f, 0.055f, 0.012f, 1, 470, 0.9f, 120, SoundEngine.PISTOL, false, 56f, 0, 0.75f, 0.15f);
        ALL[MP5]     = new WeaponDef(MP5, "MP5A3", "ПП", "9x19mm", 24, 2.1f, 800, 30, 240, 2.3f,
                0.023f, 0.008f, 0.014f, 0.006f, 1, 400, 1f, 100, SoundEngine.SMG, true, 60f, 0, 0.75f, 0.09f);
        ALL[UMP]     = new WeaponDef(UMP, "UMP-45", "ПП", ".45 ACP", 34, 2.2f, 600, 25, 200, 2.4f,
                0.024f, 0.008f, 0.020f, 0.007f, 1, 350, 1.1f, 100, SoundEngine.SMG, true, 60f, 0, 0.85f, 0.10f);
        ALL[AK74]    = new WeaponDef(AK74, "АК-74М", "Автомат", "5.45x39mm", 36, 2.5f, 650, 30, 270, 2.6f,
                0.022f, 0.005f, 0.022f, 0.009f, 1, 900, 0.8f, 180, SoundEngine.RIFLE, true, 52f, 0, 1.1f, 0.12f);
        ALL[M4A1]    = new WeaponDef(M4A1, "M4A1 Carbine", "Автомат", "5.56x45mm", 33, 2.5f, 750, 30, 270, 2.4f,
                0.018f, 0.004f, 0.016f, 0.006f, 1, 950, 0.75f, 190, SoundEngine.RIFLE, true, 50f, 0, 1.0f, 0.11f);
        ALL[SCARH]   = new WeaponDef(SCARH, "FN SCAR-H", "Боевая винтовка", "7.62x51mm", 55, 2.6f, 600, 20, 180, 2.7f,
                0.020f, 0.004f, 0.032f, 0.010f, 1, 820, 0.7f, 220, SoundEngine.RIFLE, true, 46f, 0, 1.25f, 0.14f);
        ALL[AKM]     = new WeaponDef(AKM, "АКМ", "Автомат", "7.62x39mm", 46, 2.5f, 600, 30, 240, 2.7f,
                0.025f, 0.006f, 0.030f, 0.011f, 1, 715, 0.85f, 175, SoundEngine.RIFLE, true, 52f, 0, 1.2f, 0.13f);
        ALL[SPAS12]  = new WeaponDef(SPAS12, "SPAS-12", "Дробовик", "12/70", 17, 1.6f, 180, 8, 64, 3.1f,
                0.055f, 0.035f, 0.085f, 0.020f, 9, 380, 1.6f, 45, SoundEngine.SHOTGUN, false, 62f, 0, 1.5f, 0.20f);
        ALL[M870]    = new WeaponDef(M870, "Remington 870", "Дробовик", "12/70", 19, 1.6f, 95, 6, 60, 3.4f,
                0.050f, 0.030f, 0.095f, 0.018f, 8, 390, 1.5f, 45, SoundEngine.SHOTGUN, false, 62f, 0, 1.4f, 0.20f);
        ALL[AWP]     = new WeaponDef(AWP, "AWP / M24", "Снайперская", ".338 Lapua", 155, 3.0f, 48, 5, 40, 3.6f,
                0.060f, 0.0006f, 0.130f, 0.012f, 1, 1250, 0.45f, 400, SoundEngine.SNIPER, false, 20f, 0, 1.6f, 0.18f);
        ALL[M82]     = new WeaponDef(M82, "Barrett M82", "Снайперская", ".50 BMG", 260, 3.2f, 40, 10, 60, 4.5f,
                0.075f, 0.0010f, 0.200f, 0.022f, 1, 1400, 0.35f, 500, SoundEngine.SNIPER, false, 22f, 0, 2.3f, 0.24f);
        ALL[M249]    = new WeaponDef(M249, "M249 SAW", "Пулемёт", "5.56x45mm", 34, 2.4f, 750, 100, 600, 5.0f,
                0.036f, 0.010f, 0.022f, 0.010f, 1, 920, 0.8f, 200, SoundEngine.LMG, true, 55f, 0, 2.0f, 0.13f);
        ALL[M134]    = new WeaponDef(M134, "M134 Minigun", "Пулемёт", "7.62x51mm", 40, 2.3f, 1800, 500, 1500, 7.0f,
                0.055f, 0.022f, 0.012f, 0.012f, 1, 950, 0.8f, 220, SoundEngine.LMG, true, 60f, 0, 2.8f, 0.13f);
        ALL[RPG7]    = new WeaponDef(RPG7, "РПГ-7", "Гранатомёт", "PG-7VL 93mm", 220, 1.0f, 30, 1, 12, 4.0f,
                0.030f, 0.010f, 0.150f, 0.015f, 1, 115, 2.5f, 300, SoundEngine.ROCKET, false, 58f, 6.0f, 2.0f, 0.30f);
        ALL[KNIFE]   = new WeaponDef(KNIFE, "Боевой нож", "Ближний бой", "сталь", 95, 2.0f, 110, 1, 1, 0.1f,
                0.01f, 0.01f, 0.01f, 0.01f, 1, 2, 0f, 2.2f, SoundEngine.DIRT, false, 75f, 0, 0.25f, 0f);
        // --- New arsenal ---
        ALL[GLOCK18] = new WeaponDef(GLOCK18, "Glock 18", "Пистолет", "9x19mm", 24, 2.3f, 1100, 33, 198, 2.0f,
                0.018f, 0.006f, 0.016f, 0.008f, 1, 380, 1f, 85, SoundEngine.SMG, true, 58f, 0, 0.45f, 0.09f);
        ALL[BIZON]   = new WeaponDef(BIZON, "ПП-19 «Бизон»", "ПП", "9x18mm", 23, 2.0f, 650, 64, 320, 3.2f,
                0.027f, 0.009f, 0.013f, 0.007f, 1, 330, 1.2f, 95, SoundEngine.SMG, true, 60f, 0, 0.9f, 0.10f);
        ALL[VECTOR]  = new WeaponDef(VECTOR, "KRISS Vector", "ПП", ".45 ACP", 31, 2.2f, 1100, 33, 264, 2.3f,
                0.020f, 0.006f, 0.011f, 0.005f, 1, 340, 1.1f, 100, SoundEngine.SMG, true, 58f, 0, 0.85f, 0.11f);
        ALL[P90]     = new WeaponDef(P90, "FN P90", "ПП", "5.7x28mm", 28, 2.4f, 900, 50, 450, 2.8f,
                0.019f, 0.006f, 0.012f, 0.005f, 1, 760, 0.9f, 150, SoundEngine.SMG, true, 56f, 0, 0.9f, 0.10f);
        ALL[G36C]    = new WeaponDef(G36C, "HK G36C", "Автомат", "5.56x45mm", 35, 2.5f, 750, 30, 270, 2.4f,
                0.018f, 0.004f, 0.016f, 0.006f, 1, 920, 0.75f, 190, SoundEngine.RIFLE, true, 50f, 0, 1.0f, 0.11f);
        ALL[M16A4]   = new WeaponDef(M16A4, "M16A4", "Автомат", "5.56x45mm", 34, 2.5f, 700, 30, 270, 2.5f,
                0.017f, 0.004f, 0.017f, 0.006f, 1, 960, 0.75f, 200, SoundEngine.RIFLE, true, 48f, 0, 1.05f, 0.11f);
        ALL[SVD]     = new WeaponDef(SVD, "СВД Dragunov", "Марксманская", "7.62x54R", 95, 2.8f, 120, 10, 80, 3.4f,
                0.035f, 0.0012f, 0.095f, 0.010f, 1, 1150, 0.5f, 340, SoundEngine.SNIPER, false, 28f, 0, 1.5f, 0.16f);
        ALL[AA12]    = new WeaponDef(AA12, "AA-12", "Дробовик", "12/70", 15, 1.6f, 300, 20, 160, 3.6f,
                0.062f, 0.038f, 0.070f, 0.018f, 8, 340, 1.7f, 42, SoundEngine.SHOTGUN, true, 62f, 0, 1.7f, 0.21f);
        ALL[PKM]     = new WeaponDef(PKM, "ПКМ", "Пулемёт", "7.62x54R", 58, 2.6f, 650, 100, 500, 6.0f,
                0.042f, 0.012f, 0.032f, 0.014f, 1, 880, 0.7f, 280, SoundEngine.LMG, true, 52f, 0, 2.4f, 0.16f);
        ALL[M79]     = new WeaponDef(M79, "M79 Grenadier", "Гранатомёт", "40x46mm", 190, 1.0f, 45, 1, 18, 2.6f,
                0.020f, 0.006f, 0.110f, 0.010f, 1, 78, 2.8f, 220, SoundEngine.ROCKET, false, 58f, 4.8f, 1.2f, 0.24f);
        ALL[KATANA]  = new WeaponDef(KATANA, "Катана", "Ближний бой", "сталь", 160, 2.2f, 150, 1, 1, 0.1f,
                0.01f, 0.01f, 0.01f, 0.01f, 1, 3, 0f, 2.4f, SoundEngine.DIRT, false, 75f, 0, 0.35f, 0f);
    }

    static final class Instance {
        public final WeaponDef def;
        public int mag, reserve;
        public float cooldown, reloadLeft, spin, kickPitch, kickYaw, sway, lastShotTime = -10f;
        public boolean wasTriggerDown;

        Instance(WeaponDef d) { def = d; refill(); }

        void refill() {
            mag = def.magSize; reserve = def.maxReserve;
            reloadLeft = 0f; cooldown = 0f; spin = 0f;
            kickPitch = 0f; kickYaw = 0f; wasTriggerDown = false;
        }

        boolean startReload() {
            if (reloadLeft > 0f || mag >= def.magSize || reserve <= 0) return false;
            reloadLeft = def.reloadSec;
            return true;
        }

        boolean update(float dt, boolean trigger, boolean ads, float time, SoundEngine sound, float volume) {
            cooldown = Math.max(0f, cooldown - dt);
            kickPitch *= (float) Math.exp(-dt * 11f);
            kickYaw *= (float) Math.exp(-dt * 11f);
            spin = Math3D.lerp(spin, (def.id == M134 && trigger) ? 1f : 0f, Math3D.clamp(dt * 5f, 0f, 1f));
            if (reloadLeft > 0f) {
                reloadLeft -= dt;
                if (reloadLeft <= 0f) {
                    int take = Math.min(def.magSize - mag, reserve);
                    mag += take; reserve -= take;
                    if (sound != null) sound.play(SoundEngine.RELOAD, volume * 0.6f, 0f, 1.1f);
                }
                return false;
            }
            if (mag <= 0) {
                if (trigger && !wasTriggerDown && sound != null) sound.play(SoundEngine.DRY, volume * 0.5f, 0f, 1f);
                wasTriggerDown = trigger;
                startReload();
                return false;
            }
            if ((def.id == M134 && spin < 0.65f) || cooldown > 0f) { wasTriggerDown = trigger; return false; }
            boolean fire = trigger && (def.automatic || !wasTriggerDown);
            if (fire) {
                mag--;
                cooldown = 60f / def.rpm;
                lastShotTime = time;
                float mod = ads ? 0.6f : 1f;
                kickPitch += def.recoilPitch * mod;
                kickYaw += (float) ((Math.sin(time * 71.3) + Math.cos(time * 37.1)) * 0.5) * def.recoilYaw * mod;
                if (sound != null) sound.play(def.sound, volume, 0f, 0.94f + (float) Math.sin(time * 91f) * 0.06f);
            }
            wasTriggerDown = trigger;
            return fire;
        }
    }
}
