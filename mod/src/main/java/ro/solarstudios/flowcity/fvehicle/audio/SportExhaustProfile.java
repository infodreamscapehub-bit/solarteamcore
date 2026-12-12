package ro.solarstudios.flowcity.fvehicle.audio;

import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;

public final class SportExhaustProfile {
    public static final SportExhaustProfile HONDA_CBR_RR = new SportExhaustProfile(() -> ModSounds.ENTITY_HONDA_CBR_START.get(), () -> ModSounds.ENTITY_HONDA_CBR_IDLE.get(), () -> ModSounds.ENTITY_HONDA_CBR_LOW_MID.get(), () -> ModSounds.ENTITY_HONDA_CBR_HIGH_MID.get(), () -> ModSounds.ENTITY_HONDA_CBR_HIGH.get(), () -> ModSounds.ENTITY_HONDA_CBR_SHIFT.get(), () -> ModSounds.ENTITY_HONDA_CBR_DECEL_POP.get(), new float[]{0.25f, 0.41f, 0.57f, 0.73f, 0.88f, 1.2f}, new float[]{0.0f, 0.17f, 0.33f, 0.49f, 0.64f, 0.79f}, new float[]{0.08f, 0.44f, 0.48f, 0.52f, 0.56f, 0.6f}, 0.76f, 1.0f, 0.94f, 1.34f, 0.78f, 1.32f, 0.74f, 1.28f, 0.85f, 1.25f, new Vec3(0.0, 1.014, -1.105));
    private final Supplier<SoundEvent> startSound;
    private final Supplier<SoundEvent> idleSound;
    private final Supplier<SoundEvent> lowMidSound;
    private final Supplier<SoundEvent> highMidSound;
    private final Supplier<SoundEvent> highSound;
    private final Supplier<SoundEvent> shiftSound;
    private final Supplier<SoundEvent> decelPopSound;
    private final float[] upshiftThresholds;
    private final float[] downshiftThresholds;
    private final float[] gearRpmFloors;
    private final float riderMasterVolume;
    private final float bystanderMasterVolume;
    private final float idleMinPitch;
    private final float idleMaxPitch;
    private final float lowMidMinPitch;
    private final float lowMidMaxPitch;
    private final float highMidMinPitch;
    private final float highMidMaxPitch;
    private final float highMinPitch;
    private final float highMaxPitch;
    private final Vec3 exhaustLocalOffset;

    public SportExhaustProfile(Supplier<SoundEvent> startSound, Supplier<SoundEvent> idleSound, Supplier<SoundEvent> lowMidSound, Supplier<SoundEvent> highMidSound, Supplier<SoundEvent> highSound, Supplier<SoundEvent> shiftSound, Supplier<SoundEvent> decelPopSound, float[] upshiftThresholds, float[] downshiftThresholds, float[] gearRpmFloors, float riderMasterVolume, float bystanderMasterVolume, float idleMinPitch, float idleMaxPitch, float lowMidMinPitch, float lowMidMaxPitch, float highMidMinPitch, float highMidMaxPitch, float highMinPitch, float highMaxPitch, Vec3 exhaustLocalOffset) {
        if (upshiftThresholds.length != 0 && upshiftThresholds.length == downshiftThresholds.length && upshiftThresholds.length == gearRpmFloors.length) {
            this.startSound = startSound;
            this.idleSound = idleSound;
            this.lowMidSound = lowMidSound;
            this.highMidSound = highMidSound;
            this.highSound = highSound;
            this.shiftSound = shiftSound;
            this.decelPopSound = decelPopSound;
            this.upshiftThresholds = (float[])upshiftThresholds.clone();
            this.downshiftThresholds = (float[])downshiftThresholds.clone();
            this.gearRpmFloors = (float[])gearRpmFloors.clone();
            this.riderMasterVolume = riderMasterVolume;
            this.bystanderMasterVolume = bystanderMasterVolume;
            this.idleMinPitch = idleMinPitch;
            this.idleMaxPitch = idleMaxPitch;
            this.lowMidMinPitch = lowMidMinPitch;
            this.lowMidMaxPitch = lowMidMaxPitch;
            this.highMidMinPitch = highMidMinPitch;
            this.highMidMaxPitch = highMidMaxPitch;
            this.highMinPitch = highMinPitch;
            this.highMaxPitch = highMaxPitch;
            this.exhaustLocalOffset = exhaustLocalOffset;
            return;
        }
        throw new IllegalArgumentException("Gear arrays must be non-empty and equal length");
    }

    public SoundEvent getStartSound() {
        return this.startSound.get();
    }

    public SoundEvent getIdleSound() {
        return this.idleSound.get();
    }

    public SoundEvent getLowMidSound() {
        return this.lowMidSound.get();
    }

    public SoundEvent getHighMidSound() {
        return this.highMidSound.get();
    }

    public SoundEvent getHighSound() {
        return this.highSound.get();
    }

    public SoundEvent getShiftSound() {
        return this.shiftSound.get();
    }

    public SoundEvent getDecelPopSound() {
        return this.decelPopSound.get();
    }

    public int getGearCount() {
        return this.upshiftThresholds.length;
    }

    public float getUpshiftThreshold(int gearIndex) {
        return this.upshiftThresholds[gearIndex];
    }

    public float getDownshiftThreshold(int gearIndex) {
        return this.downshiftThresholds[gearIndex];
    }

    public float getGearRpmFloor(int gearIndex) {
        return this.gearRpmFloors[gearIndex];
    }

    public float getRiderMasterVolume() {
        return this.riderMasterVolume;
    }

    public float getBystanderMasterVolume() {
        return this.bystanderMasterVolume;
    }

    public float getIdleMinPitch() {
        return this.idleMinPitch;
    }

    public float getIdleMaxPitch() {
        return this.idleMaxPitch;
    }

    public float getLowMidMinPitch() {
        return this.lowMidMinPitch;
    }

    public float getLowMidMaxPitch() {
        return this.lowMidMaxPitch;
    }

    public float getHighMidMinPitch() {
        return this.highMidMinPitch;
    }

    public float getHighMidMaxPitch() {
        return this.highMidMaxPitch;
    }

    public float getHighMinPitch() {
        return this.highMinPitch;
    }

    public float getHighMaxPitch() {
        return this.highMaxPitch;
    }

    public Vec3 getExhaustLocalOffset() {
        return this.exhaustLocalOffset;
    }
}
