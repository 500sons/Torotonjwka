package com.ironvanguard.vr;

import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

import java.util.ArrayList;
import java.util.List;

/** Main simulation: player, ballistics, weapons, inventory, bot AI, waves, input. */
final class GameEngine implements BotContext {
    final Settings settings;
    final World world;
    final WeaponModels weaponModels;
    final Bot.Meshes botMeshes;
    final Effects effects = new Effects();
    final SoundEngine sound;
    final HandTracker handTracker;
    final Math3D.Rng rng = new Math3D.Rng(20261230);
    final List<Bot> bots = new ArrayList<>();
    final List<Rocket> rockets = new ArrayList<>();
    GameUI ui;
    GameActivity activity;

    // Player state
    final float[] pos = new float[]{0f, 1.72f, 26f};
    float yaw = 0f, pitch = 0f, roll = 0f;
    float velY, eyeHeight = 1.72f;
    boolean grounded = true, crouching, sprinting, alive = true;
    float health = 100f, regenTimer, damageFlash, deathTimer;
    int kills, deaths, score, shotsFired, shotsHit, wave = 1, streak;
    float time, waveTime, hitMarkerTime, killFeedTime;
    String killFeedText = "";
    boolean headshotFeed;
    boolean running, paused;

    // Input state
    float moveX, moveY, lookX, lookY;
    boolean trigger, adsHeld, reloadPressed, jumpPressed, crouchHeld, sprintHeld;
    int currentWeapon = WeaponDef.AK74;
    final WeaponDef.Instance[] weapons = new WeaponDef.Instance[WeaponDef.COUNT];
    boolean ads;
    float adsSmooth;
    float viewmodelX, viewmodelY, handAimX, handAimY, viewRoll, handDepth;
    float viewKickPitch, viewKickYaw;
    boolean inventoryOpen;
    boolean palmWasOpen;
    int controlMode = 0; // 0 touch, 1 gamepad, 2 hand tracking

    // Bullet-time and dodge
    boolean slowMoHeld, slowMoRequested, dodgeRequested;
    float timeScale = 1f, slowMoEnergy = 1f;
    float dodgeTimer, dodgeCooldown, dodgeInvuln, dodgeLean;
    float dodgeDirX, dodgeDirZ, dodgePendingDir;
    String combatHint = "";
    float combatHintTime;

    // Gyroscope head orientation
    private final SensorManager sensorManager;
    private final float[] gyroEuler = new float[3];
    private final float[] gyroMatrix = new float[16];
    private boolean gyroAvailable, gyroCentered;
    private float gyroBaseYaw, gyroBasePitch;
    boolean useGyro;
    private final SensorEventListener gyroListener = new SensorEventListener() {
        @Override public void onSensorChanged(SensorEvent event) {
            if (event.sensor.getType() != Sensor.TYPE_ROTATION_VECTOR) return;
            SensorManager.getRotationMatrixFromVector(gyroMatrix, event.values);
            SensorManager.getOrientation(gyroMatrix, gyroEuler);
        }
        @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {}
    };

    static final class Rocket {
        final float[] pos = new float[3], vel = new float[3];
        float life = 6f;
        int owner = 0; // 0 player, 1 bot
        Rocket(float[] p, float[] v, int owner) {
            pos[0]=p[0]; pos[1]=p[1]; pos[2]=p[2];
            vel[0]=v[0]; vel[1]=v[1]; vel[2]=v[2];
            this.owner = owner;
        }
    }

    GameEngine(GameActivity activity, Settings settings, SoundEngine sound, HandTracker handTracker) {
        this.activity = activity;
        this.settings = settings;
        this.sound = sound;
        this.handTracker = handTracker;
        world = new World();
        weaponModels = new WeaponModels();
        botMeshes = new Bot.Meshes();
        effects.setBloodEnabled(settings.blood);
        for (int i = 0; i < WeaponDef.COUNT; i++) weapons[i] = new WeaponDef.Instance(WeaponDef.ALL[i]);
        sensorManager = (SensorManager) activity.getSystemService(android.content.Context.SENSOR_SERVICE);
        Sensor rot = sensorManager != null ? sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) : null;
        gyroAvailable = rot != null;
        useGyro = gyroAvailable && settings.vrMode;
        if (gyroAvailable) sensorManager.registerListener(gyroListener, rot, SensorManager.SENSOR_DELAY_GAME);
    }

    void setUi(GameUI ui) { this.ui = ui; }

    void startNewGame() {
        pos[0] = 0f; pos[1] = 1.72f; pos[2] = 28f;
        yaw = 0f; pitch = 0f; velY = 0f; health = 100f; alive = true;
        kills = 0; deaths = 0; score = 0; shotsFired = 0; shotsHit = 0; wave = 1;
        waveTime = 0f; time = 0f; streak = 0;
        for (WeaponDef.Instance w : weapons) w.refill();
        currentWeapon = WeaponDef.AK74;
        effects.clear();
        bots.clear();
        rockets.clear();
        spawnWave();
        running = true;
        paused = false;
        gyroCentered = false;
    }

    private void spawnWave() {
        int botN = Math.min(16, Math.max(0, settings.botCount + (wave - 1)));
        int statN = settings.stationaryNpcs ? Math.min(8, settings.stationaryCount) : 0;
        int need = botN + statN;
        int aliveCount = 0;
        for (Bot b : bots) if (b.alive) aliveCount++;
        for (int i = aliveCount; i < need && bots.size() < 24; i++) {
            boolean stationary = (i >= botN);
            int team = (settings.botVsBot && (i % 3 == 2)) ? 1 : 0;
            Bot bot = new Bot(bots.size(), stationary, team);
            float[] sp = pickSpawn(bot.stationary);
            bot.spawn(sp[0], sp[2], settings.difficulty, rng);
            bots.add(bot);
        }
    }

    private float[] pickSpawn(boolean stationary) {
        if (stationary) {
            float[] s = world.spawns.get(rng.rangeInt(0, Math.min(6, world.spawns.size()-1)));
            return new float[]{s[0] + rng.range(-1.2f,1.2f), 0f, s[2] + rng.range(-1.2f,1.2f)};
        }
        for (int tries = 0; tries < 20; tries++) {
            float[] s = world.spawns.get(rng.rangeInt(7, world.spawns.size()-1));
            if (Math3D.dist3(new float[]{s[0],0,s[2]}, new float[]{pos[0],0,pos[2]}) > 16f) return s;
        }
        return world.spawns.get(7);
    }

    void selectWeapon(int id) {
        if (id < 0 || id >= WeaponDef.COUNT) return;
        if (id == currentWeapon) return;
        weapons[currentWeapon].reloadLeft = 0f;
        currentWeapon = id;
        weapons[id].spin = 0f;
        sound.play(SoundEngine.RELOAD, 0.35f, 0f, 1.45f);
        if (ui != null) ui.onWeaponChanged(WeaponDef.ALL[id]);
    }

    void cycleWeapon(int dir) {
        int next = currentWeapon;
        for (int i = 0; i < WeaponDef.COUNT; i++) {
            next = (next + dir + WeaponDef.COUNT) % WeaponDef.COUNT;
            if (weapons[next].mag > 0 || weapons[next].reserve > 0) break;
        }
        selectWeapon(next);
    }

    void update(float dt) {
        if (dt > 0.06f) dt = 0.06f;
        if (!running || paused) return;
        updateTimeScale(dt);
        float simDt = dt * timeScale;
        time += simDt;
        waveTime += simDt;
        hitMarkerTime = Math.max(0f, hitMarkerTime - dt);
        killFeedTime = Math.max(0f, killFeedTime - simDt);
        combatHintTime = Math.max(0f, combatHintTime - dt);
        damageFlash = Math.max(0f, damageFlash - simDt * 1.8f);

        updateOrientation(dt);
        updateHandTracking(dt);
        // The player keeps full control speed during bullet-time; the world slows down
        updateDodge(dt);
        updatePlayerMovement(dt);
        updateWeapon(dt);
        updateRockets(simDt);
        for (int i = bots.size() - 1; i >= 0; i--) {
            Bot b = bots.get(i);
            b.update(simDt, this);
            if (!b.visible && !b.alive) {
                // Respawn dead bots to keep the arena active
                if (time - b.deathTime > (settings.stationaryNpcs ? 11f : 5.5f)) {
                    float[] sp = pickSpawn(b.stationary);
                    b.spawn(sp[0], sp[2], settings.difficulty + (wave-1)*0.15f, rng);
                }
            }
        }
        effects.update(simDt);

        if (alive) {
            regenTimer += dt;
            if (regenTimer > 5.5f && health < 100f) health = Math.min(100f, health + dt * 9f);
        } else {
            deathTimer += dt;
            if (deathTimer > 3.5f) {
                alive = true; health = 100f; velY = 0f; damageFlash = 0f;
                pos[0] = 0f; pos[2] = 28f; pos[1] = 1.72f;
                for (WeaponDef.Instance w : weapons) w.refill();
            }
        }
        if (waveTime > 42f) { wave++; waveTime = 0f; spawnWave(); }
        if (ui != null) ui.updateHud(this);
        reloadPressed = false;
        jumpPressed = false;
        slowMoRequested = false;
        dodgeRequested = false;
    }

    /** Bullet-time: hold the key/button (or double-tap) to slow the arena while aim stays sharp. */
    private void updateTimeScale(float dt) {
        boolean want = settings.slowMotionEnabled && (slowMoHeld || slowMoRequested);
        if (want && slowMoEnergy > 0.02f) {
            slowMoEnergy = Math.max(0f, slowMoEnergy - dt * 0.30f);
            timeScale = Math3D.lerp(timeScale, 0.32f, Math3D.clamp(dt * 9f, 0f, 1f));
        } else {
            slowMoEnergy = Math.min(1f, slowMoEnergy + dt * 0.16f);
            timeScale = Math3D.lerp(timeScale, 1f, Math3D.clamp(dt * 7f, 0f, 1f));
        }
        timeScale = Math3D.clamp(timeScale, 0.30f, 1f);
    }

    /** Side-step dodge with a short invulnerability window; triggers from input, fist gesture or shake. */
    private void updateDodge(float dt) {
        dodgeCooldown = Math.max(0f, dodgeCooldown - dt);
        dodgeInvuln = Math.max(0f, dodgeInvuln - dt);
        float handDodge = 0f;
        if (settings.handTracking && handTracker != null && handTracker.trackingActive) {
            if (handTracker.dodgeLeft()) handDodge = -1f;
            else if (handTracker.dodgeRight()) handDodge = 1f;
        }
        if ((dodgeRequested || handDodge != 0f) && dodgeCooldown <= 0f && alive && !inventoryOpen) {
            dodgeCooldown = 1.15f;
            dodgeTimer = 0.30f;
            dodgeInvuln = 0.42f;
            float dir = handDodge != 0f ? handDodge
                    : (dodgePendingDir != 0f ? dodgePendingDir
                    : (Math.abs(moveX) > 0.25f ? Math.signum(moveX) : 1f));
            dodgeDirX = dir;
            dodgeDirZ = (dodgePendingDir != 0f || Math.abs(moveX) > 0.25f) ? 0f : (moveY < -0.2f ? -1f : 1f);
            dodgePendingDir = 0f;
            dodgeLean = 0f;
            sound.play(SoundEngine.FOOTSTEP, 0.5f, dir * 0.6f, 1.35f);
            setCombatHint("УКЛОНЕНИЕ · неуязвимость 0.4 с");
        }
        if (dodgeTimer > 0f) {
            dodgeTimer = Math.max(0f, dodgeTimer - dt);
            float[] right = new float[3], fwd = new float[3];
            Math3D.right(right, yaw);
            Math3D.forward(fwd, yaw, 0f);
            float step = 13.5f * dt;
            pos[0] += (right[0] * dodgeDirX + fwd[0] * dodgeDirZ * 0.75f) * step;
            pos[2] += (right[2] * dodgeDirX + fwd[2] * dodgeDirZ * 0.75f) * step;
            world.resolveHorizontal(pos, 0.36f, eyeHeight + 0.15f);
        }
        float targetLean = dodgeTimer > 0f ? -dodgeDirX * 0.16f : 0f;
        dodgeLean = Math3D.lerp(dodgeLean, targetLean, Math3D.clamp(dt * 12f, 0f, 1f));
    }

    void requestDodge(float dirX) {
        dodgeRequested = true;
        dodgePendingDir = dirX == 0f ? 0f : Math.signum(dirX);
    }

    void setCombatHint(String text) {
        combatHint = text;
        combatHintTime = 1.6f;
    }

    /** 0..1 fraction of the bullet-time bar, used by the HUD. */
    float slowMoFraction() { return slowMoEnergy; }
    boolean dodgeReady() { return dodgeCooldown <= 0f; }

    private void updateOrientation(float dt) {
        if (settings.vrMode && gyroAvailable && useGyro) {
            // Head rotation comes from the fused gyroscope sensor; look sticks add yaw offset
            float gYaw = gyroEuler[0];
            float gPitch = -gyroEuler[1];
            float gRoll = gyroEuler[2];
            if (!gyroCentered) {
                gyroBaseYaw = gYaw; gyroBasePitch = gPitch; gyroCentered = true;
            }
            yaw = gyroBaseYaw - gYaw;
            pitch = Math3D.clamp(gPitch - gyroBasePitch, -1.35f, 1.35f);
            roll = Math3D.clamp(gRoll, -0.6f, 0.6f);
        }
        float sens = settings.sensitivity;
        float sign = settings.invertY ? 1f : -1f;
        yaw -= lookX * 1.9f * sens;
        pitch += lookY * 1.5f * sens * sign;
        pitch = Math3D.clamp(pitch, -1.42f, 1.42f);
        lookX = 0f; lookY = 0f;
    }

    private void updateHandTracking(float dt) {
        if (!settings.handTracking || handTracker == null) {
            handAimX *= 0.85f; handAimY *= 0.85f;
            return;
        }
        boolean active = handTracker.trackingActive;
        if (active) {
            controlMode = 2;
            // Hand position drives the virtual weapon pose; pointing steers the reticle
            float tx = Math3D.clamp(handTracker.leftPos[0] + handTracker.rightPos[0], -1.6f, 1.6f) * 0.5f;
            float ty = Math3D.clamp(handTracker.leftPos[1] + handTracker.rightPos[1], -1.6f, 1.6f) * 0.5f;
            float conf = Math.max(handTracker.leftConfidence, handTracker.rightConfidence);
            // Pointing direction adds fine aim on top of palm position
            float steerX = Math3D.clamp(handTracker.leftAim[0] + handTracker.rightAim[0], -1.4f, 1.4f);
            float steerY = Math3D.clamp(handTracker.leftAim[1] + handTracker.rightAim[1], -1.4f, 1.4f);
            handAimX = Math3D.lerp(handAimX, (tx * 0.45f + steerX * 0.22f) * conf, Math3D.clamp(dt * 10f, 0f, 1f));
            handAimY = Math3D.lerp(handAimY, (ty * 0.35f + steerY * 0.20f) * conf, Math3D.clamp(dt * 10f, 0f, 1f));
            handDepth = Math3D.lerp(handDepth,
                    (handTracker.leftDepth + handTracker.rightDepth) * 0.5f, Math3D.clamp(dt * 8f, 0f, 1f));
            viewRoll = Math3D.lerp(viewRoll, -handTracker.rightRoll * 0.25f, dt * 6f);
            if (settings.handTracking && handTracker.openPalmGesture && !palmWasOpen && ui != null) {
                ui.onOpenPalmGesture();
            }
            palmWasOpen = handTracker.openPalmGesture;
        } else {
            palmWasOpen = false;
            handAimX *= (float) Math.exp(-dt * 4f);
            handAimY *= (float) Math.exp(-dt * 4f);
            handDepth *= (float) Math.exp(-dt * 4f);
            viewRoll *= (float) Math.exp(-dt * 4f);
        }
    }

    private void updatePlayerMovement(float dt) {
        if (!alive) return;
        crouching = crouchHeld;
        sprinting = sprintHeld && !adsHeld && !crouching && moveY > 0.2f;
        float targetEye = crouching ? 1.12f : 1.72f;
        eyeHeight = Math3D.lerp(eyeHeight, targetEye, Math3D.clamp(dt * 10f, 0f, 1f));
        float speed = crouching ? 2.0f : (sprinting ? 6.4f : 4.3f);
        float[] fwd = new float[3], right = new float[3];
        Math3D.forward(fwd, yaw, 0f);
        Math3D.right(right, yaw);
        float mx = right[0]*moveX + fwd[0]*moveY;
        float mz = right[2]*moveX + fwd[2]*moveY;
        float ml = (float) Math.sqrt(mx*mx + mz*mz);
        if (ml > 1f) { mx /= ml; mz /= ml; }
        pos[0] += mx * speed * dt;
        pos[2] += mz * speed * dt;
        world.resolveHorizontal(pos, 0.36f, eyeHeight + 0.15f);
        if (jumpPressed && grounded) { velY = 5.4f; grounded = false; sound.play(SoundEngine.FOOTSTEP, 0.35f, 0f, 0.8f); }
        velY -= 15.5f * dt;
        pos[1] += velY * dt;
        if (pos[1] <= eyeHeight) { pos[1] = eyeHeight; velY = 0f; grounded = true; }
        pos[1] = Math3D.clamp(pos[1], eyeHeight, 8f);
    }

    private void updateWeapon(float dt) {
        WeaponDef.Instance w = weapons[currentWeapon];
        boolean handTrigger = settings.handTracking && handTracker != null && handTracker.trigger() > 0.68f;
        boolean fire = alive && !inventoryOpen && (trigger || handTrigger);
        ads = alive && !inventoryOpen && (adsHeld || (settings.handTracking && handTracker != null && handTracker.ads()));
        adsSmooth = Math3D.lerp(adsSmooth, ads ? 1f : 0f, Math3D.clamp(dt * 13f, 0f, 1f));
        if (reloadPressed) w.startReload();
        boolean shot = w.update(dt, fire, ads, time, sound, 0.85f);
        if (shot) fireWeapon(w);
        // Viewmodel sway and recoil decay
        float moveSway = (float) Math.sqrt(moveX*moveX + moveY*moveY);
        w.sway = Math3D.lerp(w.sway, moveSway, Math3D.clamp(dt * 6f, 0f, 1f));
        viewKickPitch *= (float) Math.exp(-dt * 14f);
        viewKickYaw *= (float) Math.exp(-dt * 14f);
        viewmodelX = Math3D.lerp(viewmodelX, handAimX * 0.35f + (float) Math.sin(time*2.1f)*w.sway*0.012f,
                Math3D.clamp(dt * 9f, 0f, 1f));
        viewmodelY = Math3D.lerp(viewmodelY, handAimY * 0.25f - (float) Math.abs(Math.sin(time*4.2f))*w.sway*0.016f,
                Math3D.clamp(dt * 9f, 0f, 1f));
    }

    private void fireWeapon(WeaponDef.Instance w) {
        WeaponDef d = w.def;
        shotsFired++;
        float[] fwd = new float[3], right = new float[3], up = new float[3];
        Math3D.forward(fwd, yaw + viewKickYaw, pitch + viewKickPitch);
        Math3D.right(right, yaw);
        Math3D.cross3(up, right, fwd);
        Math3D.normalize3(up);
        float[] muzzle = new float[] {
            pos[0] + fwd[0]*0.55f + right[0]*0.16f - up[0]*0.12f,
            pos[1] + fwd[1]*0.55f + right[1]*0.16f - up[1]*0.12f,
            pos[2] + fwd[2]*0.55f + right[2]*0.16f - up[2]*0.12f
        };
        effects.muzzleFlash(muzzle, d.muzzleSize, new float[]{1f,0.75f,0.35f});
        if (d.id != WeaponDef.KNIFE) {
            float[] shellRight = new float[]{right[0], 0.3f, right[2]};
            effects.shellCasing(new float[]{pos[0]+right[0]*0.2f, pos[1]-0.08f, pos[2]+right[2]*0.2f}, shellRight, up);
        }
        viewKickPitch += d.recoilPitch * (adsSmooth > 0.5f ? 0.45f : 0.75f);
        viewKickYaw += (rng.next() - 0.5f) * d.recoilYaw;
        if (settings.vrMode) yaw -= viewKickYaw * 0.3f; else pitch += d.recoilPitch * 0.28f;

        if (d.id == WeaponDef.RPG7) {
            rockets.add(new Rocket(muzzle, new float[]{fwd[0]*d.velocity, fwd[1]*d.velocity, fwd[2]*d.velocity}, 0));
            return;
        }
        float spread = Math3D.lerp(d.spreadHip, d.spreadAds, adsSmooth);
        spread *= (1f + w.sway * 0.9f + Math.abs(velY) * 0.02f);
        if (d.id == WeaponDef.M134) spread *= 0.6f + w.spin * 0.6f;
        for (int p = 0; p < d.pellets; p++) {
            float[] dir = new float[] {fwd[0], fwd[1], fwd[2]};
            float a = rng.range(0f, Math3D.TAU), rad = (float) Math.sqrt(rng.next()) * spread;
            dir[0] += (right[0]*(float)Math.cos(a) + up[0]*(float)Math.sin(a)) * rad;
            dir[1] += (right[1]*(float)Math.cos(a) + up[1]*(float)Math.sin(a)) * rad;
            dir[2] += (right[2]*(float)Math.cos(a) + up[2]*(float)Math.sin(a)) * rad;
            if (settings.autoAimAssist) dir = aimAssist(dir);
            Math3D.normalize3(dir);
            fireBullet(muzzle, dir, d, 0, d.pellets > 1 ? d.damage * 0.85f : d.damage);
        }
    }

    private float[] aimAssist(float[] dir) {
        float bestAngle = 0.085f;
        float[] best = null;
        for (Bot b : bots) {
            if (!b.alive || b.team == 0) continue;
            float[] to = new float[]{b.center()[0]-pos[0], b.center()[1]-pos[1], b.center()[2]-pos[2]};
            Math3D.normalize3(to);
            float dot = Math3D.dot3(dir, to);
            if (dot > (float) Math.cos(bestAngle)) { bestAngle = (float) Math.acos(Math3D.clamp(dot,-1,1)); best = to; }
        }
        if (best != null) return new float[]{Math3D.lerp(dir[0],best[0],0.35f),
                Math3D.lerp(dir[1],best[1],0.35f), Math3D.lerp(dir[2],best[2],0.35f)};
        return dir;
    }

    /** Ballistic ray integration with gravity drop, world obstruction and bot hitboxes. */
    private void fireBullet(float[] origin, float[] dir, WeaponDef d, int team, float damage) {
        float[] p = new float[]{origin[0], origin[1], origin[2]};
        float[] v = new float[]{dir[0]*d.velocity, dir[1]*d.velocity, dir[2]*d.velocity};
        float stepDist = Math.min(12f, d.velocity * 0.025f);
        float maxDist = d.range;
        float travelled = 0f;
        float[] start = new float[]{p[0],p[1],p[2]};
        boolean hitSomething = false;
        while (travelled < maxDist) {
            float[] seg = new float[]{v[0],v[1],v[2]};
            float segLen = Math3D.len3(seg);
            if (segLen < 1e-4f) break;
            float tSeg = stepDist / segLen;
            Math3D.scale3(seg, 1f/segLen);
            World.Hit wh = world.raycast(p, seg, stepDist);
            float botT = stepDist + 1f;
            float bestMult = 0f;
            Bot hitBot = null;
            float[] hitPoint = new float[3];
            for (Bot b : bots) {
                if (!b.alive || b.team == team) continue;
                float mult = b.raycastHit(p, seg, stepDist, hitPoint);
                if (mult > 0f) {
                    float[] to = new float[]{hitPoint[0]-p[0],hitPoint[1]-p[1],hitPoint[2]-p[2]};
                    float bt = Math3D.len3(to);
                    if (bt < botT) { botT = bt; bestMult = mult; hitBot = b; }
                }
            }
            if (hitBot != null && (wh == null || botT <= wh.t)) {
                float[] hp = new float[]{p[0]+seg[0]*botT, p[1]+seg[1]*botT, p[2]+seg[2]*botT};
                boolean head = bestMult > 2f;
                float dmg = damage * bestMult * (d.headMult / 2.5f);
                hitBot.damage(dmg, head, this);
                effects.impact(hp, seg, true, false);
                if (team == 0) { shotsHit++; hitMarkerTime = 0.14f; sound.play(SoundEngine.HIT, 0.35f, 0f, head ? 1.35f : 1f); }
                hitSomething = true;
                break;
            }
            if (wh != null) {
                boolean metal = wh.collider.box.max[0] - wh.collider.box.min[0] < 3f
                        && wh.collider.explosive;
                effects.impact(wh.point, seg, false, metal);
                if (wh.collider.explosive) explodeBarrel(wh.collider);
                hitSomething = true;
                break;
            }
            p[0] += v[0]*tSeg; p[1] += v[1]*tSeg; p[2] += v[2]*tSeg;
            v[1] -= 9.81f * d.gravityScale * tSeg;
            travelled += stepDist;
            if (p[1] < 0.02f) {
                p[1] = 0.02f;
                effects.impact(p, seg, false, false);
                hitSomething = true;
                break;
            }
        }
        if (!hitSomething || team != 0 || d.id == WeaponDef.AWP || d.id == WeaponDef.M82) {
            effects.tracer(start, p, d.id == WeaponDef.RPG7 ? 0.03f : 0.009f,
                    team == 0 ? new float[]{1f, 0.82f, 0.42f} : new float[]{1f, 0.38f, 0.24f});
        }
    }

    private void explodeBarrel(World.Collider c) {
        c.destroyed = true;
        float[] center = new float[]{(c.box.min[0]+c.box.max[0])*0.5f, 0.6f, (c.box.min[2]+c.box.max[2])*0.5f};
        explode(center, 6.5f, 150f, 0);
    }

    private void explode(float[] center, float radius, float damage, int ownerTeam) {
        effects.explosion(center, radius);
        sound.play(SoundEngine.EXPLOSION, 0.9f, 0f, 0.9f);
        for (Bot b : bots) {
            if (!b.alive) continue;
            float d = Math3D.dist3(center, b.center());
            if (d < radius) {
                float falloff = 1f - d / radius;
                b.damage(damage * falloff, false, this);
            }
        }
        float dp = Math3D.dist3(center, pos);
        if (dp < radius && alive) damagePlayer(damage * (1f - dp/radius) * 0.55f, center);
        for (World.Collider c : world.colliders) {
            if (c.destroyed || !c.explosive) continue;
            float[] cc = new float[]{(c.box.min[0]+c.box.max[0])*0.5f, 0.5f, (c.box.min[2]+c.box.max[2])*0.5f};
            if (Math3D.dist3(center, cc) < radius * 1.1f) explodeBarrel(c);
        }
    }

    private void updateRockets(float dt) {
        for (int i = rockets.size() - 1; i >= 0; i--) {
            Rocket r = rockets.get(i);
            r.life -= dt;
            float[] d = new float[]{r.vel[0],r.vel[1],r.vel[2]};
            float len = Math3D.len3(d);
            if (len < 0.01f) { rockets.remove(i); continue; }
            float[] dir = new float[]{d[0]/len, d[1]/len, d[2]/len};
            float step = Math.min(len*dt, 2.5f);
            World.Hit wh = world.raycast(r.pos, dir, step);
            Bot hitBot = null;
            float bestT = step + 1f;
            float[] hp = new float[3];
            for (Bot b : bots) {
                if (!b.alive) continue;
                float mult = b.raycastHit(r.pos, dir, step, hp);
                if (mult > 0f) {
                    float bt = Math3D.dist3(r.pos, hp);
                    if (bt < bestT) { bestT = bt; hitBot = b; }
                }
            }
            if (wh != null || hitBot != null) {
                float t = wh != null ? Math.min(wh.t, bestT) : bestT;
                float[] hit = new float[]{r.pos[0]+dir[0]*t, r.pos[1]+dir[1]*t, r.pos[2]+dir[2]*t};
                explode(hit, WeaponDef.ALL[WeaponDef.RPG7].splash, 220f, r.owner);
                rockets.remove(i);
                continue;
            }
            float[] prev = new float[]{r.pos[0],r.pos[1],r.pos[2]};
            r.pos[0] += dir[0]*step; r.pos[1] += dir[1]*step; r.pos[2] += dir[2]*step;
            r.vel[1] -= 9.81f * 2.5f * dt;
            effects.tracer(prev, r.pos, 0.055f, new float[]{1f,0.9f,0.7f});
            effects.muzzleFlash(r.pos, 0.16f, new float[]{1f,0.7f,0.2f});
            if (r.life <= 0f || r.pos[1] < 0.05f) { explode(r.pos, 6f, 220f, r.owner); rockets.remove(i); }
        }
    }

    // ---- BotContext implementation ----
    @Override public World world() { return world; }
    @Override public SoundEngine sound() { return sound; }
    @Override public Effects effects() { return effects; }
    @Override public Settings settings() { return settings; }
    @Override public float[] playerPos() { return pos; }
    @Override public boolean playerAlive() { return alive; }
    @Override public List<Bot> bots() { return bots; }
    @Override public float time() { return time; }
    @Override public Math3D.Rng rng() { return rng; }

    @Override public void damagePlayer(float amount, float[] fromPos) {
        if (!alive || amount <= 0f) return;
        if (dodgeInvuln > 0f) {
            setCombatHint("УКЛОНЕНИЕ · промах");
            return;
        }
        health = Math.max(0f, health - amount);
        regenTimer = 0f;
        damageFlash = Math.min(1f, damageFlash + amount / 35f);
        float[] d = new float[]{fromPos[0]-pos[0], 0f, fromPos[2]-pos[2]};
        Math3D.normalize3(d);
        float[] r = new float[3]; Math3D.right(r, yaw);
        if (ui != null) ui.onPlayerDamaged(amount, Math3D.dot3(d, r));
        if (health <= 0f) {
            alive = false; deaths++; streak = 0; deathTimer = 0f;
            if (ui != null) ui.onPlayerDied();
        }
    }

    @Override public void onBotKilled(Bot bot, boolean headshot) {
        if (bot.team == 0 || !settings.botVsBot) {
            kills++;
            streak++;
            score += headshot ? 150 : 100;
            killFeedText = (headshot ? "★ ХЕДШОТ: " : "УНИЧТОЖЕН: ") +
                    (bot.stationary ? "МИШЕНЬ" : (bot.team == 1 ? "СОЮЗНИК БОТ" : "БОТ")) +
                    "  [" + kills + "]";
            headshotFeed = headshot;
            killFeedTime = 2.6f;
            if (ui != null) ui.onKill(headshot);
        }
    }

    @Override public void botShoot(Bot bot, float[] origin, float[] dir) {
        float dist = Math3D.dist3(origin, pos);
        float vol = Math3D.clamp(0.55f * (1f - dist / 65f), 0.04f, 0.55f);
        sound.play(SoundEngine.RIFLE, vol, 0f, rng.range(0.86f, 1.12f));
        effects.muzzleFlash(origin, 0.09f, new float[]{1f,0.7f,0.3f});
        fireBullet(origin, dir, WeaponDef.ALL[WeaponDef.AK74], bot.team, 8f + settings.difficulty * 2f);
    }

    void dispose() {
        sensorManager.unregisterListener(gyroListener);
        world.dispose();
        weaponModels.dispose();
        botMeshes.dispose();
        sound.release();
    }
}
