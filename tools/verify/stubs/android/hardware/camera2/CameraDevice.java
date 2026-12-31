package android.hardware.camera2;
public abstract class CameraDevice {
  public static final int TEMPLATE_PREVIEW=1;
  public static abstract class StateCallback { public abstract void onOpened(CameraDevice d); public abstract void onDisconnected(CameraDevice d); public abstract void onError(CameraDevice d,int e); }
  public CaptureRequest.Builder createCaptureRequest(int t) throws CameraAccessException {return null;}
  public void createCaptureSession(java.util.List<android.view.Surface> o, CameraCaptureSession.StateCallback cb, android.os.Handler h) throws CameraAccessException {}
  public void close(){}
}
