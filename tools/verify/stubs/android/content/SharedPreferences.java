package android.content;
public interface SharedPreferences {
  boolean getBoolean(String k,boolean d); int getInt(String k,int d); float getFloat(String k,float d); Editor edit();
  interface Editor { Editor putBoolean(String k,boolean v); Editor putInt(String k,int v); Editor putFloat(String k,float v); Editor putString(String k,String v); void apply(); }
}
