package android.content;
public class Context {
  public static final int MODE_PRIVATE=0;
  public static final String AUDIO_SERVICE="audio", INPUT_SERVICE="input", SENSOR_SERVICE="sensor", CAMERA_SERVICE="camera", WINDOW_SERVICE="window";
  public Object getSystemService(String n){return null;}
  public SharedPreferences getSharedPreferences(String n,int m){return null;}
  public android.content.res.AssetManager getAssets(){return null;}
}
