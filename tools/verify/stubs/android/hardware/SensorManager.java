package android.hardware;
public class SensorManager {
  public static final int SENSOR_DELAY_GAME=1;
  public Sensor getDefaultSensor(int t){return null;}
  public boolean registerListener(SensorEventListener l,Sensor s,int r){return true;}
  public void unregisterListener(SensorEventListener l){}
  public static void getRotationMatrixFromVector(float[] R,float[] rv){}
  public static void getOrientation(float[] R,float[] v){}
}
