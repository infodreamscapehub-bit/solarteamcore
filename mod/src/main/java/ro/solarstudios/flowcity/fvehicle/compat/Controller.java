package ro.solarstudios.flowcity.fvehicle.compat;

/** Inlocuitor pentru controllerul din modul Controllable (nefolosit). */
public final class Controller {
    private Controller() {}
    public float getLThumbStickXValue() { return 0; }
    public float getLThumbStickYValue() { return 0; }
    public float getLTriggerValue() { return 0; }
    public float getRTriggerValue() { return 0; }
    public boolean isButtonPressed(int b) { return false; }
    public States getButtonsStates() { return new States(); }

    public static final class States {
        public boolean getState(int b) { return false; }
    }
}
