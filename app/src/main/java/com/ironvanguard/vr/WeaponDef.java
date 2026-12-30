package com.ironvanguard.vr;

/** Realistic weapon catalogue and per-instance magazine/reload state. */
final class WeaponDef {
    static final int PISTOL = 0, DEAGLE = 1, MP5 = 2, UMP = 3, AK74 = 4, M4A1 = 5,
            SCARH = 6, AKM = 7, SPAS12 = 8, M870 = 9, AWP = 10, M82 = 11,
            M249 = 12, M134 = 13, RPG7 = 14, KNIFE = 15, COUNT = 16;

    final int id;
    final String name, category, caliber;
    final float damage;          // body damage per pellet
    final float headMult;
    final float rpm;             // rounds per minute
    final int magSize;
    final int maxReserve;
    final float reloadSec;
    final float spreadHip;       // radians
    final float spreadAds;
    final float recoilPitch;     // radians per shot
    final float recoilYaw;
    final int pellets;
    final float velocity;        // m/s
    final float gravityScale;    // bullet drop multiplier
    final float range;
    final int sound;
    final boolean automatic;
    final float zoomFov;         // FOV when aiming down sights
    final float splash;          // explosion radius (0 = none)
    final float mass;            // affects sway/hand tracking
    final int viewScale;         // model style id
    final float muzzleSize;

    private WeaponDef(int id, String name, String category, String caliber, float damage,
                      float headMult, float rpm, int magSize, int maxReserve, float reloadSec,
                      float spreadHip, float spreadAds, float recoilPitch, float recoilYaw,
                      int pellets, float velocity, float gravityScale, float range, int sound,
                      boolean automatic, float zoomFov, float splash, float mass, int viewScale,
                      float muzzleSize) {
        this.id = id; this.name = name; this.category = category; this.caliber = caliber;
        this.damage = damage; this.headMult = headMult; this.rpm = rpm; this.magSize = magSize;
        this.maxReserve = maxReserve; this.reloadSec = reloadSec;
        this.spreadHip = spreadHip; this.spreadAds = spreadAds;
        this.recoilPitch = recoilPitch; this.recoilYaw = recoilYaw;
        this.pellets = pellets; this.velocity = velocity; this.gravityScale = gravityScale;
        this.range = range; this.sound = sound; this.automatic = automatic;
        this.zoomFov = zoomFov; this.splash = splash; this.mass = mass;
        this.viewScale = viewScale; this.muzzleSize = muzzleSize;
    }

    static final WeaponDef[] ALL = new WeaponDef[COUNT];
    static {
        ALL[PISTOL]  = new WeaponDef(PISTOL, "M9 Beretta", "Пистолет", "9x19mm", 26, 2.4f, 420, 15, 120, 1.7f,
                0.016f, 0.004f, 0.020f, 0.005f, 1, 390, 1f, 90, SoundEngine.PISTOL, false, 58f, 0, 0.45f, 0, 0.09f);
        ALL[DEAGLE]  = new WeaponDef(DEAGLE, "Desert Eagle", "Пистолет", ".50 AE", 62, 2.6f, 210, 7, 56, 2.1f,
                0.018f, 0.004f, 0.055f, 0.012f, 1, 470, 0.9f, 120, SoundEngine.PISTOL, false, 56f, 0, 0.75f, 1, 0.15f);
        ALL[MP5]     = new WeaponDef(MP5, "MP5A3", "ПП", "9x19mm", 24, 2.1f, 800, 30, 240, 2.3f,
                0.023f, 0.008f, 0.014f, 0.006f, 1, 400, 1f, 100, SoundEngine.SMG, true, 60f, 0, 0.75f, 2, 0.09f);
        ALL[UMP]     = new WeaponDef(UMP, "UMP-45", "ПП", ".45 ACP", 34, 2.2f, 600, 25, 200, 2.4f,
                0.024f, 0.008f, 0.020f, 0.007f, 1, 350, 1.1f, 100, SoundEngine.SMG, true, 60f, 0, 0.85f, 2, 0.10f);
        ALL[AK74]    = new WeaponDef(AK74, "АК-74М", "Автомат", "5.45x39mm", 36, 2.5f, 650, 30, 270, 2.6f,
                0.022f, 0.005f, 0.022f, 0.009f, 1, 900, 0.8f, 180, SoundEngine.RIFLE, true, 52f, 0, 1.1f, 3, 0.12f);
        ALL[M4A1]    = new WeaponDef(M4A1, "M4A1 Carbine", "Автомат", "5.56x45mm", 33, 2.5f, 750, 30, 270, 2.4f,
                0.018f, 0.004f, 0.016f, 0.006f, 1, 950, 0.75f, 190, SoundEngine.RIFLE, true, 50f, 0, 1.0f, 4, 0.11f);
        ALL[SCARH]   = new WeaponDef(SCARH, "FN SCAR-H", "Боевая винтовка", "7.62x51mm", 55, 2.6f, 600, 20, 180, 2.7f,
                0.020f, 0.004f, 0.032f, 0.010f, 1, 820, 0.7f, 220, SoundEngine.RIFLE, true, 46f, 0, 1.25f, 5, 0.14f);
        ALL[AKM]     = new WeaponDef(AKM, "АКМ", "Автомат", "7.62x39mm", 46, 2.5f, 600, 30, 240, 2.7f,
                0.025f, 0.006f, 0.030f, 0.011f, 1, 715, 0.85f, 175, SoundEngine.RIFLE, true, 52f, 0, 1.2f, 3, 0.13f);
        ALL[SPAS12]  = new WeaponDef(SPAS12, "SPAS-12", "Дробовик", "12/70", 17, 1.6f, 180, 8, 64, 3.1f,
                0.055f, 0.035f, 0.085f, 0.020f, 9, 380, 1.6f, 45, SoundEngine.SHOTGUN, false, 62f, 0, 1.5f, 6, 0.20f);
        ALL[M870]    = new WeaponDef(M870, "Remington 870", "Дробовик", "12/70", 19, 1.6f, 95, 6, 60, 3.4f,
                0.050f, 0.030f, 0.095f, 0.018f, 8, 390, 1.5f, 45, SoundEngine.SHOTGUN, false, 62f, 0, 1.4f, 7, 0.20f);
        ALL[AWP]     = new WeaponDef(AWP, "AWP / M24", "Снайперская", ".338 Lapua", 155, 3.0f, 48, 5, 40, 3.6f,
                0.060f, 0.0006f, 0.130f, 0.012f, 1, 1250, 0.45f, 400, SoundEngine.SNIPER, false, 20f, 0, 1.6f, 8, 0.18f);
        ALL[M82]     = new WeaponDef(M82, "Barrett M82", "Снайперская", ".50 BMG", 260, 3.2f, 40, 10, 60, 4.5f,
                0.075f, 0.0010f, 0.200f, 0.022f, 1, 1400, 0.35f, 500, SoundEngine.SNIPER, false, 22f, 0, 2.3f, 9, 0.24f);
        ALL[M249]    = new WeaponDef(M249, "M249 SAW", "Пулемёт", "5.56x45mm", 34, 2.4f, 750, 100, 600, 5.0f,
                0.036f, 0.010f, 0.022f, 0.010f, 1, 920, 0.8f, 200, SoundEngine.LMG, true, 55f, 0, 2.0f, 10, 0.13f);
        ALL[M134]    = new WeaponDef(M134, "M134 Minigun", "Пулемёт", "7.62x51mm", 40, 2.3f, 1800, 500, 1500, 7.0f,
                0.055f, 0.022f, 0.012f, 0.012f, 1, 950, 0.8f, 220, SoundEngine.LMG, true, 60f, 0, 2.8f, 11, 0.13f);
        ALL[RPG7]    = new WeaponDef(RPG7, "РПГ-7", "Гранатомёт", "PG-7VL 93mm", 220, 1.0f, 30, 1, 12, 4.0f,
                0.030f, 0.010f, 0.150f, 0.015f, 1, 115, 2.5f, 300, SoundEngine.ROCKET, false, 58f, 6.0f, 2.0f, 12, 0.30f);
        ALL[KNIFE]   = new WeaponDef(KNIFE, "Боевой нож", "Ближний бой", "сталь", 95, 2.0f, 110, 1, 1, 0.1f,
                0.01f, 0.01f, 0.01f, 0.01f, 1, 2, 0f, 2.2f, SoundEngine.DIRT, false, 75f, 0, 0.25f, 13, 0f);
    }

    static final class Instance {
        public final WeaponDef def;
        public int mag, reserve;
        public float cooldown, reloadLeft, spin, kickPitch, kickYaw, sway, lastShotTime = -10f;
        public boolean wasTriggerDown;

        Instance(WeaponDef d) {
            def = d;
            mag = d.magSize;
            reserve = d.maxReserve;
        }

        void refill() { mag = def.magSize; reserve = def.maxReserve; reloadLeft = 0f; cooldown = 0f; }

        boolean startReload() {
            if (reloadLeft > 0f || mag >= def.magSize || reserve <= 0) return false;
            reloadLeft = def.reloadSec;
            return true;
        }

        /** Returns true if a shot should be fired this frame. */
        boolean update(float dt, boolean trigger, boolean ads, float time, SoundEngine sound, float volume) {
            cooldown = Math.max(0f, cooldown - dt);
            kickPitch *= (float) Math.exp(-dt * 11f);
            kickYaw *= (float) Math.exp(-dt * 11f);
            spin = Math3D.lerp(spin, (def.id == M134 && trigger) ? 1f : 0f, Math3D.clamp(dt * 5f, 0f, 1f));
            if (reloadLeft > 0f) {
                reloadLeft -= dt;
                if (reloadLeft <= 0f) {
                    int need = def.magSize - mag;
                    int take = Math.min(need, reserve);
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
