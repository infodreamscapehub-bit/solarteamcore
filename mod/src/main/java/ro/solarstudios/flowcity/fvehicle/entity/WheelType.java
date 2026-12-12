package ro.solarstudios.flowcity.fvehicle.entity;

import ro.solarstudios.flowcity.fvehicle.entity.IWheelType;

public enum WheelType implements IWheelType
{
    STANDARD(0.8f, 0.8f, 0.8f),
    SPORTS(1.0f, 0.75f, 0.5f),
    RACING(1.1f, 0.7f, 0.5f),
    OFF_ROAD(0.75f, 1.0f, 0.85f),
    SNOW(0.75f, 0.85f, 0.95f),
    ALL_TERRAIN(0.85f, 0.85f, 0.85f),
    PLASTIC(0.5f, 0.5f, 0.5f),
    EGK_STAGE_1(1.0f, 1.0f, 1.0f),
    EGK_STAGE_2(1.15f, 1.15f, 1.15f),
    EGK_STAGE_3(1.3f, 1.3f, 1.3f);

    private final float roadMultiplier;
    private final float dirtMultiplier;
    private final float snowMultiplier;

    private WheelType(float roadMultiplier, float dirtMultiplier, float snowMultiplier) {
        this.roadMultiplier = roadMultiplier;
        this.dirtMultiplier = dirtMultiplier;
        this.snowMultiplier = snowMultiplier;
    }

    @Override
    public float getRoadMultiplier() {
        return this.roadMultiplier;
    }

    @Override
    public float getDirtMultiplier() {
        return this.dirtMultiplier;
    }

    @Override
    public float getSnowMultiplier() {
        return this.snowMultiplier;
    }
}
