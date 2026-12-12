package ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars;

import ro.solarstudios.flowcity.fvehicle.audio.SportExhaustProfile;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.MotorcycleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

public class HondaCbrRrEntity
extends MotorcycleEntity {
    public static final ResourceLocation ENTITY_ID = new ResourceLocation("fvehicle", "honda_cbr_rr");
    public static final ResourceLocation NETHERITE_SMALL_ENGINE_ID = new ResourceLocation("fvehicle", "netherite_small_engine");
    public static final float NETHERITE_SMALL_ENGINE_TOP_SPEED = 210.0f;
    public static final int DEFAULT_COLOR = 15603239;
    public static final int CHRISTMAS_LIVERY_COLOR = 1320989;
    public static final int REDBULL_LIVERY_COLOR = 663117;
    public static final int HRC_LIVERY_COLOR = 1706766;
    public static final int EGK_LIVERY_COLOR = 2497285;
    public static final int R1_LIVERY_COLOR = 2361611;
    public static final int SHARK_LIVERY_COLOR = 1968140;
    public static final int MONSTER_LIVERY_COLOR = 665104;
    public static final int HELL_LIVERY_COLOR = 2819851;
    public static final MotorcycleEntity.HandlingProfile HANDLING_PROFILE = new MotorcycleEntity.HandlingProfile(10, 42, 0.65f, 1.6f, 0.75f, 88.0f, 65.0f, 0.085f, 28.0f, 78.0f, 140.0f, 70.0f, 0.26f);

    public static boolean isSpecialLiveryColor(int rgbColor) {
        int masked = rgbColor & 0xFFFFFF;
        return masked == 1320989 || masked == 663117 || masked == 1706766 || masked == 2497285 || masked == 2361611 || masked == 1968140 || masked == 665104 || masked == 2819851;
    }

    public HondaCbrRrEntity(EntityType<? extends HondaCbrRrEntity> type, Level worldIn) {
        super(type, worldIn);
        this.setMaxSpeed(78.0f);
        this.setAccelerationSpeed(1.95f);
        this.setFuelCapacity(20000.0f);
        this.setFuelConsumption(0.35f);
        this.setMaxUpStep(1.0f);
        this.setColor(15603239);
    }

    @Override
    protected MotorcycleEntity.HandlingProfile getHandlingProfile() {
        return HANDLING_PROFILE;
    }

    public static boolean isNetheriteSmallEngine(@Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        if (ModItems.NETHERITE_SMALL_ENGINE.isPresent()) {
            return stack.is((Item)ModItems.NETHERITE_SMALL_ENGINE.get());
        }
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return NETHERITE_SMALL_ENGINE_ID.equals(key);
    }

    public static boolean isNetheriteSmallEngineId(@Nullable String itemId) {
        return NETHERITE_SMALL_ENGINE_ID.toString().equals(itemId);
    }

    public boolean hasNetheriteSmallEngine() {
        return HondaCbrRrEntity.isNetheriteSmallEngine(this.getEngineStack());
    }

    public static float getAccelerationTierMultiplierForSpeed(float absSpeed, boolean netheriteSmallEngine) {
        if (netheriteSmallEngine) {
            if (absSpeed <= 40.0f) {
                return 0.55f;
            }
            if (absSpeed <= 90.0f) {
                return 0.35f;
            }
            if (absSpeed <= 140.0f) {
                return 0.24f;
            }
            if (absSpeed <= 185.0f) {
                return 0.18f;
            }
            return 0.12f;
        }
        if (absSpeed <= 30.0f) {
            return 0.5f;
        }
        if (absSpeed <= 60.0f) {
            return 0.25f;
        }
        if (absSpeed <= 90.0f) {
            return 0.12f;
        }
        return 0.04f;
    }

    @Override
    public float getActualMaxSpeed() {
        if (this.hasNetheriteSmallEngine()) {
            return 210.0f;
        }
        return super.getActualMaxSpeed();
    }

    @Override
    protected float getAccelerationTierMultiplier() {
        if (this.hasNetheriteSmallEngine()) {
            return HondaCbrRrEntity.getAccelerationTierMultiplierForSpeed(Math.abs(this.currentSpeed), true);
        }
        return super.getAccelerationTierMultiplier();
    }

    @Override
    public boolean supportsPaddockStands() {
        return true;
    }

    @Override
    public boolean supportsMountDismountAnimation() {
        return true;
    }

    @Override
    public SoundEvent getEngineSound() {
        return (SoundEvent)ModSounds.ENTITY_HONDA_CBR_IDLE.get();
    }

    @Override
    @Nullable
    public SportExhaustProfile getSportExhaustProfile() {
        return SportExhaustProfile.HONDA_CBR_RR;
    }

    @Override
    public float getMinEnginePitch() {
        return 0.95f;
    }

    @Override
    public float getMaxEnginePitch() {
        return 1.85f;
    }

    @Override
    public boolean shouldShowEngineSmoke() {
        return true;
    }

    @Override
    public Vec3 getEngineSmokePosition() {
        return new Vec3(0.0, 1.014, -1.105);
    }

    @Override
    public boolean canBeColored() {
        return true;
    }

    @Override
    public boolean shouldRenderEngine() {
        return false;
    }

    @Override
    public PoweredVehicleEntity.FuelPortType getFuelPortType() {
        return PoweredVehicleEntity.FuelPortType.SMALL;
    }

    @Override
    public boolean isLockable() {
        return true;
    }

    @Override
    public int getTrunkRows() {
        return 1;
    }

    @Override
    public boolean canMountTrailer() {
        return false;
    }
}
