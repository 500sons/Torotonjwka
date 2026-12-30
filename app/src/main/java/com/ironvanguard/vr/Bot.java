package com.ironvanguard.vr;

import java.util.ArrayList;
import java.util.List;

/** Articulated humanoid NPCs: stationary targets and tactical AI bots with hitboxes. */
final class Bot {
    static final int STATE_IDLE = 0, STATE_PATROL = 1, STATE_ENGAGE = 2,
            STATE_COVER = 3, STATE_RELOAD = 4, STATE_DEAD = 5;

    final int id;
    final boolean stationary;
    int team; // 0 = hostile red, 1 = hostile blue (for bot-vs-bot firefights)
    final float[] pos = new float[3];
    float yaw, pitch, health = 100f, maxHealth = 100f;
    int state = STATE_PATROL;
    float stateTime, fireCooldown, reloadLeft, hitFlash, deathTime, walkPhase, strafeDir = 1f;
    float alertness, accuracy, reaction;
    int ammo = 30;
    boolean alive = true, visible = true;
    float[] patrolGoal = new float[3];
    float[] aimTarget = new float[3];
    Bot targetBot;

    private static final float[] UNIFORM_RED  = GL.color(0x6e3b32);
    private static final float[] UNIFORM_BLUE = GL.color(0x3b506e);
    private static final float[] VEST        = GL.color(0x2f352e);
    private static final float[] SKIN        = GL.color(0xc49a78);
    private static final float[] HELMET      = GL.color(0x454e3a);
    private static final float[] BOOT        = GL.color(0x1e2122);
    private static final float[] GUN         = GL.color(0x24282b);
    private static final float[] TARGET_WOOD = GL.color(0x8c6844);
    private static final float[] TARGET_BULL = GL.color(0xd9c9a3);
    private static final float[] TARGET_RED  = GL.color(0xb8352a);

    Bot(int id, boolean stationary, int team) {
        this.id = id;
        this.stationary = stationary;
        this.team = team;
        strafeDir = (id % 2 == 0) ? 1f : -1f;
    }

    void spawn(float x, float z, float difficulty, Math3D.Rng rng) {
        pos[0] = x; pos[1] = 0f; pos[2] = z;
        yaw = rng.range(-Math3D.PI, Math3D.PI);
        pitch = 0f;
        maxHealth = stationary ? 100f : 100f + difficulty * 10f;
        health = maxHealth;
        state = stationary ? STATE_IDLE : STATE_PATROL;
        stateTime = 0f; fireCooldown = rng.range(0.4f, 1.5f);
        reloadLeft = 0f; hitFlash = 0f; deathTime = 0f; alive = true; visible = true;
        ammo = 30; alertness = 0f;
        accuracy = Math3D.clamp(0.72f + difficulty * 0.08f, 0.65f, 1.25f);
        reaction = Math3D.clamp(0.45f - difficulty * 0.07f, 0.14f, 0.6f);
        pickPatrolGoal(rng);
    }

    private void pickPatrolGoal(Math3D.Rng rng) {
        float a = rng.range(-Math3D.PI, Math3D.PI);
        float d = rng.range(7f, 22f);
        patrolGoal[0] = Math3D.clamp(pos[0] + (float) Math.cos(a)*d, -World.HALF+4, World.HALF-4);
        patrolGoal[1] = 0f;
        patrolGoal[2] = Math3D.clamp(pos[2] + (float) Math.sin(a)*d, -World.HALF+4, World.HALF-4);
    }

    float[] center() { return new float[] {pos[0], 1.2f, pos[2]}; }
    float[] eye() { return new float[] {pos[0], 1.58f, pos[2]}; }
    float[] headCenter() { return new float[] {pos[0], 1.67f, pos[2]}; }

    /** Raycast against this bot's anatomical hitboxes; returns damage multiplier or 0. */
    float raycastHit(float[] ro, float[] rd, float maxT, float[] outPoint) {
        if (!alive || !visible) return 0f;
        float bestT = maxT + 1f;
        float mult = 0f;
        float t;
        // Head
        t = Math3D.raySphere(ro, rd, headCenter(), 0.175f, maxT);
        if (t >= 0 && t < bestT) { bestT = t; mult = 2.6f; }
        // Torso
        t = Math3D.raySphere(ro, rd, new float[]{pos[0], 1.18f, pos[2]}, 0.30f, maxT);
        if (t >= 0 && t < bestT) { bestT = t; mult = 1.0f; }
        // Pelvis / legs
        t = Math3D.raySphere(ro, rd, new float[]{pos[0], 0.55f, pos[2]}, 0.28f, maxT);
        if (t >= 0 && t < bestT) { bestT = t; mult = 0.72f; }
        // Shoulders / arms (two side spheres)
        float[] r = new float[3]; Math3D.right(r, yaw);
        for (int s = -1; s <= 1; s += 2) {
            float[] arm = new float[]{pos[0] + r[0]*s*0.34f, 1.25f, pos[2] + r[2]*s*0.34f};
            t = Math3D.raySphere(ro, rd, arm, 0.14f, maxT);
            if (t >= 0 && t < bestT) { bestT = t; mult = 0.65f; }
        }
        if (mult == 0f) return 0f;
        outPoint[0] = ro[0] + rd[0]*bestT;
        outPoint[1] = ro[1] + rd[1]*bestT;
        outPoint[2] = ro[2] + rd[2]*bestT;
        return mult;
    }

    void damage(float amount, boolean headshot, BotContext ctx) {
        if (!alive) return;
        health -= amount;
        hitFlash = 0.16f;
        state = STATE_ENGAGE;
        stateTime = 0f;
        if (health <= 0f) {
            health = 0f;
            alive = false;
            state = STATE_DEAD;
            deathTime = 0f;
            ctx.onBotKilled(this, headshot);
        }
    }

    void update(float dt, BotContext ctx) {
        hitFlash = Math.max(0f, hitFlash - dt);
        if (!alive) {
            deathTime += dt;
            if (deathTime > (ctx.settings().stationaryNpcs ? 12f : 6f)) visible = false;
            return;
        }
        stateTime += dt;
        fireCooldown = Math.max(0f, fireCooldown - dt);
        if (reloadLeft > 0f) {
            reloadLeft -= dt;
            if (reloadLeft <= 0f) ammo = 30;
        }

        // Acquire target: player or opposing bot faction
        float[] targetPos = null;
        Bot clos = null;
        float bestScore = 1e9f;
        boolean includePlayer = ctx.playerAlive() && (ctx.settings().botVsBot || team == 0);
        if (includePlayer) {
            float d = Math3D.dist3(pos, ctx.playerPos());
            if (d < 65f && ctx.world().hasLineOfSight(new float[]{pos[0],1.55f,pos[2]},
                    new float[]{ctx.playerPos()[0], ctx.playerPos()[1]+1.45f, ctx.playerPos()[2]})) {
                bestScore = d * (team == 0 ? 0.8f : 1.35f);
                targetPos = ctx.playerPos();
            }
        }
        if (ctx.settings().botVsBot) {
            for (Bot other : ctx.bots()) {
                if (other == this || !other.alive || other.team == team) continue;
                float d = Math3D.dist3(pos, other.pos);
                if (d > 55f) continue;
                if (!ctx.world().hasLineOfSight(new float[]{pos[0],1.55f,pos[2]}, other.eye())) continue;
                if (d < bestScore) { bestScore = d; targetPos = other.pos; clos = other; }
            }
        }
        targetBot = clos;
        if (targetPos != null) {
            alertness = Math.min(1f, alertness + dt / reaction);
            aimTarget[0] = targetPos[0]; aimTarget[1] = targetPos[1] + 1.35f; aimTarget[2] = targetPos[2];
            if (state == STATE_IDLE || state == STATE_PATROL) { state = STATE_ENGAGE; stateTime = 0f; }
        } else {
            alertness = Math.max(0f, alertness - dt * 0.5f);
            if (state == STATE_ENGAGE) { state = stationary ? STATE_IDLE : STATE_PATROL; stateTime = 0f; }
        }

        if (stationary) {
            yaw = Math3D.lerpAngle(yaw, targetYaw(), Math3D.clamp(dt * 3.5f, 0f, 1f));
            pitch = Math3D.lerp(pitch, targetPitch(), Math3D.clamp(dt * 3.5f, 0f, 1f));
            if (targetPos != null && alertness > 0.7f) shoot(dt, ctx, targetPos);
            return;
        }

        if (state == STATE_PATROL) {
            float dx = patrolGoal[0] - pos[0], dz = patrolGoal[2] - pos[2];
            float d = (float) Math.sqrt(dx*dx + dz*dz);
            if (d < 1.5f || stateTime > 12f) { pickPatrolGoal(ctx.rng()); stateTime = 0f; }
            else {
                float speed = 2.1f;
                float nx = dx / d, nz = dz / d;
                pos[0] += nx * speed * dt;
                pos[2] += nz * speed * dt;
                walkPhase += dt * 7.5f;
                yaw = Math3D.lerpAngle(yaw, (float) Math.atan2(-nx, -nz), Math3D.clamp(dt * 4f, 0f, 1f));
            }
            pitch = Math3D.lerp(pitch, 0f, dt * 3f);
        } else if (state == STATE_ENGAGE && targetPos != null) {
            yaw = Math3D.lerpAngle(yaw, targetYaw(), Math3D.clamp(dt * 5f, 0f, 1f));
            pitch = Math3D.lerp(pitch, targetPitch(), Math3D.clamp(dt * 5f, 0f, 1f));
            float dx = targetPos[0] - pos[0], dz = targetPos[2] - pos[2];
            float dist = (float) Math.sqrt(dx*dx + dz*dz);
            float nx = dist > 0.01f ? dx/dist : 0f, nz = dist > 0.01f ? dz/dist : -1f;
            float[] right = new float[] { -nz, 0f, nx };
            // Tactical movement: keep distance, strafe, take cover periodically
            float move = 0f, side = 0f;
            if (dist > 22f) move = 1.6f;
            else if (dist < 7f) move = -1.4f;
            if (stateTime > 2.2f) { strafeDir = -strafeDir; stateTime = 0f; }
            side = strafeDir * 1.35f;
            float vx = nx*move + right[0]*side, vz = nz*move + right[2]*side;
            float vl = (float) Math.sqrt(vx*vx + vz*vz);
            if (vl > 0.01f) {
                float step = Math.min(vl, 2.4f) * dt;
                pos[0] += vx/vl * step; pos[2] += vz/vl * step;
                walkPhase += dt * 7f;
            }
            if (alertness > 0.55f) shoot(dt, ctx, targetPos);
        }
        ctx.world().resolveHorizontal(pos, 0.38f, 1.8f);
    }

    private float targetYaw() {
        float dx = aimTarget[0] - pos[0], dz = aimTarget[2] - pos[2];
        return (float) Math.atan2(-dx, -dz);
    }

    private float targetPitch() {
        float dx = aimTarget[0] - pos[0], dz = aimTarget[2] - pos[2];
        float hd = (float) Math.sqrt(dx*dx + dz*dz);
        return (float) Math.atan2(aimTarget[1] - 1.52f, Math.max(hd, 0.2f));
    }

    private void shoot(float dt, BotContext ctx, float[] targetPos) {
        if (fireCooldown > 0f || reloadLeft > 0f) return;
        if (ammo <= 0) { reloadLeft = 1.9f; return; }
        float[] origin = new float[] {pos[0], 1.48f, pos[2]};
        float[] dir = new float[] {targetPos[0]-origin[0], targetPos[1]+1.3f-origin[1], targetPos[2]-origin[2]};
        Math3D.normalize3(dir);
        float spread = (0.065f / accuracy) * (1f + Math3D.dist3(pos, targetPos) * 0.004f);
        dir[0] += ctx.rng().range(-spread, spread);
        dir[1] += ctx.rng().range(-spread, spread) * 0.8f;
        dir[2] += ctx.rng().range(-spread, spread);
        Math3D.normalize3(dir);
        ammo--;
        fireCooldown = ctx.rng().range(0.16f, 0.34f) / (0.8f + accuracy*0.3f);
        ctx.botShoot(this, origin, dir);
    }

    /** Static meshes shared by all bots (built once). */
    static final class Meshes {
        final GL.Mesh head, torso, upperArm, lowerArm, thigh, shin, rifle, targetStand, targetPlate;
        Meshes() {
            GL.MeshBuilder b = new GL.MeshBuilder();
            // Head + helmet (colored by team via shader tint override? built neutral)
            b.sphere(0, 0, 0, 0.125f, 12, 8, SKIN, 0f, 0f);
            b.sphere(0, 0.045f, 0.01f, 0.145f, 12, 8, HELMET, 0.35f, 0f);
            b.box(0, -0.02f, -0.115f, 0.17f, 0.055f, 0.045f, GL.color(0x1e2629), 0.85f, 0f);
            b.box(0, -0.10f, 0, 0.08f, 0.05f, 0.08f, SKIN, 0f, 0f);
            head = b.build();

            b = new GL.MeshBuilder();
            b.box(0, 0, 0, 0.42f, 0.56f, 0.24f, VEST, 0.15f, 0f);
            b.box(0, 0.05f, -0.13f, 0.36f, 0.42f, 0.04f, GL.color(0x485244), 0.1f, 0f); // chest plate
            b.box(0, -0.28f, 0, 0.40f, 0.10f, 0.24f, BOOT, 0.2f, 0f); // belt
            b.box(0, 0.12f, 0.16f, 0.30f, 0.36f, 0.12f, VEST, 0.1f, 0f); // backpack
            for (int i = -1; i <= 1; i++) b.box(i*0.11f, 0.02f, -0.155f, 0.08f, 0.15f, 0.04f, GL.color(0x3d4639), 0.1f, 0f);
            torso = b.build();

            b = new GL.MeshBuilder();
            b.cylinder(0, -0.14f, 0, 0.065f, 0.075f, 0.30f, 8, 'Y', VEST, 0.1f, 0f);
            b.sphere(0, 0.01f, 0, 0.075f, 8, 6, VEST, 0.1f, 0f);
            upperArm = b.build();

            b = new GL.MeshBuilder();
            b.cylinder(0, -0.13f, 0, 0.052f, 0.060f, 0.28f, 8, 'Y', SKIN, 0f, 0f);
            b.box(0, -0.28f, 0, 0.075f, 0.08f, 0.075f, BOOT, 0.1f, 0f);
            lowerArm = b.build();

            b = new GL.MeshBuilder();
            b.cylinder(0, -0.21f, 0, 0.085f, 0.105f, 0.44f, 8, 'Y', VEST, 0.1f, 0f);
            thigh = b.build();

            b = new GL.MeshBuilder();
            b.cylinder(0, -0.19f, 0, 0.072f, 0.085f, 0.40f, 8, 'Y', VEST, 0.1f, 0f);
            b.box(0, -0.41f, -0.04f, 0.12f, 0.10f, 0.24f, BOOT, 0.15f, 0f);
            shin = b.build();

            b = new GL.MeshBuilder();
            b.box(0, 0, -0.22f, 0.055f, 0.075f, 0.44f, GUN, 0.7f, 0f);
            b.cylinder(0, 0.01f, -0.62f, 0.014f, 0.014f, 0.32f, 8, 'Z', GUN, 0.85f, 0f);
            b.box(0, -0.09f, -0.10f, 0.04f, 0.11f, 0.04f, GUN, 0.3f, 0f);
            b.box(0, -0.07f, -0.26f, 0.045f, 0.16f, 0.07f, GUN, 0.4f, 0f);
            b.box(0, 0.06f, -0.05f, 0.03f, 0.04f, 0.12f, GUN, 0.7f, 0f);
            rifle = b.build();

            b = new GL.MeshBuilder();
            b.box(0, 0.5f, 0, 0.12f, 1.0f, 0.12f, TARGET_WOOD, 0f, 0f);
            b.box(0, 0.03f, 0, 0.65f, 0.06f, 0.45f, TARGET_WOOD, 0f, 0f);
            targetStand = b.build();

            b = new GL.MeshBuilder();
            b.box(0, 0, 0, 0.55f, 0.85f, 0.05f, TARGET_BULL, 0f, 0f);
            b.cylinder(0, 0, -0.03f, 0.17f, 0.17f, 0.015f, 14, 'Z', TARGET_RED, 0f, 0f);
            b.cylinder(0, 0, -0.04f, 0.08f, 0.08f, 0.015f, 12, 'Z', TARGET_BULL, 0f, 0f);
            targetPlate = b.build();
        }
        void dispose() {
            head.dispose(); torso.dispose(); upperArm.dispose(); lowerArm.dispose();
            thigh.dispose(); shin.dispose(); rifle.dispose(); targetStand.dispose(); targetPlate.dispose();
        }
    }
}

/** Callback interface between bots and the main game simulation. */
interface BotContext {
    World world();
    SoundEngine sound();
    Effects effects();
    Settings settings();
    float[] playerPos();
    boolean playerAlive();
    void damagePlayer(float amount, float[] fromPos);
    void onBotKilled(Bot bot, boolean headshot);
    void botShoot(Bot bot, float[] origin, float[] dir);
    List<Bot> bots();
    float time();
    Math3D.Rng rng();
}
