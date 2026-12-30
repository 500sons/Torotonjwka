package com.ironvanguard.vr;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.media.Image;
import android.media.ImageReader;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.Log;

import com.google.mediapipe.framework.image.BitmapImageBuilder;
import com.google.mediapipe.framework.image.MPImage;
import com.google.mediapipe.tasks.core.BaseOptions;
import com.google.mediapipe.tasks.vision.core.RunningMode;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.List;

/**
 * Camera-based hand tracking: MediaPipe 21-landmark hand model with an offline
 * YCbCr computer-vision fallback. Maps gestures to trigger / ADS / weapon switch
 * and provides 3D hand pose for first-person / VR rendering.
 */
final class HandTracker {
    private static final String TAG = "VanguardHands";
    private static final int W = 320, H = 240;

    final float[] leftPos = new float[]{0,0};
    final float[] rightPos = new float[]{0,0};
    final float[] leftAim = new float[]{0,0};
    final float[] rightAim = new float[]{0,0};
    float leftPinch, rightPinch;
    float leftConfidence, rightConfidence;
    float leftRoll, rightRoll;
    boolean leftAds, rightAds;
    boolean openPalmGesture;
    boolean trackingActive;
    String status = "Ожидание камеры";
    volatile Bitmap previewBitmap;
    boolean useMediaPipe;

    private final Context ctx;
    private final HandlerThread thread = new HandlerThread("VanguardHandTracker");
    private Handler handler;
    private CameraDevice cameraDevice;
    private CameraCaptureSession session;
    private ImageReader reader;
    private HandLandmarker landmarker;
    private final Bitmap rgbBitmap = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
    private final Bitmap rotBitmap = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
    private final int[] pixels = new int[W * H];
    private final byte[] yPlane = new byte[W * H * 2];
    private final byte[] uPlane = new byte[W * H];
    private final byte[] vPlane = new byte[W * H];
    private int sensorRotation = 270;
    private int previewRotation = 180;
    private long lastTimestamp = 0;
    private boolean running, started;

    HandTracker(Context context) { ctx = context; }

        void start() {
        if (started) return;
        started = true;
        if (!thread.isAlive()) thread.start();
        handler = new Handler(thread.getLooper());
        initMediaPipe();
        handler.post(this::openCamera);
    }

    private void initMediaPipe() {
        try {
            boolean hasModel = false;
            String[] assets = ctx.getAssets().list("");
            if (assets != null) {
                for (String a : assets) if (a.equals("hand_landmarker.task")) hasModel = true;
            }
            if (!hasModel) {
                status = "CV-трекинг рук (модель не найдена)";
                Log.i(TAG, "hand_landmarker.task missing, using CV fallback");
                return;
            }
            BaseOptions base = BaseOptions.builder().setModelAssetPath("hand_landmarker.task").build();
            HandLandmarkerOptionsLocal opts = new HandLandmarkerOptionsLocal(base);
            landmarker = HandLandmarker.createFromOptions(ctx, opts.build());
            useMediaPipe = landmarker != null;
            status = useMediaPipe ? "MediaPipe: трекинг рук активен" : "CV-трекинг рук";
        } catch (Throwable t) {
            Log.w(TAG, "MediaPipe init failed, using CV fallback", t);
            landmarker = null;
            useMediaPipe = false;
            status = "CV-трекинг рук";
        }
    }

    private static final class HandLandmarkerOptionsLocal {
        private final BaseOptions base;
        HandLandmarkerOptionsLocal(BaseOptions b) { base = b; }
        HandLandmarker.HandLandmarkerOptions build() {
            return HandLandmarker.HandLandmarkerOptions.builder()
                    .setBaseOptions(base)
                    .setRunningMode(RunningMode.LIVE_STREAM)
                    .setNumHands(2)
                    .setMinHandDetectionConfidence(0.5f)
                    .setMinHandPresenceConfidence(0.5f)
                    .setMinTrackingConfidence(0.5f)
                    .setResultListener((result, ts) -> onResult(result))
                    .setErrorListener(e -> Log.w(TAG, "Hand inference error: " + e))
                    .build();
        }
    }

    private static void onResult(HandLandmarkerResult result) {
        // Results are dispatched on the MediaPipe callback thread; stored via HandTracker.instance.
        HandTracker t = instance;
        if (t == null || result == null) return;
        List<List<com.google.mediapipe.tasks.components.containers.NormalizedLandmark>> hands = result.landmarks();
        t.leftConfidence = 0f; t.rightConfidence = 0f;
        t.openPalmGesture = false;
        for (List<com.google.mediapipe.tasks.components.containers.NormalizedLandmark> lm : hands) {
            if (lm == null || lm.size() < 21) continue;
            float wristX = lm.get(0).x(), wristY = lm.get(0).y();
            float thumbX = lm.get(4).x(), thumbY = lm.get(4).y();
            float indexX = lm.get(8).x(), indexY = lm.get(8).y();
            float middleX = lm.get(12).x(), middleY = lm.get(12).y();
            float pinkyX = lm.get(20).x(), pinkyY = lm.get(20).y();
            float pinchDist = (float) Math.sqrt((thumbX-indexX)*(thumbX-indexX) + (thumbY-indexY)*(thumbY-indexY));
            float handSize = (float) Math.sqrt((wristX-middleX)*(wristX-middleX) + (wristY-middleY)*(wristY-middleY));
            float pinch = Math3D.clamp(1f - pinchDist / Math.max(handSize * 0.65f, 0.02f), 0f, 1f);
            float palmX = (wristX + lm.get(9).x()) * 0.5f;
            float palmY = (wristY + lm.get(9).y()) * 0.5f;
            // Preview is mirrored like a selfie camera, so screen X maps directly to hand X
            float aimX = ((indexX + middleX) * 0.5f - wristX);
            float aimY = ((indexY + middleY) * 0.5f - wristY);
            float roll = (float) Math.atan2(pinkyY - indexY, pinkyX - indexX);
            boolean extended = dist(lm.get(6), lm.get(0)) > dist(lm.get(8), lm.get(0)) * 0.82f;
            boolean ads = dist(lm.get(12), lm.get(0)) > dist(lm.get(10), lm.get(0)) * 1.15f && pinch < 0.35f;
            if (pinch > 0.72f) t.openPalmGesture = false;
            else if (extended && pinch < 0.25f) t.openPalmGesture = true;

            // Assign to left/right by mirrored X position
            boolean isLeft = palmX < 0.5f;
            float[] pos = isLeft ? t.leftPos : t.rightPos;
            float[] aim = isLeft ? t.leftAim : t.rightAim;
            pos[0] = (palmX - 0.5f) * 2f;
            pos[1] = (0.5f - palmY) * 2f;
            aim[0] = aimX * 2f;
            aim[1] = aimY * 2f;
            if (isLeft) {
                t.leftPinch = pinch; t.leftAds = ads;
                t.leftConfidence = Math3D.clamp(1f - handSize * 0.3f, 0.4f, 1f);
                t.leftRoll = roll;
            } else {
                t.rightPinch = pinch; t.rightAds = ads;
                t.rightConfidence = Math3D.clamp(1f - handSize * 0.3f, 0.4f, 1f);
                t.rightRoll = roll;
            }
        }
        t.trackingActive = (t.leftConfidence + t.rightConfidence) > 0.1f;
        if (t.trackingActive) t.status = "Руки распознаны";
    }

    private static float dist(com.google.mediapipe.tasks.components.containers.NormalizedLandmark a,
                              com.google.mediapipe.tasks.components.containers.NormalizedLandmark b) {
        float dx = a.x() - b.x(), dy = a.y() - b.y();
        return (float) Math.sqrt(dx*dx + dy*dy);
    }

    static HandTracker instance;

        private void openCamera() {
        running = true;
        instance = this;
        try {
            CameraManager cm = (CameraManager) ctx.getSystemService(Context.CAMERA_SERVICE);
            String camId = null;
            if (cm != null) {
                for (String id : cm.getCameraIdList()) {
                    CameraCharacteristics cc = cm.getCameraCharacteristics(id);
                    Integer facing = cc.get(CameraCharacteristics.LENS_FACING);
                    if (facing != null && facing == CameraCharacteristics.LENS_FACING_FRONT) {
                        camId = id;
                        Integer rot = cc.get(CameraCharacteristics.SENSOR_ORIENTATION);
                        if (rot != null) sensorRotation = rot;
                        int displayRot = 0;
                        try {
                            android.view.Display disp = ((android.view.WindowManager)
                                    ctx.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay();
                            displayRot = disp.getRotation() * 90;
                        } catch (Exception ignored) {}
                        previewRotation = (sensorRotation - displayRot + 360) % 360;
                        break;
                    }
                }
            }
            if (camId == null) { status = "Фронтальная камера не найдена"; return; }
            reader = ImageReader.newInstance(W, H, android.graphics.ImageFormat.YUV_420_888, 2);
            reader.setOnImageAvailableListener(this::onFrame, handler);
            cm.openCamera(camId, new CameraDevice.StateCallback() {
                @Override public void onOpened(CameraDevice device) {
                    cameraDevice = device;
                    try {
                        final CaptureRequest.Builder req = device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
                        req.addTarget(reader.getSurface());
                        req.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
                        device.createCaptureSession(Arrays.asList(reader.getSurface()),
                                new CameraCaptureSession.StateCallback() {
                                    @Override public void onConfigured(CameraCaptureSession s) {
                                        session = s;
                                        try { s.setRepeatingRequest(req.build(), null, handler); }
                                        catch (Exception e) { Log.w(TAG, "start preview", e); }
                                    }
                                    @Override public void onConfigureFailed(CameraCaptureSession s) {
                                        status = "Ошибка камеры";
                                    }
                                }, handler);
                    } catch (Exception e) { Log.w(TAG, "open session", e); status = "Ошибка камеры"; }
                }
                @Override public void onDisconnected(CameraDevice device) { device.close(); }
                @Override public void onError(CameraDevice device, int error) { device.close(); status = "Ошибка камеры"; }
            }, handler);
        } catch (Exception e) {
            Log.w(TAG, "camera open failed", e);
            status = "Нет доступа к камере";
        }
    }

    private void onFrame(ImageReader r) {
        Image img = r.acquireLatestImage();
        if (img == null) return;
        try {
            Image.Plane[] planes = img.getPlanes();
            if (planes.length < 3) return;
            decodeYuv(planes, img.getWidth(), img.getHeight());
            rgbBitmap.setPixels(pixels, 0, W, 0, 0, W, H);
            // Rotate to upright for the model and preview
            Canvas c = new Canvas(rotBitmap);
            Matrix m = new Matrix();
            m.postScale(-1f, 1f, W * 0.5f, H * 0.5f);
            m.postRotate(previewRotation);
            c.drawBitmap(rgbBitmap, m, null);
            previewBitmap = rotBitmap;

            long ts = System.currentTimeMillis();
            if (ts <= lastTimestamp) ts = lastTimestamp + 1;
            lastTimestamp = ts;
            if (useMediaPipe && landmarker != null) {
                MPImage mp = new BitmapImageBuilder(rotBitmap).build();
                landmarker.detectAsync(mp, ts);
            } else {
                cvTrack();
            }
        } catch (Throwable t) {
            Log.w(TAG, "frame error", t);
        } finally {
            img.close();
        }
    }

    private void decodeYuv(Image.Plane[] planes, int w, int h) {
        ByteBuffer yb = planes[0].getBuffer();
        ByteBuffer ub = planes[1].getBuffer();
        ByteBuffer vb = planes[2].getBuffer();
        yb.get(yPlane, 0, Math.min(yPlane.length, yb.remaining()));
        ub.get(uPlane, 0, Math.min(uPlane.length, ub.remaining()));
        vb.get(vPlane, 0, Math.min(vPlane.length, vb.remaining()));
        int yRow = planes[0].getRowStride();
        int uRow = planes[1].getRowStride(), uStep = planes[1].getPixelStride();
        int vRow = planes[2].getRowStride(), vStep = planes[2].getPixelStride();
        for (int j = 0; j < h; j++) {
            int yBase = j * yRow;
            int uvBase = (j / 2) * uRow;
            int vvBase = (j / 2) * vRow;
            for (int i = 0; i < w; i++) {
                int y = yPlane[yBase + i] & 255;
                int u = (uPlane[uvBase + (i / 2) * uStep] & 255) - 128;
                int v = (vPlane[vvBase + (i / 2) * vStep] & 255) - 128;
                int r = (int) Math3D.clamp(y + 1.402f * v, 0f, 255f);
                int g = (int) Math3D.clamp(y - 0.344f * u - 0.714f * v, 0f, 255f);
                int b = (int) Math3D.clamp(y + 1.772f * u, 0f, 255f);
                pixels[j * w + i] = 0xFF000000 | (b << 16) | (g << 8) | r;
            }
        }
    }

    /** Lightweight YCbCr skin-blob hand detector used when the ML model is unavailable. */
    private void cvTrack() {
        int gw = 40, gh = 30;
        int[] grid = new int[gw * gh];
        int cw = W / gw, ch = H / gh;
        int count = 0, sumX = 0, sumY = 0, minX = W, maxX = 0, minY = H, maxY = 0;
        for (int gy = 0; gy < gh; gy++) {
            for (int gx = 0; gx < gw; gx++) {
                int skin = 0;
                for (int y = gy*ch; y < (gy+1)*ch; y += 2) {
                    for (int x = gx*cw; x < (gx+1)*cw; x += 2) {
                        int p = pixels[y*W + x];
                        int r = p & 255, g = (p >> 8) & 255, bl = (p >> 16) & 255;
                        if (r > 85 && g > 40 && bl > 20 && r > g * 1.15f && r > bl * 1.2f
                                && (r - Math.min(g, bl)) > 20) skin++;
                    }
                }
                if (skin > 5) {
                    grid[gy*gw + gx] = 1;
                    count++; sumX += gx; sumY += gy;
                    minX = Math.min(minX, gx); maxX = Math.max(maxX, gx);
                    minY = Math.min(minY, gy); maxY = Math.max(maxY, gy);
                }
            }
        }
        if (count < 4) {
            trackingActive = false;
            leftConfidence = rightConfidence = 0f;
            leftPinch = rightPinch = 0f;
            status = "Покажите руку в камеру";
            return;
        }
        float cx = sumX / (float) count, cy = sumY / (float) count;
        float bw = Math.max(1, maxX - minX), bh = Math.max(1, maxY - minY);
        float px = ((cx / gw) - 0.5f) * 2f;
        float py = (0.5f - (cy / gh)) * 2f;
        // Compact blob = fist/pinch, tall wide blob = open palm
        float openness = Math3D.clamp((bh / Math.max(bw, 1f) - 0.6f) * 1.6f, 0f, 1f);
        float pinch = 1f - openness;
        boolean left = px < 0f;
        float[] pos = left ? leftPos : rightPos;
        pos[0] = px; pos[1] = py;
        if (left) { leftPinch = pinch; leftConfidence = Math3D.clamp(count / 30f, 0.3f, 1f); leftAds = openness > 0.65f; }
        else { rightPinch = pinch; rightConfidence = Math3D.clamp(count / 30f, 0.3f, 1f); rightAds = openness > 0.65f; }
        openPalmGesture = openness > 0.8f;
        trackingActive = true;
        status = "CV-трекинг: рука найдена";
    }

    /** Combined trigger from either hand (max pinch). */
    float trigger() { return Math.max(leftPinch, rightPinch); }
    boolean ads() { return leftAds || rightAds; }
    boolean twoHands() { return leftConfidence > 0.3f && rightConfidence > 0.3f; }

    void stop() {
        running = false;
        started = false;
        instance = null;
        try {
            if (session != null) session.close();
            if (cameraDevice != null) cameraDevice.close();
            if (reader != null) reader.close();
            if (landmarker != null) landmarker.close();
        } catch (Exception ignored) {}
        session = null;
        cameraDevice = null;
    }
}
