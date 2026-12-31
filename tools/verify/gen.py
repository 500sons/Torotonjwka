import os
base=os.path.join(os.path.dirname(__file__),'stubs')
def w(path, content):
    full=os.path.join(base,path)
    os.makedirs(os.path.dirname(full),exist_ok=True)
    open(full,'w').write(content)
def cls(path,name,body):
    pkg=os.path.dirname(path).replace('/','.')
    w(path+'/'+name+'.java',f'package {pkg};\npublic class {name} {{\n{body}\n}}\n')

w('android/Manifest.java','package android; public final class Manifest { public static final class permission { public static final String CAMERA="android.permission.CAMERA"; } }')
w('android/content/Context.java','''package android.content;
public class Context {
  public static final int MODE_PRIVATE=0;
  public static final String AUDIO_SERVICE="audio", INPUT_SERVICE="input", SENSOR_SERVICE="sensor", CAMERA_SERVICE="camera", WINDOW_SERVICE="window";
  public Object getSystemService(String n){return null;}
  public SharedPreferences getSharedPreferences(String n,int m){return null;}
  public android.content.res.AssetManager getAssets(){return null;}
}
''')
w('android/content/SharedPreferences.java','''package android.content;
public interface SharedPreferences {
  boolean getBoolean(String k,boolean d); int getInt(String k,int d); float getFloat(String k,float d); Editor edit();
  interface Editor { Editor putBoolean(String k,boolean v); Editor putInt(String k,int v); Editor putFloat(String k,float v); Editor putString(String k,String v); void apply(); }
}
''')
w('android/content/pm/PackageManager.java','package android.content.pm; public class PackageManager { public static final int PERMISSION_GRANTED=0; }')
w('android/content/res/AssetManager.java','package android.content.res; public class AssetManager { public String[] list(String p){return null;} }')
w('android/os/Bundle.java','package android.os; public class Bundle {}')
w('android/os/Looper.java','package android.os; public class Looper {}')
w('android/os/Handler.java','package android.os; public class Handler { public Handler(){} public Handler(Looper l){} public boolean post(java.lang.Runnable r){return true;} }')
w('android/os/HandlerThread.java','package android.os; public class HandlerThread extends java.lang.Thread { public HandlerThread(String n){super(n);} public Looper getLooper(){return new Looper();} public boolean quitSafely(){return true;} }')
w('android/util/Log.java','package android.util; public class Log { public static int e(String t,String m){return 0;} public static int e(String t,String m,Throwable tr){return 0;} public static int w(String t,String m){return 0;} public static int w(String t,String m,Throwable tr){return 0;} public static int i(String t,String m){return 0;} }')
w('android/graphics/Bitmap.java','package android.graphics; public class Bitmap { public enum Config { ARGB_8888, RGB_565 } public static Bitmap createBitmap(int w,int h,Config c){return new Bitmap();} public void setPixels(int[] p,int off,int stride,int x,int y,int w,int h){} }')
w('android/graphics/Canvas.java','''package android.graphics;
public class Canvas {
  public Canvas(){} public Canvas(Bitmap b){}
  public void drawColor(int c){}
  public void drawBitmap(Bitmap b, Matrix m, Paint p){}
  public void drawBitmap(Bitmap b, android.graphics.Rect src, android.graphics.Rect dst, Paint p){}
  public void drawCircle(float cx,float cy,float r,Paint p){}
  public void drawLine(float x1,float y1,float x2,float y2,Paint p){}
  public void drawRect(float l,float t,float r,float b,Paint p){}
  public void drawText(String s,float x,float y,Paint p){}
}
''')
w('android/graphics/Rect.java','package android.graphics; public class Rect { public Rect(){} public Rect(int l,int t,int r,int b){} }')
w('android/graphics/Color.java','package android.graphics; public class Color { public static final int WHITE=0xFFFFFFFF, BLACK=0xFF000000, TRANSPARENT=0; public static int argb(int a,int r,int g,int b){return 0;} public static int parseColor(String s){return 0;} }')
w('android/graphics/Matrix.java','package android.graphics; public class Matrix { public void postRotate(float d){} public void postScale(float sx,float sy,float px,float py){} }')
w('android/graphics/Paint.java','''package android.graphics;
public class Paint {
  public static final int ANTI_ALIAS_FLAG=1;
  public enum Style { FILL, STROKE }
  public enum Align { LEFT, CENTER, RIGHT }
  public Paint(){} public Paint(int f){}
  public void setStyle(Style s){} public void setColor(int c){} public void setStrokeWidth(float w){}
  public void setTextSize(float s){} public void setTextAlign(Align a){}
}
''')
w('android/graphics/drawable/GradientDrawable.java','package android.graphics.drawable; public class GradientDrawable { public void setColor(int c){} public void setCornerRadius(float r){} public void setStroke(int w,int c){} }')
w('android/hardware/Sensor.java','package android.hardware; public class Sensor { public static final int TYPE_ROTATION_VECTOR=11; public int getType(){return 0;} }')
w('android/hardware/SensorEvent.java','package android.hardware; public class SensorEvent { public Sensor sensor; public float[] values; }')
w('android/hardware/SensorEventListener.java','package android.hardware; public interface SensorEventListener { void onSensorChanged(SensorEvent e); void onAccuracyChanged(Sensor s,int a); }')
w('android/hardware/SensorManager.java','''package android.hardware;
public class SensorManager {
  public static final int SENSOR_DELAY_GAME=1;
  public Sensor getDefaultSensor(int t){return null;}
  public boolean registerListener(SensorEventListener l,Sensor s,int r){return true;}
  public void unregisterListener(SensorEventListener l){}
  public static void getRotationMatrixFromVector(float[] R,float[] rv){}
  public static void getOrientation(float[] R,float[] v){}
}
''')
w('android/hardware/camera2/CameraCharacteristics.java','''package android.hardware.camera2;
public class CameraCharacteristics {
  public static final android.hardware.camera2.utils.Key<Integer> LENS_FACING=null;
  public static final android.hardware.camera2.utils.Key<Integer> SENSOR_ORIENTATION=null;
  public static final int LENS_FACING_FRONT=1;
  public <T> T get(android.hardware.camera2.utils.Key<T> k){return null;}
}
''')
w('android/hardware/camera2/utils/Key.java','package android.hardware.camera2.utils; public class Key<T> {}')
w('android/hardware/camera2/CameraAccessException.java','package android.hardware.camera2; public class CameraAccessException extends Exception {}')
w('android/hardware/camera2/CameraDevice.java','''package android.hardware.camera2;
public abstract class CameraDevice {
  public static final int TEMPLATE_PREVIEW=1;
  public static abstract class StateCallback { public abstract void onOpened(CameraDevice d); public abstract void onDisconnected(CameraDevice d); public abstract void onError(CameraDevice d,int e); }
  public CaptureRequest.Builder createCaptureRequest(int t) throws CameraAccessException {return null;}
  public void createCaptureSession(java.util.List<android.view.Surface> o, CameraCaptureSession.StateCallback cb, android.os.Handler h) throws CameraAccessException {}
  public void close(){}
}
''')
w('android/hardware/camera2/CameraCaptureSession.java','''package android.hardware.camera2;
public abstract class CameraCaptureSession {
  public static abstract class StateCallback { public abstract void onConfigured(CameraCaptureSession s); public abstract void onConfigureFailed(CameraCaptureSession s); }
  public void setRepeatingRequest(CaptureRequest r,CameraCaptureSession.CaptureCallback cb,android.os.Handler h) throws CameraAccessException {}
  public void close(){}
  public static abstract class CaptureCallback {}
}
''')
w('android/hardware/camera2/CameraManager.java','''package android.hardware.camera2;
public class CameraManager {
  public String[] getCameraIdList() throws CameraAccessException {return null;}
  public CameraCharacteristics getCameraCharacteristics(String id) throws CameraAccessException {return null;}
  public void openCamera(String id,CameraDevice.StateCallback cb,android.os.Handler h) throws CameraAccessException {}
}
''')
w('android/hardware/camera2/CaptureRequest.java','''package android.hardware.camera2;
public class CaptureRequest {
  public static final android.hardware.camera2.utils.Key<Integer> CONTROL_AF_MODE=null;
  public static final int CONTROL_AF_MODE_CONTINUOUS_PICTURE=4;
  public static class Builder { public void addTarget(android.view.Surface s){} public void set(android.hardware.camera2.utils.Key<Integer> k,int v){} public CaptureRequest build(){return new CaptureRequest();} }
}
''')
w('android/view/Surface.java','package android.view; public class Surface {}')
w('android/view/Display.java','package android.view; public class Display { public int getRotation(){return 1;} }')
w('android/view/WindowManager.java','package android.view; public class WindowManager { public static class LayoutParams { public static final int FLAG_FULLSCREEN=1024,FLAG_KEEP_SCREEN_ON=128; } public Display getDefaultDisplay(){return new Display();} }')
w('android/view/Window.java','package android.view; public class Window { public void setFlags(int f,int m){} public void addFlags(int f){} public View getDecorView(){return new View(null);} }')
w('android/media/Image.java','''package android.media;
public class Image {
  public static class Plane { public java.nio.ByteBuffer getBuffer(){return null;} public int getRowStride(){return 0;} public int getPixelStride(){return 1;} }
  public Plane[] getPlanes(){return null;} public int getWidth(){return 0;} public int getHeight(){return 0;} public void close(){}
}
''')
w('android/media/ImageReader.java','''package android.media;
public class ImageReader {
  public static ImageReader newInstance(int w,int h,int f,int m){return new ImageReader();}
  public void setOnImageAvailableListener(OnImageAvailableListener l,android.os.Handler h){}
  public Image acquireLatestImage(){return null;} public android.view.Surface getSurface(){return null;} public void close(){}
  public interface OnImageAvailableListener { void onImageAvailable(ImageReader r); }
}
''')
w('android/graphics/ImageFormat.java','package android.graphics; public class ImageFormat { public static final int YUV_420_888=35; }')
w('android/media/AudioManager.java','package android.media; public class AudioManager { public static final int STREAM_MUSIC=3; public static final String PROPERTY_OUTPUT_SAMPLE_RATE="x"; public String getProperty(String k){return null;} }')
w('android/media/AudioFormat.java','package android.media; public class AudioFormat { public static final int CHANNEL_OUT_MONO=4, CHANNEL_OUT_STEREO=12, ENCODING_PCM_16BIT=2; }')
w('android/media/AudioTrack.java','''package android.media;
public class AudioTrack {
  public static final int MODE_STATIC=0;
  public AudioTrack(int stream,int sr,int ch,int enc,int size,int mode){}
  public void stop(){} public void release(){} public void setVolume(float v){}
  public int write(short[] b,int off,int size){return size;} public void play(){}
}
''')
consts='''GL_DEPTH_TEST=2929; GL_LEQUAL=515; GL_CULL_FACE=2884; GL_BACK=1029; GL_FRONT=1028;
GL_COLOR_BUFFER_BIT=16384; GL_DEPTH_BUFFER_BIT=256; GL_BLEND=3042; GL_SRC_ALPHA=770;
GL_ONE=1; GL_ONE_MINUS_SRC_ALPHA=771; GL_TRIANGLES=4; GL_TRIANGLE_STRIP=5;
GL_FLOAT=5126; GL_UNSIGNED_INT=5125; GL_ARRAY_BUFFER=34962; GL_ELEMENT_ARRAY_BUFFER=34963;
GL_STATIC_DRAW=35044; GL_DYNAMIC_DRAW=35048; GL_TEXTURE_2D=3553; GL_RGBA=6408;
GL_UNSIGNED_BYTE=5121; GL_REPEAT=10497; GL_CLAMP_TO_EDGE=33071; GL_LINEAR=9729;
GL_NEAREST=9728; GL_TEXTURE_WRAP_S=10242; GL_TEXTURE_WRAP_T=10243;
GL_TEXTURE_MIN_FILTER=10241; GL_TEXTURE_MAG_FILTER=10240; GL_FRAMEBUFFER=36160;
GL_RENDERBUFFER=36161; GL_DEPTH_COMPONENT24=33190; GL_DEPTH_COMPONENT=6402;
GL_DEPTH_ATTACHMENT=36096; GL_COLOR_ATTACHMENT0=36064; GL_DEPTH_COMPONENT16=33189;
GL_NONE=0; GL_VERTEX_SHADER=35633; GL_FRAGMENT_SHADER=35632; GL_COMPILE_STATUS=35713;
GL_LINK_STATUS=35714; GL_TEXTURE0=33984; GL_SCISSOR_TEST=3089;
'''
methods='''public static void glEnable(int c){} public static void glDisable(int c){}
public static void glDepthFunc(int f){} public static void glCullFace(int f){}
public static void glClearColor(float r,float g,float b,float a){} public static void glClear(int m){}
public static void glViewport(int x,int y,int w,int h){} public static void glScissor(int x,int y,int w,int h){}
public static void glBlendFunc(int s,int d){} public static void glDepthMask(boolean b){}
public static void glDrawElements(int mode,int count,int type,int off){}
public static void glDrawArrays(int mode,int first,int count){}
public static void glBindBuffer(int t,int b){} public static void glBufferData(int t,int sz,java.nio.Buffer d,int u){}
public static void glGenBuffers(int n,int[] ids,int off){} public static void glDeleteBuffers(int n,int[] ids,int off){}
public static void glEnableVertexAttribArray(int i){} public static void glDisableVertexAttribArray(int i){}
public static void glVertexAttribPointer(int i,int sz,int t,boolean n,int stride,int off){}
public static int glCreateShader(int t){return 1;} public static void glShaderSource(int s,String src){}
public static void glCompileShader(int s){} public static void glGetShaderiv(int s,int p,int[] o,int off){}
public static String glGetShaderInfoLog(int s){return "";} public static void glDeleteShader(int s){}
public static int glCreateProgram(){return 1;} public static void glAttachShader(int p,int s){}
public static void glLinkProgram(int p){} public static void glGetProgramiv(int p,int k,int[] o,int off){}
public static String glGetProgramInfoLog(int p){return "";} public static void glUseProgram(int p){}
public static int glGetUniformLocation(int p,String n){return 0;} public static int glGetAttribLocation(int p,String n){return 0;}
public static void glUniformMatrix4fv(int loc,int n,boolean t,float[] v,int off){}
public static void glUniform1i(int loc,int v){} public static void glUniform1f(int loc,float v){}
public static void glUniform2f(int loc,float a,float b){} public static void glUniform3f(int loc,float a,float b,float c){}
public static void glUniform3fv(int loc,int n,float[] v,int off){}
public static void glGenTextures(int n,int[] ids,int off){} public static void glDeleteTextures(int n,int[] ids,int off){}
public static void glBindTexture(int t,int tex){} public static void glTexImage2D(int t,int l,int ifmt,int w,int h,int b,int fmt,int type,java.nio.Buffer d){}
public static void glTexParameteri(int t,int p,int v){} public static void glActiveTexture(int t){}
public static void glGenFramebuffers(int n,int[] ids,int off){} public static void glDeleteFramebuffers(int n,int[] ids,int off){}
public static void glBindFramebuffer(int t,int f){}
public static void glFramebufferTexture2D(int t,int a,int tt,int tex,int l){}
public static void glGenRenderbuffers(int n,int[] ids,int off){} public static void glBindRenderbuffer(int t,int r){}
public static void glRenderbufferStorage(int t,int f,int w,int h){}
public static void glFramebufferRenderbuffer(int t,int a,int rt,int r){}
public static void glDrawBuffers(int n,int[] b,int off){} public static void glReadBuffer(int m){}
'''
w('android/opengl/GLES30.java','package android.opengl; public class GLES30 {\n'+''.join('  public static final int '+c.strip()+';\n' for c in consts.split(';') if c.strip())+methods+'\n}\n')
w('android/opengl/GLES20.java','package android.opengl; public class GLES20 { public static void glBufferSubData(int t,int off,int size,java.nio.Buffer d){} }')
w('android/opengl/GLUtils.java','package android.opengl; public class GLUtils { public static void texImage2D(int t,int l,android.graphics.Bitmap b,int b2){} public static void texSubImage2D(int t,int l,int x,int y,android.graphics.Bitmap b){} }')
w('android/opengl/GLSurfaceView.java','''package android.opengl;
public class GLSurfaceView extends android.view.View {
  public static final int RENDERMODE_CONTINUOUSLY=1;
  public interface Renderer { void onSurfaceCreated(javax.microedition.khronos.opengles.GL10 gl,javax.microedition.khronos.egl.EGLConfig c); void onSurfaceChanged(javax.microedition.khronos.opengles.GL10 gl,int w,int h); void onDrawFrame(javax.microedition.khronos.opengles.GL10 gl); }
  public GLSurfaceView(android.content.Context c){super(c);}
  public void setEGLContextClientVersion(int v){} public void setPreserveEGLContextOnPause(boolean b){}
  public void setRenderer(Renderer r){} public void setRenderMode(int m){}
  public void onPause(){} public void onResume(){} public void queueEvent(java.lang.Runnable r){}
}
''')
w('javax/microedition/khronos/egl/EGLConfig.java','package javax.microedition.khronos.egl; public interface EGLConfig {}')
w('javax/microedition/khronos/opengles/GL10.java','package javax.microedition.khronos.opengles; public interface GL10 {}')
w('android/hardware/input/InputManager.java','''package android.hardware.input;
public class InputManager {
  public interface InputDeviceListener { void onInputDeviceAdded(int d); void onInputDeviceRemoved(int d); void onInputDeviceChanged(int d); }
  public int[] getInputDeviceIds(){return new int[0];}
  public android.view.InputDevice getInputDevice(int id){return null;}
  public void registerInputDeviceListener(InputDeviceListener l,android.os.Handler h){}
  public void unregisterInputDeviceListener(InputDeviceListener l){}
}
''')
w('android/view/Gravity.java','package android.view; public class Gravity { public static final int TOP=48,BOTTOM=80,LEFT=3,RIGHT=5,CENTER=17,CENTER_HORIZONTAL=1,CENTER_VERTICAL=16; }')
w('android/view/InputDevice.java','package android.view; public class InputDevice { public static final int SOURCE_GAMEPAD=1024, SOURCE_JOYSTICK=16777232; public int getSources(){return 0;} public String getName(){return "";} }')
w('android/view/KeyEvent.java','''package android.view;
public class KeyEvent {
  public static final int KEYCODE_BUTTON_A=96,KEYCODE_BUTTON_B=97,KEYCODE_BUTTON_C=98,KEYCODE_BUTTON_X=99,
    KEYCODE_BUTTON_Y=100,KEYCODE_BUTTON_Z=101,KEYCODE_BUTTON_L1=102,KEYCODE_BUTTON_R1=103,KEYCODE_BUTTON_L2=104,
    KEYCODE_BUTTON_R2=105,KEYCODE_BUTTON_THUMBL=106,KEYCODE_BUTTON_THUMBR=107,KEYCODE_BUTTON_START=108,
    KEYCODE_BUTTON_SELECT=109,KEYCODE_BUTTON_MODE=110,KEYCODE_DPAD_UP=19,KEYCODE_DPAD_DOWN=20,
    KEYCODE_DPAD_LEFT=21,KEYCODE_DPAD_RIGHT=22,KEYCODE_W=51,KEYCODE_S=47,KEYCODE_A=29,KEYCODE_D=32,
    KEYCODE_SPACE=62,KEYCODE_R=45,KEYCODE_SHIFT_LEFT=59,KEYCODE_C=31,KEYCODE_ENTER=66,KEYCODE_ESCAPE=111,
    KEYCODE_TAB=61,KEYCODE_Q=45,KEYCODE_E=33,KEYCODE_F=40,KEYCODE_Z=54,KEYCODE_X=52,
    KEYCODE_1=8,KEYCODE_2=9,KEYCODE_3=10,KEYCODE_4=11,KEYCODE_5=12,KEYCODE_6=13,KEYCODE_7=14,KEYCODE_8=15,KEYCODE_9=16;
}
''')
w('android/view/MotionEvent.java','''package android.view;
public class MotionEvent {
  public static final int ACTION_DOWN=0,ACTION_UP=1,ACTION_MOVE=2,ACTION_CANCEL=3,ACTION_POINTER_DOWN=5,ACTION_POINTER_UP=6;
  public static final int AXIS_X=0,AXIS_Y=1,AXIS_Z=11,AXIS_RZ=14,AXIS_RX=12,AXIS_RY=13,
    AXIS_LTRIGGER=17,AXIS_RTRIGGER=18,AXIS_HAT_X=15,AXIS_HAT_Y=16,AXIS_BRAKE=23,AXIS_GAS=22;
  public static final int SOURCE_JOYSTICK=16777232,SOURCE_GAMEPAD=1024;
  public int getAction(){return 0;} public int getActionMasked(){return 0;} public int getActionIndex(){return 0;}
  public int getPointerId(int i){return 0;} public int getPointerCount(){return 1;}
  public float getX(){return 0;} public float getY(){return 0;} public float getX(int i){return 0;} public float getY(int i){return 0;}
  public float getAxisValue(int a){return 0;} public int getSource(){return 0;}
}
''')
w('android/view/View.java','''package android.view;
public class View {
  public static final int VISIBLE=0, INVISIBLE=4, GONE=8;
  public interface OnTouchListener { boolean onTouch(View v, MotionEvent e); }
  public View(android.content.Context c){}
  public void setBackgroundColor(int c){} public void setBackground(android.graphics.drawable.GradientDrawable d){}
  public void setPadding(int l,int t,int r,int b){}
  public void setVisibility(int v){} public void invalidate(){}
  public void setLayoutParams(ViewGroup.LayoutParams p){} public void setOnTouchListener(OnTouchListener l){}
  public boolean onTouchEvent(MotionEvent e){return false;} protected void onDraw(android.graphics.Canvas c){}
  public int getWidth(){return 0;} public int getHeight(){return 0;} public android.content.Context getContext(){return null;}
}
''')
w('android/view/ViewGroup.java','''package android.view;
public class ViewGroup extends View {
  public static class LayoutParams { public static final int MATCH_PARENT=-1,WRAP_CONTENT=-2; public LayoutParams(int w,int h){} }
  public ViewGroup(android.content.Context c){super(c);}
  public void addView(View v){} public void addView(View v,LayoutParams p){} public void removeAllViews(){}
}
''')
w('android/widget/TextView.java','''package android.widget;
public class TextView extends android.view.View {
  public TextView(android.content.Context c){super(c);}
  public void setText(CharSequence t){} public void setTextColor(int c){} public void setTextSize(float s){}
  public void setGravity(int g){} public void setPadding(int l,int t,int r,int b){}
}
''')
w('android/widget/Button.java','''package android.widget;
public class Button extends TextView {
  public Button(android.content.Context c){super(c);}
  public void setAllCaps(boolean b){} public void setBackground(android.graphics.drawable.GradientDrawable d){}
  public interface OnClickListener { void onClick(android.view.View v); }
  public void setOnClickListener(OnClickListener l){}
}
''')
w('android/widget/FrameLayout.java','''package android.widget;
public class FrameLayout extends android.view.ViewGroup {
  public static class LayoutParams extends android.view.ViewGroup.LayoutParams {
    public int gravity; public LayoutParams(int w,int h){super(w,h);} public LayoutParams(int w,int h,int g){super(w,h);gravity=g;}
    public void setMargins(int l,int t,int r,int b){}
  }
  public FrameLayout(android.content.Context c){super(c);}
}
''')
w('android/widget/LinearLayout.java','''package android.widget;
public class LinearLayout extends android.view.ViewGroup {
  public static final int VERTICAL=1,HORIZONTAL=0;
  public static class LayoutParams extends android.view.ViewGroup.LayoutParams { public LayoutParams(int w,int h){super(w,h);} public LayoutParams(int w,int h,float weight){super(w,h);} }
  public LinearLayout(android.content.Context c){super(c);}
  public void setOrientation(int o){} public void setGravity(int g){}
}
''')
w('android/widget/ScrollView.java','''package android.widget;
public class ScrollView extends android.view.ViewGroup {
  public static class LayoutParams extends android.view.ViewGroup.LayoutParams { public LayoutParams(int w,int h){super(w,h);} public LayoutParams(int w,int h,int g){super(w,h);} }
  public ScrollView(android.content.Context c){super(c);}
}
''')
w('android/widget/SeekBar.java','''package android.widget;
public class SeekBar extends android.view.View {
  public interface OnSeekBarChangeListener { void onProgressChanged(SeekBar s,int p,boolean f); void onStartTrackingTouch(SeekBar s); void onStopTrackingTouch(SeekBar s); }
  public SeekBar(android.content.Context c){super(c);}
  public void setMax(int m){} public void setProgress(int p){} public void setOnSeekBarChangeListener(OnSeekBarChangeListener l){}
}
''')
w('android/widget/Toast.java','''package android.widget;
public class Toast { public static final int LENGTH_SHORT=0,LENGTH_LONG=1;
  public static Toast makeText(android.content.Context c,CharSequence t,int d){return new Toast();} public void show(){}
}
''')
w('android/app/Activity.java','''package android.app;
public class Activity extends android.content.Context {
  protected void onCreate(android.os.Bundle b){} protected void onPause(){} protected void onResume(){} protected void onDestroy(){}
  public void setContentView(android.view.View v){} public android.view.Window getWindow(){return new android.view.Window();}
  public void requestPermissions(String[] p,int req){} public void onRequestPermissionsResult(int req,String[] p,int[] g){}
  public boolean onKeyDown(int c,android.view.KeyEvent e){return false;} public boolean onKeyUp(int c,android.view.KeyEvent e){return false;}
  public boolean onGenericMotionEvent(android.view.MotionEvent e){return false;}
  public int checkSelfPermission(String p){return 0;} public void runOnUiThread(java.lang.Runnable r){}
}
''')
# MediaPipe 0.10.14 exact API
w('com/google/mediapipe/framework/image/MPImage.java','package com.google.mediapipe.framework.image; public class MPImage {}')
w('com/google/mediapipe/framework/image/BitmapImageBuilder.java','package com.google.mediapipe.framework.image; public class BitmapImageBuilder { public BitmapImageBuilder(android.graphics.Bitmap b){} public MPImage build(){return new MPImage();} }')
w('com/google/mediapipe/tasks/core/BaseOptions.java','package com.google.mediapipe.tasks.core; public class BaseOptions { public static class Builder { public Builder setModelAssetPath(String p){return this;} public BaseOptions build(){return new BaseOptions();} } public static Builder builder(){return new Builder();} }')
w('com/google/mediapipe/tasks/vision/core/RunningMode.java','package com.google.mediapipe.tasks.vision.core; public enum RunningMode { IMAGE, VIDEO, LIVE_STREAM }')
w('com/google/mediapipe/tasks/components/containers/NormalizedLandmark.java','package com.google.mediapipe.tasks.components.containers; public class NormalizedLandmark { public float x(){return 0;} public float y(){return 0;} public float z(){return 0;} }')
w('com/google/mediapipe/tasks/vision/handlandmarker/HandLandmarkerResult.java','package com.google.mediapipe.tasks.vision.handlandmarker; import java.util.List; public class HandLandmarkerResult { public List<List<com.google.mediapipe.tasks.components.containers.NormalizedLandmark>> landmarks(){return null;} }')
w('com/google/mediapipe/tasks/vision/handlandmarker/HandLandmarker.java','''package com.google.mediapipe.tasks.vision.handlandmarker;
import com.google.mediapipe.tasks.core.BaseOptions; import com.google.mediapipe.tasks.vision.core.RunningMode;
import com.google.mediapipe.framework.image.MPImage; import android.content.Context; import java.io.IOException;
public class HandLandmarker {
  public interface ResultListener<T,U> { void onResult(T r,U u); }
  public interface ErrorListener { void onError(RuntimeException e); }
  public static class HandLandmarkerOptions {
    public static Builder builder(){return new Builder();}
    public static class Builder {
      public Builder setBaseOptions(BaseOptions b){return this;}
      public Builder setRunningMode(RunningMode m){return this;}
      public Builder setNumHands(int n){return this;}
      public Builder setMinHandDetectionConfidence(float f){return this;}
      public Builder setMinHandPresenceConfidence(float f){return this;}
      public Builder setMinTrackingConfidence(float f){return this;}
      public Builder setResultListener(ResultListener<HandLandmarkerResult,MPImage> l){return this;}
      public Builder setErrorListener(ErrorListener l){return this;}
      public HandLandmarkerOptions build(){return new HandLandmarkerOptions();}
    }
  }
  public static HandLandmarker createFromOptions(Context c,HandLandmarkerOptions o) throws IOException {return new HandLandmarker();}
  public void detectAsync(MPImage img,long ts){}
  public void close(){}
}
''')
print('stubs ok')
