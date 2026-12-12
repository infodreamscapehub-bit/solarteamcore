package ro.solarstudios.flowcity.fvehicle.audio;

import ro.solarstudios.flowcity.fvehicle.audio.SportExhaustProfile;
import net.minecraft.util.Mth;

public final class SportExhaustSimulator {
    private static final int STARTUP_DUCK_TICKS = 20;
    private final SportExhaustProfile profile;
    private boolean wasEngineRunning = false;
    private boolean wasThrottleHighRpm = false;
    private int gearIndex = 0;
    private float rpm = 0.0f;
    private float loadGain = 0.78f;
    private int startupTicksRemaining = 0;
    private int shiftCutTicksRemaining = 0;
    private int overrunTicksRemaining = 0;
    private int popCooldownTicks = 0;
    private int revLimiterTick = 0;

    public SportExhaustSimulator(SportExhaustProfile profile) {
        this.profile = profile;
    }

    public StepResult step(Input input) {
        float highWeight;
        float highMidWeight;
        float lowMidWeight;
        float r;
        float idleWeight;
        float powerSum;
        boolean isRevvingInPlace;
        boolean running;
        boolean bl = running = input.enginePowered() && input.hasDriver();
        if (!running) {
            this.reset();
            return StepResult.SILENT;
        }
        boolean triggerStart = false;
        if (!this.wasEngineRunning) {
            this.wasEngineRunning = true;
            this.startupTicksRemaining = 20;
            this.rpm = 0.14f;
            this.gearIndex = 0;
            triggerStart = true;
        }
        float safeMaxSpeed = Math.max(1.0f, input.maxForwardSpeed());
        float speedRatio = Mth.clamp((float)(Math.abs(input.currentSpeed()) / safeMaxSpeed), (float)0.0f, (float)1.15f);
        int maxGearIdx = this.profile.getGearCount() - 1;
        boolean triggerShift = false;
        float shiftVol = 0.0f;
        float shiftPitch = 1.0f;
        boolean triggerPop = false;
        float popVol = 0.0f;
        float popPitch = 1.0f;
        boolean bl2 = isRevvingInPlace = input.stationaryRevving() && speedRatio < 0.08f;
        if (isRevvingInPlace) {
            this.gearIndex = 0;
            ++this.revLimiterTick;
            float ceiling = input.aggressiveTier() ? 1.0f : 0.96f;
            float limiterWave = this.rpm > ceiling - 0.05f ? (float)Math.sin((double)this.revLimiterTick * 0.85) * 0.014f : 0.0f;
            float targetRpm = ceiling + limiterWave;
            float climbRate = input.aggressiveTier() ? 0.36f : 0.28f;
            this.rpm = Mth.lerp((float)climbRate, (float)this.rpm, (float)targetRpm);
            this.wasThrottleHighRpm = this.rpm >= 0.52f;
            this.overrunTicksRemaining = 0;
        } else {
            float popMinRpm;
            float targetRpm;
            this.revLimiterTick = 0;
            int prevGear = this.gearIndex;
            if (speedRatio < 0.015f) {
                this.gearIndex = 0;
            } else {
                while (this.gearIndex < maxGearIdx && speedRatio >= this.profile.getUpshiftThreshold(this.gearIndex)) {
                    ++this.gearIndex;
                }
                while (this.gearIndex > 0 && speedRatio < this.profile.getDownshiftThreshold(this.gearIndex)) {
                    --this.gearIndex;
                }
            }
            if (this.gearIndex > prevGear && input.throttleForward() && this.rpm > 0.5f) {
                triggerShift = true;
                this.shiftCutTicksRemaining = 2;
                shiftVol = input.aggressiveTier() ? 0.68f : 0.56f;
                shiftPitch = Mth.clamp((float)(0.92f + 0.04f * (float)this.gearIndex + (input.randomFloat() - 0.5f) * 0.08f), (float)0.8f, (float)1.25f);
                if (input.aggressiveTier() && input.randomFloat() > 0.62f && this.popCooldownTicks <= 0) {
                    triggerPop = true;
                    popVol = 0.44f;
                    popPitch = Mth.clamp((float)(0.95f + input.randomFloat() * 0.16f), (float)0.85f, (float)1.2f);
                    this.popCooldownTicks = 6;
                }
            } else if (this.gearIndex < prevGear && speedRatio > 0.08f) {
                this.rpm = Math.min(1.02f, this.rpm + 0.1f);
            }
            float gearLow = this.profile.getDownshiftThreshold(this.gearIndex);
            float gearHigh = Math.min(1.02f, this.profile.getUpshiftThreshold(this.gearIndex));
            float span = Math.max(0.05f, gearHigh - gearLow);
            float inGearT = Mth.clamp((float)((speedRatio - gearLow) / span), (float)0.0f, (float)1.0f);
            float floorRpm = this.profile.getGearRpmFloor(this.gearIndex);
            float ceilingRpm = input.aggressiveTier() && this.gearIndex == maxGearIdx ? 1.0f : 0.95f;
            float wheelRpm = Mth.lerp((float)inGearT, (float)floorRpm, (float)ceilingRpm);
            if (input.throttleForward()) {
                wheelRpm = Math.min(ceilingRpm, wheelRpm + (input.aggressiveTier() ? 0.04f : 0.03f));
            }
            float alpha = (targetRpm = Math.max(0.08f, wheelRpm)) > this.rpm ? (input.aggressiveTier() ? 0.24f : 0.18f) : (input.brakingOrReverse() ? 0.18f : 0.12f);
            this.rpm = Mth.lerp((float)alpha, (float)this.rpm, (float)targetRpm);
            boolean throttleOn = input.throttleForward();
            float f = popMinRpm = input.aggressiveTier() ? 0.48f : 0.55f;
            if (throttleOn) {
                if (this.rpm >= popMinRpm) {
                    this.wasThrottleHighRpm = true;
                }
                this.overrunTicksRemaining = 0;
            } else if (this.wasThrottleHighRpm) {
                this.overrunTicksRemaining = input.aggressiveTier() ? 24 : 18;
                this.wasThrottleHighRpm = false;
            }
        }
        if (this.popCooldownTicks > 0) {
            --this.popCooldownTicks;
        }
        if (!triggerPop && this.overrunTicksRemaining > 0) {
            --this.overrunTicksRemaining;
            if (this.popCooldownTicks <= 0 && this.rpm > 0.2f) {
                float popChance;
                float f = popChance = input.aggressiveTier() ? 0.3f : 0.2f;
                if (input.randomFloat() < popChance) {
                    triggerPop = true;
                    popVol = Mth.clamp((float)(0.38f + 0.34f * this.rpm + (input.aggressiveTier() ? 0.08f : 0.0f)), (float)0.32f, (float)0.8f);
                    popPitch = Mth.clamp((float)(0.86f + 0.24f * input.randomFloat()), (float)0.8f, (float)1.18f);
                    this.popCooldownTicks = input.aggressiveTier() ? 5 : 7;
                }
            }
        }
        float targetLoad = input.throttleForward() || isRevvingInPlace ? 1.0f : 0.76f;
        this.loadGain = Mth.lerp((float)0.25f, (float)this.loadGain, (float)targetLoad);
        float startupScale = 1.0f;
        if (this.startupTicksRemaining > 0) {
            --this.startupTicksRemaining;
            float progress = 1.0f - (float)this.startupTicksRemaining / 20.0f;
            startupScale = Mth.lerp((float)progress, (float)0.1f, (float)1.0f);
        }
        float shiftDuck = 1.0f;
        if (this.shiftCutTicksRemaining > 0) {
            --this.shiftCutTicksRemaining;
            shiftDuck = 0.45f;
        }
        float normScale = (powerSum = (idleWeight = 1.0f - SportExhaustSimulator.smoothstep(0.18f, 0.34f, r = Mth.clamp((float)this.rpm, (float)0.0f, (float)1.0f))) * idleWeight + (lowMidWeight = SportExhaustSimulator.smoothstep(0.16f, 0.32f, r) * (1.0f - SportExhaustSimulator.smoothstep(0.45f, 0.61f, r))) * lowMidWeight + (highMidWeight = SportExhaustSimulator.smoothstep(0.43f, 0.59f, r) * (1.0f - SportExhaustSimulator.smoothstep(0.7f, 0.86f, r))) * highMidWeight + (highWeight = SportExhaustSimulator.smoothstep(0.68f, 0.84f, r)) * highWeight) > 1.0f ? 1.0f / (float)Math.sqrt(powerSum) : 1.0f;
        float dynamicPresence = (0.82f + 0.18f * Math.min(1.0f, r)) * this.loadGain * startupScale * shiftDuck;
        float idleVol = idleWeight * normScale * (0.82f + 0.18f * this.loadGain) * startupScale * shiftDuck;
        float lowMidVol = lowMidWeight * normScale * dynamicPresence;
        float highMidVol = highMidWeight * normScale * dynamicPresence;
        float highVol = highWeight * normScale * dynamicPresence;
        float idleT = Mth.clamp((float)((r - 0.06f) / 0.28f), (float)0.0f, (float)1.0f);
        float lowMidT = Mth.clamp((float)((r - 0.16f) / 0.45f), (float)0.0f, (float)1.0f);
        float highMidT = Mth.clamp((float)((r - 0.43f) / 0.43f), (float)0.0f, (float)1.0f);
        float highT = Mth.clamp((float)((r - 0.68f) / 0.36f), (float)0.0f, (float)1.0f);
        float idlePitch = Mth.clamp((float)Mth.lerp((float)idleT, (float)this.profile.getIdleMinPitch(), (float)this.profile.getIdleMaxPitch()), (float)0.5f, (float)2.0f);
        float lowMidPitch = Mth.clamp((float)Mth.lerp((float)lowMidT, (float)this.profile.getLowMidMinPitch(), (float)this.profile.getLowMidMaxPitch()), (float)0.5f, (float)2.0f);
        float highMidPitch = Mth.clamp((float)Mth.lerp((float)highMidT, (float)this.profile.getHighMidMinPitch(), (float)this.profile.getHighMidMaxPitch()), (float)0.5f, (float)2.0f);
        float highPitch = Mth.clamp((float)Mth.lerp((float)highT, (float)this.profile.getHighMinPitch(), (float)this.profile.getHighMaxPitch()), (float)0.5f, (float)2.0f);
        return new StepResult(true, this.gearIndex + 1, r, idleVol, idlePitch, lowMidVol, lowMidPitch, highMidVol, highMidPitch, highVol, highPitch, triggerStart, triggerShift, shiftVol, shiftPitch, triggerPop, popVol, popPitch);
    }

    public void reset() {
        this.wasEngineRunning = false;
        this.wasThrottleHighRpm = false;
        this.gearIndex = 0;
        this.rpm = 0.0f;
        this.loadGain = 0.78f;
        this.startupTicksRemaining = 0;
        this.shiftCutTicksRemaining = 0;
        this.overrunTicksRemaining = 0;
        this.popCooldownTicks = 0;
        this.revLimiterTick = 0;
    }

    private static float smoothstep(float edge0, float edge1, float x) {
        float t = Mth.clamp((float)((x - edge0) / (edge1 - edge0)), (float)0.0f, (float)1.0f);
        return t * t * (3.0f - 2.0f * t);
    }

    public record Input(boolean enginePowered, boolean hasDriver, float currentSpeed, float maxForwardSpeed, boolean throttleForward, boolean brakingOrReverse, boolean stationaryRevving, boolean aggressiveTier, float randomFloat) {
    }

    public record StepResult(boolean active, int gear, float normalizedRpm, float idleVolume, float idlePitch, float lowMidVolume, float lowMidPitch, float highMidVolume, float highMidPitch, float highVolume, float highPitch, boolean triggerStart, boolean triggerShift, float shiftVolume, float shiftPitch, boolean triggerDecelPop, float decelPopVolume, float decelPopPitch) {
        public static final StepResult SILENT = new StepResult(false, 1, 0.0f, 0.0f, 1.0f, 0.0f, 1.0f, 0.0f, 1.0f, 0.0f, 1.0f, false, false, 0.0f, 1.0f, false, 0.0f, 1.0f);
    }
}
