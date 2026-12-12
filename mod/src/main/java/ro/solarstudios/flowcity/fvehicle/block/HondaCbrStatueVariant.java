package ro.solarstudios.flowcity.fvehicle.block;

public enum HondaCbrStatueVariant {
    HONDA("honda", "Honda Tricolor"),
    REDBULL("redbull", "Red Bull"),
    HRC("hrc", "HRC"),
    EGK("egk", "EGK"),
    R1("r1", "R1"),
    SHARK("shark", "Shark"),
    MONSTER("monster", "Monster"),
    HELL("hell", "Hell"),
    CHRISTMAS("christmas", "Craciun");

    private final String id;
    private final String displayName;

    private HondaCbrStatueVariant(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    public String getId() {
        return this.id;
    }

    public String getBlockId() {
        return "honda_cbr_statue_" + this.id;
    }

    public String getDisplayName() {
        return this.displayName;
    }
}
