package ro.solarstudios.flowcity.fvehicle.entity;

import ro.solarstudios.flowcity.fvehicle.entity.IEngineTier;

public enum EngineTier implements IEngineTier
{
    IRON(1.0f, 0.0f),
    COOPER(1.05f, 5.0f),
    GOLD(1.1f, 10.0f),
    DIAMOND(1.2f, 15.0f),
    EMERALD(1.3f, 20.0f),
    AMETHYST(1.4f, 25.0f),
    NETHERITE(1.6f, 35.0f);

    private final float accelerationMultiplier;
    private final float additionalMaxSpeed;

    private EngineTier(float accelerationMultiplier, float additionalMaxSpeed) {
        this.accelerationMultiplier = accelerationMultiplier;
        this.additionalMaxSpeed = additionalMaxSpeed;
    }

    @Override
    public float getAccelerationMultiplier() {
        return this.accelerationMultiplier;
    }

    @Override
    public float getAdditionalMaxSpeed() {
        return this.additionalMaxSpeed;
    }
}
