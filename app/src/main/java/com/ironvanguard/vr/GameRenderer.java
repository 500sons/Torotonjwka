package com.ironvanguard.vr;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.opengl.GLES30;
import android.opengl.GLSurfaceView;
import android.opengl.GLUtils;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/** OpenGL ES 3.0 renderer: shadows, PBR-style lighting, stereo Cardboard VR, HUD. */
final class GameRenderer implements GLSurfaceView.Renderer {
    private final GameEngine engine;
    private int sceneProg, shadowProg, skyProg, postProg, spriteProg;
    private int[] sceneU, shadowU, skyU, postU;
    private GL.Mesh quadMesh, handMesh;
    private Textures textures;
    private SpriteBatch batch;
    private GL.Framebuffer shadowFbo, eyeLeft, eyeRight;
    private final Bitmap hudBitmap = Bitmap.createBitmap(640, 360, Bitmap.Config.ARGB_8888);
    private final Canvas hudCanvas = new Canvas(hudBitmap);
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int hudTex;
    private int width = 1, height = 1, eyeW = 1, eyeH = 1;
    private float lastFrame = 0f;
    private float ownBob = 0f;
    private final float[] sunDir = Math3D.v3(0.42f, 0.72f, 0.55f);
    private static final float[] WHITE = new float[]{1,1,1};

    GameRenderer(GameEngine engine) { this.engine = engine; }

    @Override public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST);
        GLES30.glDepthFunc(GLES30.GL_LEQUAL);
        GLES30.glEnable(GLES30.GL_CULL_FACE);
        GLES30.glCullFace(GLES30.GL_BACK);
        GLES30.glClearColor(0.06f, 0.08f, 0.10f, 1f);

        sceneProg = GL.program(Shaders.SCENE_VERT, Shaders.SCENE_FRAG);
        shadowProg = GL.program(Shaders.SHADOW_VERT, Shaders.SHADOW_FRAG);
        skyProg = GL.program(Shaders.SKY_VERT, Shaders.SKY_FRAG);
        postProg = GL.program(Shaders.POST_VERT, Shaders.POST_FRAG);
        spriteProg = GL.program(Shaders.SPRITE_VERT, Shaders.SPRITE_FRAG);

        sceneU = new int[] {
            GL.uniform(sceneProg, "uModel"), GL.uniform(sceneProg, "uViewProj"),
            GL.uniform(sceneProg, "uLightVP"), GL.uniform(sceneProg, "uTex"),
            GL.uniform(sceneProg, "uShadow"), GL.uniform(sceneProg, "uUseTex"),
            GL.uniform(sceneProg, "uUVScale"), GL.uniform(sceneProg, "uTint"),
            GL.uniform(sceneProg, "uCamPos"), GL.uniform(sceneProg, "uSunDir"),
            GL.uniform(sceneProg, "uFogColor"), GL.uniform(sceneProg, "uFogDensity"),
            GL.uniform(sceneProg, "uShadowStrength"), GL.uniform(sceneProg, "uEmissive"),
            GL.uniform(sceneProg, "uFlashPos"), GL.uniform(sceneProg, "uFlashColor"),
            GL.uniform(sceneProg, "uTime")
        };
        shadowU = new int[] { GL.uniform(shadowProg, "uLightVP"), GL.uniform(shadowProg, "uModel") };
        skyU = new int[] { GL.uniform(skyProg, "uInvVP"), GL.uniform(skyProg, "uSunDir"), GL.uniform(skyProg, "uTime") };
        postU = new int[] { GL.uniform(postProg, "uEye"), GL.uniform(postProg, "uEyeSide"), GL.uniform(postProg, "uDistort") };

        textures = new Textures();
        batch = new SpriteBatch();
        batch.init(spriteProg);
        GL.MeshBuilder qb = new GL.MeshBuilder();
        qb.quad(new float[]{-1,-1,0}, new float[]{1,-1,0}, new float[]{1,1,0}, new float[]{-1,1,0},
                new float[]{0,0,1}, 0,0,1,1, WHITE, 0f, 0f);
        quadMesh = qb.build();
        handMesh = buildHandMesh();
        hudTex = GL.texture(640, 360, null, false, true);
        shadowFbo = new GL.Framebuffer(1024, 1024, false, true);
    }

    @Override public void onSurfaceChanged(GL10 gl, int w, int h) {
        width = Math.max(2, w); height = Math.max(2, h);
        recreateEyeTargets();
    }

    private void recreateEyeTargets() {
        if (eyeLeft != null) {
            GLES30.glDeleteFramebuffers(2, new int[]{eyeLeft.fbo, eyeRight.fbo}, 0);
            GLES30.glDeleteTextures(2, new int[]{eyeLeft.colorTex, eyeRight.colorTex}, 0);
            GLES30.glDeleteTextures(2, new int[]{eyeLeft.depthTex, eyeRight.depthTex}, 0);
            eyeLeft = null; eyeRight = null;
        }
        int scale = engine.settings.quality == 0 ? 2 : (engine.settings.quality == 1 ? 1 : 1);
        // Higher quality renders eye targets closer to native resolution
        float resScale = engine.settings.quality == 2 ? 1.0f : (engine.settings.quality == 1 ? 0.82f : 0.62f);
        scale = Math.max(2, scale);
        eyeW = Math.max(128, (int) ((width * 0.5f) * resScale));
        eyeH = Math.max(128, (int) (height * resScale));
        if (engine.settings.vrMode) {
            eyeLeft = new GL.Framebuffer(eyeW, eyeH, true, true);
            eyeRight = new GL.Framebuffer(eyeW, eyeH, true, true);
        }
    }

    @Override public void onDrawFrame(GL10 gl) {
        float now = (float) (System.nanoTime() * 1e-9);
        float dt = lastFrame <= 0f ? 0.016f : Math.min(0.06f, now - lastFrame);
        lastFrame = now;
        engine.update(dt);
        float moveAmt = Math.min(1f, (float) Math.sqrt(engine.moveX * engine.moveX + engine.moveY * engine.moveY));
        if (engine.running && !engine.paused) ownBob += dt * (3.2f + 6.4f * moveAmt) * (moveAmt > 0.06f ? 1f : 0.25f);
        drawHudCanvas();
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0);
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, hudTex);
        GLUtils.texSubImage2D(GLES30.GL_TEXTURE_2D, 0, 0, 0, hudBitmap);

        boolean vr = engine.settings.vrMode;
        if (vr && (eyeLeft == null || eyeRight == null)) recreateEyeTargets();

        float[] lightVP = lightMatrix();
        if (engine.settings.shadows && engine.settings.quality > 0) renderShadow(lightVP);

        float shakeX = (float) Math.sin(engine.time * 57f) * engine.effects.shake * 0.012f;
        float shakeY = (float) Math.cos(engine.time * 43f) * engine.effects.shake * 0.012f;
        float camYaw = engine.yaw + engine.viewmodelX * 0.06f + shakeX;
        float camPitch = engine.pitch + engine.viewmodelY * 0.05f + shakeY;
        float[] right = new float[3];
        Math3D.right(right, camYaw);
        float eyeOffset = vr ? engine.settings.ipdMm * 0.0005f : 0f;

        if (vr) {
            renderEye(-1, eyeLeft, lightVP, camYaw, camPitch, -eyeOffset, right);
            renderEye(1, eyeRight, lightVP, camYaw, camPitch, eyeOffset, right);
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0);
            GLES30.glViewport(0, 0, width, height);
            GLES30.glDisable(GLES30.GL_DEPTH_TEST);
            GLES30.glDisable(GLES30.GL_CULL_FACE);
            disableExtraAttribs();
            GLES30.glUseProgram(postProg);
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0);
            GLES30.glUniform1i(postU[0], 0);
            GLES30.glUniform1f(postU[2], engine.settings.distortion);
            GLES30.glEnable(GLES30.GL_SCISSOR_TEST);
            bindQuadAttribs(postProg);
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, eyeLeft.colorTex);
            GLES30.glUniform1f(postU[1], -1f);
            GLES30.glScissor(0, 0, width / 2, height);
            GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4);
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, eyeRight.colorTex);
            GLES30.glUniform1f(postU[1], 1f);
            GLES30.glScissor(width / 2, 0, width - width / 2, height);
            GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4);
            GLES30.glDisable(GLES30.GL_SCISSOR_TEST);
            GLES30.glEnable(GLES30.GL_DEPTH_TEST);
        } else {
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0);
            GLES30.glViewport(0, 0, width, height);
            renderEye(0, null, lightVP, camYaw, camPitch, 0f, right);
        }
    }

    private float[] lightMatrix() {
        float[] c = Math3D.v3(engine.pos[0], 0f, engine.pos[2]);
        float[] eye = new float[]{c[0] + sunDir[0]*55f, c[1] + sunDir[1]*55f, c[2] + sunDir[2]*55f};
        float[] view = Math3D.view(eye, (float) Math.atan2(sunDir[0], sunDir[2]),
                -(float) Math.asin(Math3D.clamp(sunDir[1], -1f, 1f)), 0f);
        float[] proj = Math3D.ortho(-48f, 48f, -48f, 48f, 1f, 140f);
        return Math3D.mul(proj, view);
    }

    private void renderShadow(float[] lightVP) {
        shadowFbo.bind();
        GLES30.glClear(GLES30.GL_DEPTH_BUFFER_BIT);
        GLES30.glUseProgram(shadowProg);
        GLES30.glUniformMatrix4fv(shadowU[0], 1, false, lightVP, 0);
        GLES30.glEnable(GLES30.GL_DEPTH_TEST);
        GLES30.glDepthMask(true);
        GLES30.glEnable(GLES30.GL_CULL_FACE);
        GLES30.glCullFace(GLES30.GL_BACK);
        bindShadowMesh(engine.world.staticMesh, shadowProg, lightVP);
        for (Bot b : engine.bots) {
            if (!b.visible) continue;
            float[] base = botBase(b);
            bindShadowMesh(engine.botMeshes.torso, shadowProg, lightVP,
                    Math3D.mul(base, Math3D.translation(0, 1.18f, 0)));
            bindShadowMesh(engine.botMeshes.head, shadowProg, lightVP,
                    Math3D.mul(base, Math3D.translation(0, 1.62f, 0)));
        }
    }

    private void bindShadowMesh(GL.Mesh mesh, int prog, float[] lightVP) {
        bindShadowMesh(mesh, prog, lightVP, Math3D.identity());
    }

    private void bindShadowMesh(GL.Mesh mesh, int prog, float[] lightVP, float[] model) {
        GLES30.glUniformMatrix4fv(shadowU[1], 1, false, model, 0);
        int pos = GL.attrib(prog, "aPos");
        mesh.bind(pos, -1, -1, -1, -1);
        mesh.draw();
    }

    private void renderEye(int side, GL.Framebuffer target, float[] lightVP,
                           float yaw, float pitch, float eyeOffset, float[] right) {
        if (target != null) target.bind();
        else { GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0); GLES30.glViewport(0, 0, width, height); }
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT | GLES30.GL_DEPTH_BUFFER_BIT);
        float aspect = target != null ? (eyeW / (float) eyeH) : (width / (float) height);
        float fov = engine.settings.fov * (float) Math.PI / 180f;
        float[] proj = Math3D.perspective(fov - (engine.adsSmooth * 0.22f), aspect, 0.04f, 260f);
        float[] eye = new float[] {
            engine.pos[0] + right[0]*eyeOffset,
            engine.pos[1],
            engine.pos[2] + right[2]*eyeOffset
        };
        float[] view = Math3D.view(eye, yaw, pitch, engine.viewRoll + engine.dodgeLean);
        float[] vp = Math3D.mul(proj, view);
        float[] invVP = Math3D.invert(vp);

        // Sky
        GLES30.glDisable(GLES30.GL_DEPTH_TEST);
        GLES30.glDisable(GLES30.GL_CULL_FACE);
        disableExtraAttribs();
        GLES30.glUseProgram(skyProg);
        GLES30.glUniformMatrix4fv(skyU[0], 1, false, invVP, 0);
        GLES30.glUniform3fv(skyU[1], 1, sunDir, 0);
        GLES30.glUniform1f(skyU[2], engine.time);
        bindQuadAttribs(skyProg);
        quadMesh.draw();
        GLES30.glEnable(GLES30.GL_DEPTH_TEST);
        GLES30.glEnable(GLES30.GL_CULL_FACE);

        // Scene
        GLES30.glUseProgram(sceneProg);
        GLES30.glUniformMatrix4fv(sceneU[1], 1, false, vp, 0);
        GLES30.glUniformMatrix4fv(sceneU[2], 1, false, lightVP, 0);
        GLES30.glUniform3fv(sceneU[8], 1, eye, 0);
        GLES30.glUniform3fv(sceneU[9], 1, sunDir, 0);
        GLES30.glUniform3f(sceneU[10], 0.72f, 0.75f, 0.77f);
        GLES30.glUniform1f(sceneU[11], 0.0055f);
        GLES30.glUniform1f(sceneU[12], engine.settings.shadows ? 0.85f : 0f);
        GLES30.glUniform3fv(sceneU[14], 1, engine.effects.flashPos, 0);
        GLES30.glUniform3fv(sceneU[15], 1, engine.effects.flashColor, 0);
        GLES30.glUniform1f(sceneU[16], engine.time);
        Textures.bindUnit(0, textures.get(Textures.WHITE));
        Textures.bindUnit(1, engine.settings.shadows ? shadowFbo.depthTex : textures.get(Textures.WHITE));
        GLES30.glUniform1i(sceneU[3], 0);
        GLES30.glUniform1i(sceneU[4], 1);
        GLES30.glUniform1f(sceneU[13], 0f);

        GLES30.glUniformMatrix4fv(sceneU[0], 1, false, Math3D.identity(), 0);
        GLES30.glUniform3fv(sceneU[7], 1, WHITE, 0);
        GLES30.glUniform1f(sceneU[5], 1f);
        GLES30.glUniform2f(sceneU[6], 20f, 20f);
        Textures.bindUnit(0, textures.get(Textures.SAND));
        bindSceneMesh(engine.world.groundMesh);
        GLES30.glUniform2f(sceneU[6], 12f, 12f);
        Textures.bindUnit(0, textures.get(Textures.CONCRETE));
        bindSceneMesh(engine.world.padMesh);
        GLES30.glUniform1f(sceneU[5], 0f);
        Textures.bindUnit(0, textures.get(Textures.WHITE));
        bindSceneMesh(engine.world.staticMesh);

        for (Bot bot : engine.bots) if (bot.visible) drawBot(bot);

        // First-person weapon + hands (clear depth so they never clip into walls)
        GLES30.glClear(GLES30.GL_DEPTH_BUFFER_BIT);
        float[] vmProj = Math3D.perspective(68f * (float) Math.PI / 180f, aspect, 0.01f, 10f);
        float[] vmVP = Math3D.mul(vmProj, Math3D.translation(-eyeOffset, 0f, 0f));
        float[] camRight = new float[] {1,0,0};
        float[] camUp = new float[] {0,1,0};
        drawOwnBody(vp, eye, yaw);
        drawViewmodel(vmVP);
        engine.effects.render(batch, camRight, camUp, textures, vp);
        drawHudQuad(vmVP);
    }

    private void drawBot(Bot bot) {
        float[] tint = bot.team == 1 ? new float[]{0.78f,0.88f,1f}
                : (bot.stationary ? new float[]{1f,0.96f,0.82f} : new float[]{1f,0.82f,0.78f});
        if (bot.hitFlash > 0f) {
            float k = bot.hitFlash / 0.16f;
            tint[0] = Math3D.lerp(tint[0], 1.8f, k);
            tint[1] = Math3D.lerp(tint[1], 1.6f, k);
            tint[2] = Math3D.lerp(tint[2], 1.6f, k);
        }
        GLES30.glUniform3fv(sceneU[7], 1, tint, 0);
        GLES30.glUniform1f(sceneU[5], 0f);
        float[] base = botBase(bot);
        float walk = bot.alive ? (float) Math.sin(bot.walkPhase) : 0f;
        float moving = bot.alive && (bot.state == Bot.STATE_PATROL || bot.state == Bot.STATE_ENGAGE) ? 1f : 0f;
        float swing = walk * 0.48f * moving;
        float aim = (bot.alertness > 0.2f || bot.stationary) ? 1f : 0.15f;

        // Torso + head
        drawPart(engine.botMeshes.torso, Math3D.mul(base, Math3D.translation(0, 1.18f, 0)));
        float[] headLocal = Math3D.mul(Math3D.translation(0, 1.62f, 0), Math3D.rotX(bot.pitch * 0.7f));
        drawPart(engine.botMeshes.head, Math3D.mul(base, headLocal));

        // Legs
        for (int s = -1; s <= 1; s += 2) {
            float[] hip = Math3D.mul(Math3D.translation(s*0.13f, 0.88f, 0), Math3D.rotX(swing*s));
            drawPart(engine.botMeshes.thigh, Math3D.mul(base, hip));
            float[] kneeWorld = Math3D.mul(base, Math3D.mul(Math3D.translation(s*0.13f, 0.88f, 0),
                    Math3D.mul(Math3D.rotX(swing*s), Math3D.translation(0, -0.44f, 0))));
            drawPart(engine.botMeshes.shin, kneeWorld);
        }
        // Arms holding rifle forward
        for (int s = -1; s <= 1; s += 2) {
            float ax = s * 0.27f;
            float armPitch = Math3D.lerp(swing*s*0.5f, -1.15f + bot.pitch*0.6f, aim);
            float[] upper = Math3D.mul(base, Math3D.mul(Math3D.translation(ax, 1.40f, 0), Math3D.rotX(armPitch)));
            drawPart(engine.botMeshes.upperArm, upper);
            float[] lower = Math3D.mul(base, Math3D.mul(Math3D.translation(ax, 1.40f, 0),
                    Math3D.mul(Math3D.rotX(armPitch - 0.45f), Math3D.translation(0, -0.30f, 0))));
            drawPart(engine.botMeshes.lowerArm, lower);
        }
        // Rifle
        float[] gun = Math3D.mul(base, Math3D.mul(Math3D.translation(0.10f, 1.32f - bot.pitch*0.2f, -0.25f),
                Math3D.rotX(bot.pitch)));
        drawPart(engine.botMeshes.rifle, gun);
        if (bot.stationary && bot.alive) {
            float[] stand = Math3D.mul(base, Math3D.translation(0, 0, -0.45f));
            drawPart(engine.botMeshes.targetStand, stand);
            drawPart(engine.botMeshes.targetPlate, Math3D.mul(stand, Math3D.translation(0, 1.18f, -0.04f)));
        }
    }

    /** Visible player body: torso, legs and arms anchored under the camera (VR + first person). */
    private void drawOwnBody(float[] vp, float[] eye, float yaw) {
        if (!engine.settings.ownBody || !engine.running || !engine.alive) return;
        GLES30.glUniformMatrix4fv(sceneU[1], 1, false, vp, 0);
        GLES30.glUniform1f(sceneU[5], 0f);
        GLES30.glUniform1f(sceneU[12], 0f);
        GLES30.glUniform1f(sceneU[13], 0f);
        GLES30.glUniform3f(sceneU[15], 0f, 0f, 0f);

        float groundY = eye[1] - engine.eyeHeight;
        float moveAmt = Math.min(1f, (float) Math.sqrt(engine.moveX * engine.moveX + engine.moveY * engine.moveY));
        float swing = (float) Math.sin(ownBob) * 0.40f * moveAmt * (engine.grounded ? 1f : 0.2f);
        float bob = (float) Math.abs(Math.sin(ownBob)) * 0.03f * moveAmt;
        float crouchDrop = engine.crouching ? 0.12f : 0f;

        float[] base = Math3D.mul(
                Math3D.mul(Math3D.translation(engine.pos[0], groundY, engine.pos[2]), Math3D.rotY(yaw)),
                Math3D.translation(0f, bob - crouchDrop, 0f));

        // Dark tactical uniform
        GLES30.glUniform3f(sceneU[7], 0.30f, 0.36f, 0.32f);
        drawPart(engine.botMeshes.torso, Math3D.mul(base, Math3D.mul(Math3D.translation(0f, 1.16f, 0f),
                Math3D.scaling(0.94f, 1.02f, 0.9f))));
        // Belt / vest strap accent
        GLES30.glUniform3f(sceneU[7], 0.16f, 0.18f, 0.16f);
        drawPart(engine.botMeshes.torso, Math3D.mul(base, Math3D.mul(Math3D.translation(0f, 0.96f, 0f),
                Math3D.scaling(0.98f, 0.22f, 0.94f))));

        // Legs with walk cycle
        GLES30.glUniform3f(sceneU[7], 0.26f, 0.30f, 0.27f);
        for (int s = -1; s <= 1; s += 2) {
            float[] hip = Math3D.mul(base, Math3D.mul(Math3D.translation(s * 0.14f, 0.90f, 0f),
                    Math3D.rotX(swing * s)));
            drawPart(engine.botMeshes.thigh, hip);
            float bend = Math.max(0f, -swing * s) * 0.9f;
            float[] kneeWorld = Math3D.mul(base, Math3D.mul(Math3D.translation(s * 0.14f, 0.90f, 0f),
                    Math3D.mul(Math3D.rotX(swing * s), Math3D.translation(0f, -0.44f, 0f))));
            drawPart(engine.botMeshes.shin, Math3D.mul(kneeWorld, Math3D.rotX(bend)));
            float[] boot = Math3D.mul(kneeWorld, Math3D.mul(Math3D.rotX(bend), Math3D.mul(
                    Math3D.translation(0f, -0.42f, 0.03f), Math3D.scaling(1.1f, 0.5f, 2.1f))));
            GLES30.glUniform3f(sceneU[7], 0.12f, 0.13f, 0.12f);
            drawPart(engine.botMeshes.thigh, boot);
            GLES30.glUniform3f(sceneU[7], 0.26f, 0.30f, 0.27f);
        }

        // Arms reaching forward to the weapon, swaying with the aim
        float pitchAim = Math3D.clamp(engine.pitch, -0.9f, 0.9f);
        for (int s = -1; s <= 1; s += 2) {
            float ax = s * 0.24f;
            float reach = s > 0 ? -1.30f : -1.05f;
            float[] upper = Math3D.mul(base, Math3D.mul(Math3D.translation(ax, 1.40f, 0f),
                    Math3D.rotX(reach + pitchAim * 0.8f + engine.viewmodelY * 0.35f)));
            drawPart(engine.botMeshes.upperArm, Math3D.mul(upper, Math3D.scaling(1f, 1.05f, 1f)));
            float[] lower = Math3D.mul(base, Math3D.mul(Math3D.translation(ax, 1.40f, 0f),
                    Math3D.mul(Math3D.rotX(reach - 0.35f + pitchAim * 0.8f),
                            Math3D.translation(s * 0.05f, -0.30f, 0f))));
            drawPart(engine.botMeshes.lowerArm, lower);
            // Gloved hands at the end of the forearms
            GLES30.glUniform3f(sceneU[7], 0.68f, 0.70f, 0.62f);
            float[] hand = Math3D.mul(lower, Math3D.mul(Math3D.translation(0f, -0.30f, 0f),
                    Math3D.scaling(0.9f, 0.9f, 0.9f)));
            drawPart(handMesh, hand);
            GLES30.glUniform3f(sceneU[7], 0.28f, 0.33f, 0.30f);
        }
        // Shoulder pads keep the silhouette readable in stereo
        GLES30.glUniform3f(sceneU[7], 0.20f, 0.24f, 0.21f);
        for (int s = -1; s <= 1; s += 2) {
            drawPart(engine.botMeshes.upperArm, Math3D.mul(base, Math3D.mul(
                    Math3D.translation(s * 0.27f, 1.44f, 0f), Math3D.scaling(1.25f, 0.55f, 1.2f))));
        }
        GLES30.glUniform3fv(sceneU[7], 1, WHITE, 0);
    }

    private float[] botBase(Bot bot) {
        float y = bot.pos[1];
        float fall = bot.alive ? 0f : Math.min(1f, bot.deathTime * 2.5f) * 1.48f;
        if (!bot.alive) y = 0.28f;
        return Math3D.mul(Math3D.mul(Math3D.translation(bot.pos[0], y, bot.pos[2]), Math3D.rotY(bot.yaw)),
                Math3D.rotX(fall));
    }

    private void drawPart(GL.Mesh mesh, float[] model) {
        GLES30.glUniformMatrix4fv(sceneU[0], 1, false, model, 0);
        mesh.bind(GL.attrib(sceneProg, "aPos"), GL.attrib(sceneProg, "aNorm"),
                GL.attrib(sceneProg, "aUV"), GL.attrib(sceneProg, "aColor"), GL.attrib(sceneProg, "aMat"));
        mesh.draw();
    }

    private void bindSceneMesh(GL.Mesh mesh) {
        drawPart(mesh, Math3D.identity());
    }

    private void drawViewmodel(float[] vmVP) {
        WeaponDef.Instance w = engine.weapons[engine.currentWeapon];
        float ads = engine.adsSmooth;
        float reloadDip = w.reloadLeft > 0f
                ? (float) Math.sin(Math3D.clamp(1f - w.reloadLeft / w.def.reloadSec, 0f, 1f) * Math3D.PI) : 0f;
        float swayT = engine.time;
        float bx = Math3D.lerp(0.20f, 0.0f, ads) + engine.viewmodelX - reloadDip * 0.08f;
        float by = Math3D.lerp(-0.22f, -0.105f, ads) + engine.viewmodelY - reloadDip * 0.24f
                + (float) Math.sin(swayT * 9f) * w.sway * 0.006f;
        float bz = Math3D.lerp(-0.56f, -0.42f, ads) + w.kickPitch * 1.4f;

        // Hand tracking overrides weapon position when hands are detected
        boolean handActive = engine.settings.handTracking && engine.handTracker != null
                && engine.handTracker.trackingActive;
        if (handActive) {
            float conf = Math.max(engine.handTracker.leftConfidence, engine.handTracker.rightConfidence);
            bx = Math3D.lerp(bx, engine.handTracker.rightPos[0] * 0.22f, conf * 0.75f);
            by = Math3D.lerp(by, engine.handTracker.rightPos[1] * 0.16f - 0.14f, conf * 0.75f);
            bz += engine.handDepth * 0.07f;
        }

        GLES30.glUniformMatrix4fv(sceneU[1], 1, false, vmVP, 0);
        GLES30.glUniform3fv(sceneU[7], 1, WHITE, 0);
        GLES30.glUniform1f(sceneU[5], 0f);
        GLES30.glUniform1f(sceneU[13], 0f);
        GLES30.glUniform1f(sceneU[12], 0f);
        GLES30.glUniform3f(sceneU[15], 0f, 0f, 0f);

        float scale = engine.currentWeapon == WeaponDef.M82 || engine.currentWeapon == WeaponDef.AWP ? 0.68f : 0.72f;
        float[] model = Math3D.mul(Math3D.translation(bx, by, bz),
                Math3D.mul(Math3D.rotY(-engine.viewKickYaw * 1.5f + engine.viewmodelX * 0.25f),
                        Math3D.mul(Math3D.rotZ(engine.viewRoll + reloadDip * 0.65f),
                                Math3D.mul(Math3D.rotX(w.kickPitch * 1.6f - reloadDip * 0.45f),
                                        Math3D.scaling(scale, scale, scale)))));
        drawPart(engine.weaponModels.models[engine.currentWeapon], model);
        if (engine.currentWeapon == WeaponDef.M134) {
            float[] spin = Math3D.mul(model, Math3D.mul(Math3D.translation(0, 0, 0), Math3D.rotZ(engine.time * (4f + w.spin * 38f))));
            drawPart(engine.weaponModels.minigunBarrels, spin);
        }
        // Gloved hands gripping the weapon
        float[] leftHand = Math3D.mul(model, Math3D.mul(Math3D.translation(-0.055f, -0.07f, -0.28f), Math3D.scaling(1.4f,1.4f,1.4f)));
        float[] rightHand = Math3D.mul(model, Math3D.mul(Math3D.translation(0.01f, -0.09f, 0.05f), Math3D.scaling(1.5f,1.5f,1.5f)));
        GLES30.glUniform3f(sceneU[7], 0.72f, 0.74f, 0.66f);
        drawPart(handMesh, leftHand);
        drawPart(handMesh, rightHand);
    }

    private static GL.Mesh buildHandMesh() {
        GL.MeshBuilder b = new GL.MeshBuilder();
        float[] glove = GL.color(0x3d423a);
        float[] skin = GL.color(0xc39b7a);
        b.box(0, 0, 0, 0.085f, 0.095f, 0.035f, glove, 0.1f, 0f);
        b.box(0, 0.055f, 0.025f, 0.08f, 0.04f, 0.05f, skin, 0f, 0f);
        for (int i = -2; i <= 2; i++) {
            b.push();
            b.translate(i * 0.018f, 0.06f, -0.02f);
            b.rotateX(-0.85f);
            b.cylinder(0, 0.025f, 0, 0.009f, 0.010f, 0.055f, 6, 'Y', skin, 0f, 0f);
            b.pop();
        }
        return b.build();
    }

    private void drawHudQuad(float[] vmVP) {
        float sc = 0.16f;
        float[] p0 = new float[]{-sc, -sc*0.5625f, -0.38f + engine.handAimX*0.05f};
        float[] p1 = new float[]{ sc, -sc*0.5625f, -0.38f + engine.handAimX*0.05f};
        float[] p2 = new float[]{ sc,  sc*0.5625f, -0.38f + engine.handAimY*0.05f};
        float[] p3 = new float[]{-sc,  sc*0.5625f, -0.38f + engine.handAimY*0.05f};
        batch.begin();
        batch.quad(p0, p1, p2, p3, new float[]{1,1,1,1});
        batch.flush(vmVP, hudTex, false, 0.92f);
    }

    private static void disableExtraAttribs() {
        GLES30.glDisableVertexAttribArray(3);
        GLES30.glDisableVertexAttribArray(4);
    }

    private void bindQuadAttribs(int prog) {
        disableExtraAttribs();
        int pos = GL.attrib(prog, "aPos");
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, quadMesh.vbo);
        GLES30.glEnableVertexAttribArray(pos);
        GLES30.glVertexAttribPointer(pos, 2, GLES30.GL_FLOAT, false, GL.STRIDE * 4, 0);
    }

    /** Draws the crisp tactical HUD onto a texture visible in both VR eyes. */
    private void drawHudCanvas() {
        hudCanvas.drawColor(Color.TRANSPARENT);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(Color.WHITE);
        float cx = 320f + engine.handAimX * 34f;
        float cy = 180f + engine.handAimY * 26f;
        WeaponDef.Instance w = engine.weapons[engine.currentWeapon];
        float spread = 8f + w.def.spreadHip * 240f + w.kickPitch * 600f + w.sway * 9f;
        if (engine.ads) spread *= 0.45f;
        p.setStrokeWidth(2.2f);
        p.setColor(engine.ads ? Color.parseColor("#FFD280") : Color.parseColor("#E8F0F4"));
        hudCanvas.drawLine(cx - spread - 12, cy, cx - spread, cy, p);
        hudCanvas.drawLine(cx + spread, cy, cx + spread + 12, cy, p);
        hudCanvas.drawLine(cx, cy - spread - 12, cx, cy - spread, p);
        hudCanvas.drawLine(cx, cy + spread, cx, cy + spread + 12, p);
        p.setStyle(Paint.Style.FILL);
        hudCanvas.drawCircle(cx, cy, 1.8f, p);
        if (engine.hitMarkerTime > 0f) {
            p.setColor(engine.headshotFeed ? Color.parseColor("#FF5A36") : Color.WHITE);
            p.setStrokeWidth(2.6f);
            p.setStyle(Paint.Style.STROKE);
            hudCanvas.drawLine(cx-10, cy-10, cx-4, cy-4, p);
            hudCanvas.drawLine(cx+10, cy-10, cx+4, cy-4, p);
            hudCanvas.drawLine(cx-10, cy+10, cx-4, cy+4, p);
            hudCanvas.drawLine(cx+10, cy+10, cx+4, cy+4, p);
            p.setStyle(Paint.Style.FILL);
        }
        // Health bar
        p.setColor(Color.parseColor("#AA111820"));
        hudCanvas.drawRect(14, 302, 184, 346, p);
        p.setColor(Color.parseColor("#233039"));
        hudCanvas.drawRect(20, 328, 180, 338, p);
        p.setColor(engine.health > 35 ? Color.parseColor("#5BE08A") : Color.parseColor("#FF5540"));
        hudCanvas.drawRect(20, 328, 20 + 160f * (engine.health / 100f), 338, p);
        p.setColor(Color.WHITE);
        p.setTextSize(14f);
        hudCanvas.drawText("HP " + (int) engine.health, 20, 322, p);
        // Ammo & weapon
        p.setColor(Color.parseColor("#AA111820"));
        hudCanvas.drawRect(446, 292, 626, 348, p);
        p.setTextAlign(Paint.Align.RIGHT);
        p.setColor(Color.parseColor("#FFA858"));
        p.setTextSize(28f);
        hudCanvas.drawText(w.mag + " / " + w.reserve, 616, 320, p);
        p.setColor(Color.WHITE);
        p.setTextSize(12f);
        hudCanvas.drawText(w.def.name, 616, 338, p);
        p.setTextAlign(Paint.Align.LEFT);
        if (w.reloadLeft > 0f) {
            p.setColor(Color.parseColor("#FFD280"));
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(15f);
            hudCanvas.drawText("ПЕРЕЗАРЯДКА...", cx, cy + 52, p);
            p.setTextAlign(Paint.Align.LEFT);
        }
        // Top status
        p.setColor(Color.parseColor("#AA111820"));
        hudCanvas.drawRect(12, 10, 262, 62, p);
        p.setTextSize(13f);
        p.setColor(Color.parseColor("#FFA858"));
        hudCanvas.drawText("ВОЛНА " + engine.wave + "   УБИЙСТВА " + engine.kills, 20, 30, p);
        p.setColor(Color.WHITE);
        p.setTextSize(10f);
        String mode = engine.controlMode == 2 ? "ТРЕКИНГ РУК" : (engine.controlMode == 1 ? "ГЕЙМПАД" : "СЕНСОР");
        hudCanvas.drawText(mode + (engine.settings.vrMode ? " · VR" : " · ЭКРАН")
                + " · " + Settings.difficultyName(engine.settings.difficulty), 20, 48, p);
        // Bullet-time energy bar + dodge readiness
        p.setColor(Color.parseColor("#AA111820"));
        hudCanvas.drawRect(190, 306, 330, 342, p);
        p.setColor(Color.parseColor("#202A31"));
        hudCanvas.drawRect(196, 324, 324, 334, p);
        float sm = engine.slowMoFraction();
        p.setColor(engine.timeScale < 0.9f ? Color.parseColor("#59C8FF") : Color.parseColor("#7A8A94"));
        hudCanvas.drawRect(196, 324, 196 + 128f * sm, 334, p);
        p.setColor(engine.timeScale < 0.9f ? Color.parseColor("#9FE4FF") : Color.WHITE);
        p.setTextSize(11f);
        hudCanvas.drawText("ЗАМЕДЛЕНИЕ", 196, 320, p);
        p.setColor(engine.dodgeReady() ? Color.parseColor("#5BE08A") : Color.parseColor("#7A8A94"));
        hudCanvas.drawText(engine.dodgeReady() ? "УКЛОН ✓" : "УКЛОН …", 262, 320, p);
        if (engine.combatHintTime > 0f) {
            p.setColor(Color.parseColor("#9FE4FF"));
            p.setTextSize(13f);
            p.setTextAlign(Paint.Align.CENTER);
            hudCanvas.drawText(engine.combatHint, 320, 250 - 30f * (1.6f - engine.combatHintTime), p);
            p.setTextAlign(Paint.Align.LEFT);
        }
        if (engine.killFeedTime > 0f) {
            p.setTextAlign(Paint.Align.RIGHT);
            p.setColor(engine.headshotFeed ? Color.parseColor("#FF7A4A") : Color.WHITE);
            p.setTextSize(12f);
            hudCanvas.drawText(engine.killFeedText, 624, 28, p);
            p.setTextAlign(Paint.Align.LEFT);
        }
        if (engine.damageFlash > 0f) {
            int a = (int) (engine.damageFlash * 140);
            p.setColor(Color.argb(a, 220, 30, 20));
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(26f);
            hudCanvas.drawRect(0, 0, 640, 360, p);
            p.setStyle(Paint.Style.FILL);
        }
        if (!engine.alive) {
            p.setColor(Color.parseColor("#CC220C0C"));
            hudCanvas.drawRect(0, 0, 640, 360, p);
            p.setTextAlign(Paint.Align.CENTER);
            p.setColor(Color.WHITE);
            p.setTextSize(30f);
            hudCanvas.drawText("ВЫ ПОГИБЛИ", 320, 168, p);
            p.setTextSize(14f);
            hudCanvas.drawText("ВОЗРОЖДЕНИЕ ЧЕРЕЗ " + Math.max(0, (int) (3.5f - engine.deathTimer)) + " СЕК", 320, 198, p);
            p.setTextAlign(Paint.Align.LEFT);
        }
    }

    void dispose() {
        quadMesh.dispose(); handMesh.dispose(); batch.dispose(); textures = null;
    }
}
