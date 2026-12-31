package android.hardware.camera2;
public abstract class CameraCaptureSession {
  public static abstract class StateCallback { public abstract void onConfigured(CameraCaptureSession s); public abstract void onConfigureFailed(CameraCaptureSession s); }
  public void setRepeatingRequest(CaptureRequest r,CameraCaptureSession.CaptureCallback cb,android.os.Handler h) throws CameraAccessException {}
  public void close(){}
  public static abstract class CaptureCallback {}
}
