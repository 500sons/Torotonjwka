package com.ironvanguard.vr;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.input.InputManager;
import android.opengl.GLSurfaceView;
import android.os.Bundle;
import android.os.Handler;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.Toast;

/** Entry point: GL surface, permissions, gamepad/joystick/keyboard input, lifecycle. */
public class GameActivity extends android.app.Activity implements InputManager.InputDeviceListener {
    private static final int REQ_CAMERA = 42;
    private GLSurfaceView glView;
    private GameRenderer renderer;
    private GameEngine engine;
    private GameUI ui;
    private Settings settings;
    private SoundEngine sound;
    private HandTracker handTracker;
    private InputManager inputManager;
    private final Handler uiHandler = new Handler();
    private boolean gamepadConnected;
    private boolean triggerHeldByButton;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        FrameLayout root = new FrameLayout(this);
        setContentView(root);

        settings = new Settings(this);
        sound = new SoundEngine(this);
        sound.setEnabled(settings.sound);
        handTracker = new HandTracker(this);
        engine = new GameEngine(this, settings, sound, handTracker);

        glView = new GLSurfaceView(this);
        glView.setEGLContextClientVersion(3);
        glView.setPreserveEGLContextOnPause(true);
        renderer = new GameRenderer(engine);
        glView.setRenderer(renderer);
        glView.setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
        root.addView(glView, new FrameLayout.LayoutParams(-1, -1));

        ui = new GameUI(this, engine, settings, root);
        ui.setRenderer(renderer);
        engine.setUi(ui);

        // Cardboard / VR magnetic-screen trigger: tap anywhere on the 3D view to fire
        glView.setOnTouchListener((v, e) -> {
            if (settings.vrMode && engine.running && !engine.paused) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) engine.trigger = true;
                if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL)
                    engine.trigger = false;
                return true;
            }
            if (e.getAction() == MotionEvent.ACTION_DOWN && engine.running && !engine.paused) {
                engine.lookX -= e.getX() / 2000f;
            }
            return false;
        });

        inputManager = (InputManager) getSystemService(Context.INPUT_SERVICE);
        if (inputManager != null) {
            for (int id : inputManager.getInputDeviceIds()) {
                InputDevice dev = inputManager.getInputDevice(id);
                if (dev != null && isGamepad(dev)) { gamepadConnected = true; break; }
            }
            inputManager.registerInputDeviceListener(this, uiHandler);
        }
        requestCameraIfNeeded();
    }

    void requestCameraIfNeeded() {
        if (!settings.handTracking) return;
        if (checkSelfPermission(Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            handTracker.start();
        } else {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_CAMERA);
        }
    }

    @Override public void onRequestPermissionsResult(int req, String[] perms, int[] grants) {
        super.onRequestPermissionsResult(req, perms, grants);
        if (req == REQ_CAMERA && grants.length > 0 && grants[0] == PackageManager.PERMISSION_GRANTED) {
            handTracker.start();
        } else if (req == REQ_CAMERA) {
            Toast.makeText(this, "Камера не разрешена — доступен сенсор и геймпад", Toast.LENGTH_LONG).show();
        }
    }

    void recreateRenderTargets() {
        if (glView != null) {
            glView.queueEvent(() -> {
                if (renderer != null) renderer.onSurfaceChanged(null, glView.getWidth(), glView.getHeight());
            });
        }
    }

    private static boolean isGamepad(InputDevice d) {
        int sources = d.getSources();
        return (sources & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
                || (sources & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK;
    }

    @Override public void onInputDeviceAdded(int deviceId) {
        InputDevice d = inputManager.getInputDevice(deviceId);
        if (d != null && isGamepad(d)) {
            gamepadConnected = true;
            engine.controlMode = 1;
            Toast.makeText(this, "Геймпад подключён: " + d.getName(), Toast.LENGTH_SHORT).show();
        }
    }
    @Override public void onInputDeviceRemoved(int deviceId) { gamepadConnected = false; }
    @Override public void onInputDeviceChanged(int deviceId) { onInputDeviceAdded(deviceId); }

    @Override public boolean onGenericMotionEvent(MotionEvent e) {
        int sources = e.getSource();
        if ((sources & (InputDevice.SOURCE_JOYSTICK | InputDevice.SOURCE_GAMEPAD)) != 0) {
            engine.controlMode = 1;
            float lx = axis(e, MotionEvent.AXIS_X);
            float ly = axis(e, MotionEvent.AXIS_Y);
            float rx = axis(e, MotionEvent.AXIS_Z);
            float ry = axis(e, MotionEvent.AXIS_RZ);
            if (Math.abs(rx) < 0.05f) rx = axis(e, MotionEvent.AXIS_RX);
            if (Math.abs(ry) < 0.05f) ry = axis(e, MotionEvent.AXIS_RY);
            engine.moveX = lx;
            engine.moveY = -ly;
            engine.lookX += rx * 0.055f;
            engine.lookY += ry * 0.045f * (settings.invertY ? -1f : 1f);
            float lt = Math.max(axis(e, MotionEvent.AXIS_LTRIGGER), axis(e, MotionEvent.AXIS_BRAKE));
            float rt = Math.max(axis(e, MotionEvent.AXIS_RTRIGGER), axis(e, MotionEvent.AXIS_GAS));
            engine.adsHeld = lt > 0.35f;
            engine.trigger = rt > 0.25f || triggerHeldByButton;
            float hatX = axis(e, MotionEvent.AXIS_HAT_X), hatY = axis(e, MotionEvent.AXIS_HAT_Y);
            if (hatX > 0.5f) engine.cycleWeapon(1);
            if (hatX < -0.5f) engine.cycleWeapon(-1);
            if (hatY > 0.5f) engine.jumpPressed = true;
            return true;
        }
        return super.onGenericMotionEvent(e);
    }

    private static float axis(MotionEvent e, int axis) {
        float v = e.getAxisValue(axis);
        return Math.abs(v) < 0.16f ? 0f : v;
    }

    @Override public boolean onKeyDown(int keyCode, KeyEvent e) {
        if (handleGameKey(keyCode, true)) return true;
        return super.onKeyDown(keyCode, e);
    }

    @Override public boolean onKeyUp(int keyCode, KeyEvent e) {
        if (handleGameKey(keyCode, false)) return true;
        return super.onKeyUp(keyCode, e);
    }

    private boolean handleGameKey(int code, boolean down) {
        if ((e_source_is_gamepad(code)) || gamepadConnected) {
            switch (code) {
                case KeyEvent.KEYCODE_BUTTON_R2:
                case KeyEvent.KEYCODE_BUTTON_B:
                case KeyEvent.KEYCODE_BUTTON_A:
                    triggerHeldByButton = down;
                    engine.trigger = down;
                    engine.controlMode = 1;
                    return true;
                case KeyEvent.KEYCODE_BUTTON_L2:
                    engine.adsHeld = down;
                    engine.controlMode = 1;
                    return true;
                case KeyEvent.KEYCODE_BUTTON_X:
                    if (down) engine.reloadPressed = true;
                    engine.controlMode = 1;
                    return true;
                case KeyEvent.KEYCODE_BUTTON_Y:
                    if (down) ui.showInventory(false);
                    engine.controlMode = 1;
                    return true;
                case KeyEvent.KEYCODE_BUTTON_START:
                    if (down) ui.showPause();
                    engine.controlMode = 1;
                    return true;
                case KeyEvent.KEYCODE_BUTTON_L1:
                    if (down) engine.cycleWeapon(-1);
                    engine.controlMode = 1;
                    return true;
                case KeyEvent.KEYCODE_BUTTON_R1:
                    if (down) engine.cycleWeapon(1);
                    engine.controlMode = 1;
                    return true;
                case KeyEvent.KEYCODE_BUTTON_THUMBL:
                    engine.slowMoHeld = down;
                    engine.controlMode = 1;
                    return true;
                case KeyEvent.KEYCODE_BUTTON_THUMBR:
                    if (down) engine.requestDodge(0f);
                    engine.controlMode = 1;
                    return true;
                case KeyEvent.KEYCODE_DPAD_LEFT:
                    if (down) engine.cycleWeapon(-1);
                    return true;
                case KeyEvent.KEYCODE_DPAD_RIGHT:
                    if (down) engine.cycleWeapon(1);
                    return true;
                default: break;
            }
        }
        // Keyboard / hardware keyboard fallback
        switch (code) {
            case KeyEvent.KEYCODE_DPAD_UP: case KeyEvent.KEYCODE_W: engine.moveY = down ? 1f : 0f; return true;
            case KeyEvent.KEYCODE_DPAD_DOWN: case KeyEvent.KEYCODE_S: engine.moveY = down ? -1f : 0f; return true;
            case KeyEvent.KEYCODE_A: engine.moveX = down ? -1f : 0f; return true;
            case KeyEvent.KEYCODE_D: engine.moveX = down ? 1f : 0f; return true;
            case KeyEvent.KEYCODE_SPACE: if (down) engine.jumpPressed = true; return true;
            case KeyEvent.KEYCODE_R: if (down) engine.reloadPressed = true; return true;
            case KeyEvent.KEYCODE_SHIFT_LEFT: engine.sprintHeld = down; return true;
            case KeyEvent.KEYCODE_C: engine.crouchHeld = down; return true;
            case KeyEvent.KEYCODE_ENTER: engine.trigger = down; return true;
            case KeyEvent.KEYCODE_Q: engine.slowMoHeld = down; return true;
            case KeyEvent.KEYCODE_V: if (down) engine.requestDodge(0f); return true;
            case KeyEvent.KEYCODE_Z: if (down) engine.requestDodge(-1f); return true;
            case KeyEvent.KEYCODE_X: if (down) engine.requestDodge(1f); return true;
            case KeyEvent.KEYCODE_ESCAPE: if (down) ui.showPause(); return true;
            case KeyEvent.KEYCODE_TAB: if (down) ui.showInventory(false); return true;
            case KeyEvent.KEYCODE_1: case KeyEvent.KEYCODE_2: case KeyEvent.KEYCODE_3:
            case KeyEvent.KEYCODE_4: case KeyEvent.KEYCODE_5: case KeyEvent.KEYCODE_6:
            case KeyEvent.KEYCODE_7: case KeyEvent.KEYCODE_8: case KeyEvent.KEYCODE_9:
                if (down) engine.selectWeapon(code - KeyEvent.KEYCODE_1);
                return true;
            default: return false;
        }
    }

    private static boolean e_source_is_gamepad(int code) {
        return code >= KeyEvent.KEYCODE_BUTTON_A && code <= KeyEvent.KEYCODE_BUTTON_MODE;
    }

    @Override protected void onPause() {
        super.onPause();
        glView.onPause();
        engine.paused = true;
        handTracker.stop();
    }

    @Override protected void onResume() {
        super.onResume();
        glView.onResume();
        engine.paused = false;
        if (settings.handTracking) requestCameraIfNeeded();
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        if (inputManager != null) inputManager.unregisterInputDeviceListener(this);
        handTracker.stop();
        engine.dispose();
        sound.release();
    }
}
