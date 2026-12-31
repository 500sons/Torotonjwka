package com.ironvanguard.vr;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

/** Programmatic tactical Russian-language UI: menus, settings, inventory, touch controls. */
final class GameUI {
    private static final int ORANGE = Color.parseColor("#E8712A");
    private static final int DARK = Color.parseColor("#10171E");
    private static final int PANEL = Color.parseColor("#D9172029");

    private final GameActivity activity;
    private final GameEngine engine;
    private final Settings settings;
    private final FrameLayout root;
    private final FrameLayout touchLayer;
    private final FrameLayout menuLayer;
    private final PipView pipView;
    private GameRenderer renderer;

    private int movePointer = -1, lookPointer = -1;
    private float moveOriginX, moveOriginY, lookLastX, lookLastY;
    private final Paint stickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float stickX, stickY;
    private boolean showTouchControls = true;
    private boolean menuVisible = true;

    GameUI(GameActivity activity, GameEngine engine, Settings settings, FrameLayout root) {
        this.activity = activity;
        this.engine = engine;
        this.settings = settings;
        this.root = root;
        touchLayer = new FrameLayout(activity);
        touchLayer.addView(new TouchView(activity), new FrameLayout.LayoutParams(-1, -1));
        root.addView(touchLayer, new FrameLayout.LayoutParams(-1, -1));
        pipView = new PipView(activity);
        FrameLayout.LayoutParams pipParams = new FrameLayout.LayoutParams(150, 112);
        pipParams.gravity = Gravity.TOP | Gravity.RIGHT;
        pipParams.setMargins(0, 8, 8, 0);
        root.addView(pipView, pipParams);
        menuLayer = new FrameLayout(activity);
        root.addView(menuLayer, new FrameLayout.LayoutParams(-1, -1));
        buildTouchButtons();
        showMainMenu();
    }

    void setRenderer(GameRenderer r) { renderer = r; }

    private static Button styledButton(Context c, String text, int bg, int fg) {
        Button b = new Button(c);
        b.setText(text);
        b.setTextColor(fg);
        b.setTextSize(15f);
        b.setAllCaps(false);
        GradientDrawable d = new GradientDrawable();
        d.setColor(bg);
        d.setCornerRadius(8);
        d.setStroke(2, ORANGE);
        b.setBackground(d);
        b.setPadding(18, 10, 18, 10);
        return b;
    }

    private LinearLayout panel() {
        LinearLayout l = new LinearLayout(activity);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        GradientDrawable d = new GradientDrawable();
        d.setColor(PANEL);
        d.setCornerRadius(14);
        d.setStroke(2, ORANGE);
        l.setBackground(d);
        l.setPadding(28, 22, 28, 22);
        return l;
    }

    private TextView label(String text, float size, int color) {
        TextView t = new TextView(activity);
        t.setText(text);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setPadding(8, 8, 8, 12);
        return t;
    }

    private void clearMenu() { menuLayer.removeAllViews(); menuVisible = false; }
    private void showMenu(View v) {
        menuLayer.removeAllViews();
        menuLayer.addView(v, new FrameLayout.LayoutParams(-1, -1));
        menuVisible = true;
        engine.paused = true;
        touchLayer.setVisibility(View.GONE);
        pipView.setVisibility(View.GONE);
    }

    void hideMenus() {
        clearMenu();
        touchLayer.setVisibility(showTouchControls ? View.VISIBLE : View.GONE);
        pipView.setVisibility(settings.handTracking && settings.showCameraPip ? View.VISIBLE : View.GONE);
        engine.paused = false;
        engine.inventoryOpen = false;
    }

    void showMainMenu() {
        LinearLayout p = panel();
        p.addView(label("VANGUARD VR", 34f, ORANGE));
        p.addView(label("3D шутер с трекингом рук · боты · арсенал", 13f, Color.WHITE));
        p.addView(spacer(14));
        Button play = styledButton(activity, "▶  НАЧАТЬ БОЙ", ORANGE, DARK);
        play.setOnClickListener(v -> {
            activity.requestCameraIfNeeded();
            engine.startNewGame();
            hideMenus();
        });
        p.addView(play, match());
        p.addView(spacer(6));
        Button inv = styledButton(activity, "⚔  АРСЕНАЛ И ИНВЕНТАРЬ", DARK, Color.WHITE);
        inv.setOnClickListener(v -> showInventory(true));
        p.addView(inv, match());
        p.addView(spacer(6));
        Button set = styledButton(activity, "⚙  НАСТРОЙКИ", DARK, Color.WHITE);
        set.setOnClickListener(v -> showSettings());
        p.addView(set, match());
        p.addView(spacer(10));
        p.addView(label("Управление: руки в камеру (щипок = огонь, кулак-рывок = уклонение),\nсенсор, геймпад/джойстик или экранные кнопки.\n"
                        + "Замедление времени: Q / L3 / кнопка ЗАМЕДЛ.\n"
                        + "Уклонение: V, Shift-рывок, R3 или кнопка УКЛОН.\n"
                        + "В VR: поворачивайте голову, нажмите экран для выстрела.",
                11f, Color.parseColor("#B8C4CC")));
        ScrollView sv = new ScrollView(activity);
        sv.setBackgroundColor(Color.parseColor("#B0060A0F"));
        sv.addView(p, new ScrollView.LayoutParams(-1, -2, Gravity.CENTER));
        showMenu(sv);
    }

    void showPause() {
        engine.paused = true;
        LinearLayout p = panel();
        p.addView(label("ПАУЗА", 28f, ORANGE));
        Button resume = styledButton(activity, "▶  ПРОДОЛЖИТЬ", ORANGE, DARK);
        resume.setOnClickListener(v -> hideMenus());
        p.addView(resume, match());
        p.addView(spacer(6));
        Button inv = styledButton(activity, "⚔  ИНВЕНТАРЬ", DARK, Color.WHITE);
        inv.setOnClickListener(v -> showInventory(false));
        p.addView(inv, match());
        p.addView(spacer(6));
        Button set = styledButton(activity, "⚙  НАСТРОЙКИ", DARK, Color.WHITE);
        set.setOnClickListener(v -> showSettings());
        p.addView(set, match());
        p.addView(spacer(6));
        Button restart = styledButton(activity, "↻  ЗАНОВО", DARK, Color.WHITE);
        restart.setOnClickListener(v -> { engine.startNewGame(); hideMenus(); });
        p.addView(restart, match());
        p.addView(spacer(6));
        Button menu = styledButton(activity, "⌂  ГЛАВНОЕ МЕНЮ", DARK, Color.WHITE);
        menu.setOnClickListener(v -> showMainMenu());
        p.addView(menu, match());
        showMenu(p);
    }

    void showSettings() {
        engine.paused = true;
        LinearLayout p = panel();
        p.addView(label("НАСТРОЙКИ", 26f, ORANGE));

        p.addView(toggleRow("Кровь и окровавленные следы", settings.blood, on -> {
            settings.blood = on; engine.effects.setBloodEnabled(on); settings.save();
        }), match());
        p.addView(toggleRow("VR стерео (Cardboard + гироскоп)", settings.vrMode, on -> {
            settings.vrMode = on; engine.useGyro = on; settings.save();
            activity.recreateRenderTargets();
        }), match());
        p.addView(toggleRow("Трекинг рук через камеру", settings.handTracking, on -> {
            settings.handTracking = on;
            if (on) activity.requestCameraIfNeeded(); else engine.handTracker.stop();
            settings.save();
            pipView.setVisibility(on && settings.showCameraPip ? View.VISIBLE : View.GONE);
        }), match());
        p.addView(toggleRow("Окно камеры (PIP)", settings.showCameraPip, on -> {
            settings.showCameraPip = on; settings.save();
            pipView.setVisibility(on && settings.handTracking && !menuVisible ? View.VISIBLE : View.GONE);
        }), match());
        p.addView(toggleRow("Перестрелка между ботами", settings.botVsBot, on -> {
            settings.botVsBot = on; settings.save();
        }), match());
        p.addView(toggleRow("Неподвижные мишени", settings.stationaryNpcs, on -> {
            settings.stationaryNpcs = on; settings.save();
        }), match());
        p.addView(toggleRow("Звук выстрелов", settings.sound, on -> {
            settings.sound = on; engine.sound.setEnabled(on); settings.save();
        }), match());
        p.addView(toggleRow("Динамические тени", settings.shadows, on -> {
            settings.shadows = on; settings.save();
        }), match());
        p.addView(toggleRow("Помощь в прицеливании", settings.autoAimAssist, on -> {
            settings.autoAimAssist = on; settings.save();
        }), match());
        p.addView(toggleRow("Инвертировать ось Y", settings.invertY, on -> {
            settings.invertY = on; settings.save();
        }), match());
        p.addView(toggleRow("Видимое тело (торс, руки, ноги)", settings.ownBody, on -> {
            settings.ownBody = on; settings.save();
        }), match());
        p.addView(toggleRow("Замедление времени (bullet-time)", settings.slowMotionEnabled, on -> {
            settings.slowMotionEnabled = on; engine.slowMoEnergy = on ? 1f : 0f; settings.save();
        }), match());
        p.addView(choiceRow("Сложность", Settings.difficultyName(settings.difficulty), () -> {
            settings.difficulty = (settings.difficulty + 1) % 4; settings.save(); showSettings();
        }), match());
        p.addView(choiceRow("Качество графики", Settings.qualityName(settings.quality), () -> {
            settings.quality = (settings.quality + 1) % 3; settings.save(); showSettings();
        }), match());
        p.addView(choiceRow("Количество ботов", String.valueOf(settings.botCount), () -> {
            settings.botCount = settings.botCount >= 16 ? 0 : settings.botCount + 2; settings.save(); showSettings();
        }), match());
        p.addView(choiceRow("Неподвижных мишеней", String.valueOf(settings.stationaryCount), () -> {
            settings.stationaryCount = settings.stationaryCount >= 8 ? 0 : settings.stationaryCount + 2;
            settings.save(); showSettings();
        }), match());
        p.addView(sliderRow("Чувствительность", settings.sensitivity, 0.3f, 2.5f, v -> {
            settings.sensitivity = v; settings.save();
        }), match());
        p.addView(sliderRow("Межзрачковое расстояние (IPD)", settings.ipdMm, 52f, 78f, v -> {
            settings.ipdMm = v; settings.save();
        }), match());
        p.addView(sliderRow("Искажение линз VR", settings.distortion, 0.05f, 0.45f, v -> {
            settings.distortion = v; settings.save();
        }), match());
        p.addView(spacer(8));
        Button back = styledButton(activity, "◀  НАЗАД", ORANGE, DARK);
        back.setOnClickListener(v -> {
            settings.save();
            if (engine.running) hideMenus(); else showMainMenu();
        });
        p.addView(back, match());
        ScrollView sv = new ScrollView(activity);
        sv.setBackgroundColor(Color.parseColor("#B0060A0F"));
        sv.addView(p, new ScrollView.LayoutParams(-1, -2, Gravity.CENTER_HORIZONTAL));
        showMenu(sv);
    }

    void showInventory(boolean fromMainMenu) {
        LinearLayout p = panel();
        p.addView(label("АРСЕНАЛ · 16 ВИДОВ ОРУЖИЯ", 22f, ORANGE));
        p.addView(label("Нажмите на оружие, чтобы взять его в руки", 11f, Color.WHITE));
        LinearLayout grid = new LinearLayout(activity);
        grid.setOrientation(LinearLayout.VERTICAL);
        for (int row = 0; row < 8; row++) {
            LinearLayout line = new LinearLayout(activity);
            int a = row * 2, b = row * 2 + 1;
            line.addView(weaponButton(a), new LinearLayout.LayoutParams(0, -2, 1f));
            line.addView(spacerH(8));
            line.addView(weaponButton(b), new LinearLayout.LayoutParams(0, -2, 1f));
            grid.addView(line);
        }
        p.addView(grid, match());
        p.addView(spacer(8));
        Button refill = styledButton(activity, "ПОПОЛНИТЬ БОЕЗАПАС", DARK, Color.WHITE);
        refill.setOnClickListener(v -> {
            for (WeaponDef.Instance w : engine.weapons) w.refill();
        });
        p.addView(refill, match());
        p.addView(spacer(6));
        Button back = styledButton(activity, "◀  НАЗАД", ORANGE, DARK);
        back.setOnClickListener(v -> {
            if (fromMainMenu) showMainMenu(); else hideMenus();
        });
        p.addView(back, match());
        ScrollView sv = new ScrollView(activity);
        sv.setBackgroundColor(Color.parseColor("#B0060A0F"));
        sv.addView(p, new ScrollView.LayoutParams(-1, -2, Gravity.CENTER_HORIZONTAL));
        showMenu(sv);
    }

    private Button weaponButton(int id) {
        WeaponDef d = WeaponDef.ALL[id];
        String info = d.name + "\n" + d.category + " · " + d.caliber
                + "\nУрон " + (int) d.damage + " · Магазин " + d.magSize;
        Button b = styledButton(activity, info,
                id == engine.currentWeapon ? Color.parseColor("#3A2A1B") : DARK, Color.WHITE);
        b.setTextSize(11f);
        b.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
        b.setOnClickListener(v -> {
            engine.selectWeapon(id);
            if (engine.running) hideMenus(); else showInventory(true);
        });
        return b;
    }

    private View toggleRow(String title, boolean value, java.util.function.Consumer<Boolean> cb) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(4, 4, 4, 4);
        TextView t = new TextView(activity);
        t.setText(title); t.setTextColor(Color.WHITE); t.setTextSize(12f);
        row.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        Button b = styledButton(activity, value ? "ВКЛ" : "ВЫКЛ",
                value ? ORANGE : DARK, value ? DARK : Color.WHITE);
        b.setTextSize(12f);
        b.setOnClickListener(v -> { cb.accept(!value); showSettings(); });
        row.addView(b);
        return row;
    }

    private View choiceRow(String title, String value, Runnable cb) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = new TextView(activity);
        t.setText(title); t.setTextColor(Color.WHITE); t.setTextSize(12f);
        row.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        Button b = styledButton(activity, value, DARK, ORANGE);
        b.setTextSize(12f);
        b.setOnClickListener(v -> cb.run());
        row.addView(b);
        return row;
    }

    private View sliderRow(String title, float value, float min, float max, java.util.function.Consumer<Float> cb) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(activity);
        t.setText(title + "  " + String.format(java.util.Locale.US, "%.2f", value));
        t.setTextColor(Color.WHITE); t.setTextSize(12f);
        row.addView(t);
        SeekBar sb = new SeekBar(activity);
        int maxI = 100;
        sb.setMax(maxI);
        sb.setProgress((int) ((value - min) / (max - min) * maxI));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int progress, boolean fromUser) {
                if (fromUser) {
                    float v = min + (max - min) * progress / (float) maxI;
                    t.setText(title + "  " + String.format(java.util.Locale.US, "%.2f", v));
                    cb.accept(v);
                }
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) { settings.save(); }
        });
        row.addView(sb, match());
        return row;
    }

    private View spacer(int px) {
        View v = new View(activity);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, px));
        return v;
    }

    private static LinearLayout.LayoutParams match() {
        return new LinearLayout.LayoutParams(-1, -2);
    }

    private void buildTouchButtons() {
        // Screen touch controls are drawn on touchLayer; action buttons are child views.
        addAction("ОГОНЬ", Gravity.BOTTOM | Gravity.RIGHT, 24, 24, ORANGE, DARK, () -> engine.trigger = true, () -> engine.trigger = false);
        addAction("ПЦ", Gravity.BOTTOM | Gravity.RIGHT, 24, 150, DARK, Color.WHITE, () -> engine.adsHeld = true, () -> engine.adsHeld = false);
        addAction("ПЕРЕЗ", Gravity.BOTTOM | Gravity.RIGHT, 112, 24, DARK, Color.WHITE, () -> engine.reloadPressed = true, null);
        addAction("ПРЫЖОК", Gravity.BOTTOM | Gravity.LEFT, 24, 24, DARK, Color.WHITE, () -> engine.jumpPressed = true, null);
        addAction("ИНВ", Gravity.TOP | Gravity.RIGHT, 190, 8, DARK, Color.WHITE,
                () -> engine.inventoryOpen = true, null, () -> showInventory(false));
        addAction("☰", Gravity.TOP | Gravity.LEFT, 8, 8, DARK, ORANGE, () -> showPause(), null);
        addAction("ЗАМЕДЛ", Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL, 0, 24, DARK, Color.parseColor("#9FE4FF"),
                () -> engine.slowMoHeld = true, () -> engine.slowMoHeld = false);
        addAction("УКЛОН", Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL, 150, 24, DARK, Color.parseColor("#5BE08A"),
                () -> { engine.requestDodge(0f); }, null);
        addAction("◀", Gravity.BOTTOM | Gravity.LEFT, 24, 130, DARK, Color.WHITE, () -> engine.cycleWeapon(-1), null);
        addAction("▶", Gravity.BOTTOM | Gravity.LEFT, 24, 200, DARK, Color.WHITE, () -> engine.cycleWeapon(1), null);
    }

    private void addAction(String text, int gravity, int mx, int my, int bg, int fg,
                           Runnable down, Runnable up) {
        addAction(text, gravity, mx, my, bg, fg, down, up, null);
    }

    private void addAction(String text, int gravity, int mx, int my, int bg, int fg,
                           Runnable down, Runnable up, Runnable click) {
        Button b = styledButton(activity, text, bg, fg);
        b.setTextSize(12f);
        b.setPadding(12, 10, 12, 10);
        GradientDrawable d = new GradientDrawable();
        d.setColor(bg);
        d.setCornerRadius(24);
        d.setStroke(2, ORANGE);
        b.setBackground(d);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, gravity);
        lp.setMargins(mx, my, mx, my);
        touchLayer.addView(b, lp);
        b.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) { down.run(); return true; }
            if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
                if (up != null) up.run();
                if (click != null) click.run();
                return true;
            }
            return false;
        });
    }

    // ---- HUD callbacks ----
    void updateHud(GameEngine e) {
        pipView.invalidate();
    }
    void onKill(boolean headshot) {}
    void onPlayerDamaged(float amount, float side) {}
    void onPlayerDied() {}
    void onWeaponChanged(WeaponDef def) {}
    void onOpenPalmGesture() {
        if (menuVisible) hideMenus(); else showInventory(false);
    }

    /** Camera preview + virtual analogue stick overlay. */
    private final class PipView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        PipView(Context c) { super(c); }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            canvas.drawColor(Color.parseColor("#990B1015"));
            Bitmap bm = engine.handTracker != null ? engine.handTracker.previewBitmap : null;
            if (bm != null) {
                canvas.drawBitmap(bm, null, new android.graphics.Rect(0, 0, getWidth(), getHeight()), paint);
            }
            paint.setColor(Color.WHITE);
            paint.setTextSize(10f);
            String st = engine.handTracker != null ? engine.handTracker.status : "";
            canvas.drawText(st, 4, getHeight() - 4, paint);
        }
    }

    private final class TouchView extends View {
        TouchView(Context c) { super(c); setBackgroundColor(Color.TRANSPARENT); }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (movePointer >= 0) {
                stickPaint.setColor(Color.parseColor("#55E8712A"));
                stickPaint.setStyle(Paint.Style.STROKE);
                stickPaint.setStrokeWidth(3);
                canvas.drawCircle(moveOriginX, moveOriginY, 62, stickPaint);
                stickPaint.setStyle(Paint.Style.FILL);
                canvas.drawCircle(moveOriginX + stickX * 42, moveOriginY + stickY * 42, 24, stickPaint);
            }
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            int action = e.getActionMasked();
            int idx = e.getActionIndex();
            int id = e.getPointerId(idx);
            float x = e.getX(idx), y = e.getY(idx);
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
                if (movePointer < 0 && x < getWidth() * 0.42f) {
                    movePointer = id; moveOriginX = x; moveOriginY = y; stickX = stickY = 0;
                } else if (lookPointer < 0) {
                    lookPointer = id; lookLastX = x; lookLastY = y;
                }
                invalidate();
                return true;
            }
            if (action == MotionEvent.ACTION_MOVE) {
                for (int i = 0; i < e.getPointerCount(); i++) {
                    int pid = e.getPointerId(i);
                    float px = e.getX(i), py = e.getY(i);
                    if (pid == movePointer) {
                        float dx = px - moveOriginX, dy = py - moveOriginY;
                        float l = (float) Math.sqrt(dx*dx + dy*dy);
                        if (l > 62) { dx = dx / l * 62; dy = dy / l * 62; }
                        stickX = dx / 62f; stickY = dy / 62f;
                        engine.moveX = stickX;
                        engine.moveY = -stickY;
                        engine.controlMode = 0;
                    } else if (pid == lookPointer) {
                        engine.lookX += (px - lookLastX) / 140f;
                        engine.lookY += (py - lookLastY) / 140f;
                        lookLastX = px; lookLastY = py;
                    }
                }
                invalidate();
                return true;
            }
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP
                    || action == MotionEvent.ACTION_CANCEL) {
                if (id == movePointer) {
                    movePointer = -1; stickX = stickY = 0; engine.moveX = 0; engine.moveY = 0;
                }
                if (id == lookPointer) lookPointer = -1;
                invalidate();
                return true;
            }
            return false;
        }
    }

    private View spacerH(int px) {
        View v = new View(activity);
        v.setLayoutParams(new LinearLayout.LayoutParams(px, 1));
        return v;
    }
}
