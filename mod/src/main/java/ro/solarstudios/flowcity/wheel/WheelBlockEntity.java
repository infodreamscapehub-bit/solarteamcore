package ro.solarstudios.flowcity.wheel;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import ro.solarstudios.flowcity.content.ModContent;

/** Entitatea blocului Roata Norocului: nu tine date (starea vine de la pluginul de pe server), doar da un loc de randare 3D. */
public class WheelBlockEntity extends net.minecraft.world.level.block.entity.BlockEntity {
    public WheelBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.WHEEL_BE.get(), pos, state);
    }

    /** Roata iese mult din bloc: fara asta ar disparea cand piedestalul iese din cadru. */
    @Override
    public AABB getRenderBoundingBox() {
        BlockPos p = getBlockPos();
        return new AABB(p.getX() - 1.4, p.getY(), p.getZ() - 1.4, p.getX() + 2.4, p.getY() + 3.5, p.getZ() + 2.4);
    }
}
