package ro.solarstudios.flowcity.fvehicle.tileentity;

import ro.solarstudios.flowcity.fvehicle.block.EgkMotorsportSignBlock;
import ro.solarstudios.flowcity.fvehicle.init.ModTileEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class EgkMotorsportSignBlockEntity
extends BlockEntity
implements GeoBlockEntity {
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("animation.egk_motorsport_sign.idle");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache((GeoAnimatable)this);

    public EgkMotorsportSignBlockEntity(BlockPos pos, BlockState state) {
        super((BlockEntityType)ModTileEntities.EGK_MOTORSPORT_SIGN.get(), pos, state);
    }

    public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition).inflate(4.5, 2.5, 4.5);
    }

    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController[]{new AnimationController((GeoAnimatable)this, "tachometer", 4, state -> {
            BlockState blockState = this.getBlockState();
            if (blockState.hasProperty((Property)EgkMotorsportSignBlock.LIT) && !((Boolean)blockState.getValue((Property)EgkMotorsportSignBlock.LIT)).booleanValue()) {
                return PlayState.STOP;
            }
            return state.setAndContinue(IDLE_ANIM);
        })});
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
