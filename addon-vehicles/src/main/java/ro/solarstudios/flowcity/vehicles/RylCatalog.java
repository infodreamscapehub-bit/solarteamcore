package ro.solarstudios.flowcity.vehicles;

/** Masinile RYL importate de tools/import_ryl.py (NU edita de mana: ruleaza din nou scriptul). */
public final class RylCatalog {
    private RylCatalog() {}

    public static final class Entry {
        public final String id;
        public final float width;
        public final float height;

        Entry(String id, float width, float height) {
            this.id = id;
            this.width = width;
            this.height = height;
        }
    }

    public static final Entry[] CARS = {
        new Entry("supramk4", 1.84F, 1.28F),
        new Entry("rs7", 1.58F, 1.31F),
        new Entry("w140", 1.7F, 1.28F),
        new Entry("sclass", 1.66F, 1.27F),
        new Entry("bmwe36", 1.72F, 1.3F),
        new Entry("bmwm2", 1.83F, 1.35F),
        new Entry("bmwm2pd", 1.81F, 1.41F),
        new Entry("challenger", 1.87F, 1.13F),
        new Entry("dacia1310", 1.65F, 1.3F),
        new Entry("golf", 1.77F, 1.52F),
        new Entry("gtrr34", 1.83F, 1.21F),
        new Entry("nissan_gtr", 1.58F, 1.25F),
        new Entry("silvia", 1.77F, 1.3F),
        new Entry("lexuspd", 1.68F, 1.42F),
        new Entry("loganpd_r", 1.61F, 1.5F),
        new Entry("taxi_r", 1.77F, 1.35F),
        new Entry("mrbean", 1.6F, 1.37F),
        new Entry("trawk", 1.74F, 1.58F),
        new Entry("riot", 1.7F, 1.61F),
        new Entry("police", 1.56F, 1.48F),
        new Entry("sport", 1.69F, 1.4F),
        new Entry("mysterymachine", 2.02F, 1.88F),
        new Entry("roaderd", 2.27F, 2.51F),
        new Entry("roaderp", 2.27F, 2.51F),
        new Entry("roaders", 2.27F, 2.51F)
    };
}
