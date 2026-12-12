package ro.solarstudios.flowcity.egk.jobs.hoteon.block;

import net.minecraft.util.StringRepresentable;

public enum AntennaType implements StringRepresentable
{
    WIRE("wire"),
    CPU("cpu"),
    HDD("hdd"),
    COIL("coil"),
    BATTERY("battery");

    private final String name;

    private AntennaType(String name) {
        this.name = name;
    }

    public String getSerializedName() {
        return this.name;
    }
}
