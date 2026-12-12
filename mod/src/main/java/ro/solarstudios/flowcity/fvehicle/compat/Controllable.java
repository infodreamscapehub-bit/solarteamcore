package ro.solarstudios.flowcity.fvehicle.compat;

/** Suportul de controller (modul Controllable) nu e inclus: nu exista niciodata un controller. */
public final class Controllable {
    private Controllable() {}
    public static Controller getController() { return null; }
}
