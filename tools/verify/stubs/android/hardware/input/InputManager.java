package android.hardware.input;
public class InputManager {
  public interface InputDeviceListener { void onInputDeviceAdded(int d); void onInputDeviceRemoved(int d); void onInputDeviceChanged(int d); }
  public int[] getInputDeviceIds(){return new int[0];}
  public android.view.InputDevice getInputDevice(int id){return null;}
  public void registerInputDeviceListener(InputDeviceListener l,android.os.Handler h){}
  public void unregisterInputDeviceListener(InputDeviceListener l){}
}
