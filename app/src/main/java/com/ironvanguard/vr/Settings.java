package com.ironvanguard.vr;

import android.content.Context;
import android.content.SharedPreferences;

/** Persisted game settings (all toggles requested by the user live here). */
final class Settings {
    private final SharedPreferences prefs;

    boolean blood = true;
    boolean vrMode = true;
    boolean handTracking = true;
    boolean showCameraPip = true;
    boolean sound = true;
    boolean shadows = true;
    boolean botVsBot = true;
    boolean stationaryNpcs = true;
    boolean autoAimAssist = false;
    boolean invertY = false;
    boolean ownBody = true;
    boolean slowMotionEnabled = true;
    int quality = 1;            // 0 low, 1 medium, 2 high
    int difficulty = 1;         // 0 easy, 1 normal, 2 hard, 3 realistic
    int botCount = 8;
    int stationaryCount = 4;
    float sensitivity = 1.0f;
    float ipdMm = 64f;
    float distortion = 0.24f;
    float fov = 78f;

    Settings(Context ctx) {
        prefs = ctx.getSharedPreferences("vanguard_vr_settings", Context.MODE_PRIVATE);
        load();
    }

    void load() {
        blood = prefs.getBoolean("blood", blood);
        vrMode = prefs.getBoolean("vr_mode", vrMode);
        handTracking = prefs.getBoolean("hand_tracking", handTracking);
        showCameraPip = prefs.getBoolean("camera_pip", showCameraPip);
        sound = prefs.getBoolean("sound", sound);
        shadows = prefs.getBoolean("shadows", shadows);
        botVsBot = prefs.getBoolean("bot_vs_bot", botVsBot);
        stationaryNpcs = prefs.getBoolean("stationary_npcs", stationaryNpcs);
        autoAimAssist = prefs.getBoolean("aim_assist", autoAimAssist);
        invertY = prefs.getBoolean("invert_y", invertY);
        ownBody = prefs.getBoolean("own_body", ownBody);
        slowMotionEnabled = prefs.getBoolean("slow_motion", slowMotionEnabled);
        quality = prefs.getInt("quality", quality);
        difficulty = prefs.getInt("difficulty", difficulty);
        botCount = prefs.getInt("bot_count", botCount);
        stationaryCount = prefs.getInt("stationary_count", stationaryCount);
        sensitivity = prefs.getFloat("sensitivity", sensitivity);
        ipdMm = prefs.getFloat("ipd", ipdMm);
        distortion = prefs.getFloat("distortion", distortion);
        fov = prefs.getFloat("fov", fov);
    }

    void save() {
        SharedPreferences.Editor e = prefs.edit();
        e.putBoolean("blood", blood);
        e.putBoolean("vr_mode", vrMode);
        e.putBoolean("hand_tracking", handTracking);
        e.putBoolean("camera_pip", showCameraPip);
        e.putBoolean("sound", sound);
        e.putBoolean("shadows", shadows);
        e.putBoolean("bot_vs_bot", botVsBot);
        e.putBoolean("stationary_npcs", stationaryNpcs);
        e.putBoolean("aim_assist", autoAimAssist);
        e.putBoolean("invert_y", invertY);
        e.putBoolean("own_body", ownBody);
        e.putBoolean("slow_motion", slowMotionEnabled);
        e.putInt("quality", quality);
        e.putInt("difficulty", difficulty);
        e.putInt("bot_count", botCount);
        e.putInt("stationary_count", stationaryCount);
        e.putFloat("sensitivity", sensitivity);
        e.putFloat("ipd", ipdMm);
        e.putFloat("distortion", distortion);
        e.putFloat("fov", fov);
        e.apply();
    }

    static String difficultyName(int d) {
        switch (d) {
            case 0: return "Легко";
            case 2: return "Сложно";
            case 3: return "Реализм";
            default: return "Нормально";
        }
    }

    static String qualityName(int q) {
        switch (q) {
            case 0: return "Низкое";
            case 2: return "Высокое";
            default: return "Среднее";
        }
    }
}
