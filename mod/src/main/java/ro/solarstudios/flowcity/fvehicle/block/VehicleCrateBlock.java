package ro.solarstudios.flowcity.fvehicle.block;

import ro.solarstudios.flowcity.fvehicle.block.RotatedObjectBlock;
import ro.solarstudios.flowcity.fvehicle.client.util.ClientTooltipHelper;
import ro.solarstudios.flowcity.fvehicle.init.ModBlocks;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import ro.solarstudios.flowcity.fvehicle.init.ModTileEntities;
import ro.solarstudios.flowcity.fvehicle.tileentity.VehicleCrateTileEntity;
import com.google.common.base.Strings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.DistExecutor;

public class VehicleCrateBlock
extends RotatedObjectBlock {
    public static final List<ResourceLocation> REGISTERED_CRATES = new ArrayList<ResourceLocation>();
    /** Vehiculele EGK desenate doar din modele GeckoLib criptate (pe care nu le avem): fara cutie, altfel ar iesi invizibile. */
    public static final java.util.Set<String> NO_MODEL = new java.util.HashSet<String>(java.util.Arrays.asList(
        "bmw_m3_gtr", "bmw_m3_competition", "bugatti_chiron", "audi_sport_e1", "porche_911_turbo_s", "porche_930",
        "dacia_1310", "dacia_1310_v2", "mercedes_gle_63", "mercedes_amg_c63", "mercedes_amg_6x6", "mercedes_amg_g63",
        "mercedes_amg_gt", "mercedes_amg_one", "lamburghini_aventador", "corvette_c7", "vw_polo_9n", "van_transport",
        "van_marfa", "garbage", "portcontainer", "camion_transport", "camion_transport_1", "sodayo", "kawasaki_z900",
        "utb", "shark_car", "honda_cbr_rr", "ambulanta"));
    private static final VoxelShape PANEL = VehicleCrateBlock.box((double)0.0, (double)0.0, (double)0.0, (double)16.0, (double)2.0, (double)16.0);

    public VehicleCrateBlock() {
        super(BlockBehaviour.Properties.of().mapColor(DyeColor.LIGHT_GRAY).dynamicShape().noOcclusion().strength(1.5f, 5.0f));
    }

    public boolean propagatesSkylightDown(BlockState state, BlockGetter reader, BlockPos pos) {
        return true;
    }

    public VoxelShape getShape(BlockState state, BlockGetter worldIn, BlockPos pos, CollisionContext context) {
        BlockEntity te = worldIn.getBlockEntity(pos);
        if (te instanceof VehicleCrateTileEntity && ((VehicleCrateTileEntity)te).isOpened()) {
            return PANEL;
        }
        return Shapes.block();
    }

    public boolean canSurvive(BlockState state, LevelReader reader, BlockPos pos) {
        return this.isBelowBlockTopSolid(reader, pos) && this.canOpen(reader, pos);
    }

    private boolean canOpen(LevelReader reader, BlockPos pos) {
        Direction side;
        BlockPos adjacentPos;
        BlockState state;
        var iterator = Direction.Plane.HORIZONTAL.iterator();
        do {
            if (iterator.hasNext()) continue;
            return true;
        } while ((state = reader.getBlockState(adjacentPos = pos.relative(side = (Direction)iterator.next()))).isAir() || state.canBeReplaced() && !this.isBelowBlockTopSolid(reader, adjacentPos));
        return false;
    }

    private boolean isBelowBlockTopSolid(LevelReader reader, BlockPos pos) {
        return reader.getBlockState(pos.below()).isFaceSturdy((BlockGetter)reader, pos.below(), Direction.UP);
    }

    public InteractionResult use(BlockState state, Level world, BlockPos pos, Player playerEntity, InteractionHand hand, BlockHitResult result) {
        if (result.getDirection() == Direction.UP && playerEntity.getItemInHand(hand).getItem() == ModItems.WRENCH.get()) {
            this.openCrate(world, pos, state, (LivingEntity)playerEntity);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.SUCCESS;
    }

    public void setPlacedBy(Level world, BlockPos pos, BlockState state, @Nullable LivingEntity livingEntity, ItemStack stack) {
        if (livingEntity instanceof Player && ((Player)livingEntity).isCreative()) {
            this.openCrate(world, pos, state, livingEntity);
        }
    }

    private void openCrate(Level world, BlockPos pos, BlockState state, LivingEntity placer) {
        BlockEntity tileEntity = world.getBlockEntity(pos);
        if (tileEntity instanceof VehicleCrateTileEntity && this.canOpen((LevelReader)world, pos)) {
            if (world.isClientSide) {
                this.spawnCrateOpeningParticles((ClientLevel)world, pos, state);
            } else {
                ((VehicleCrateTileEntity)tileEntity).open(placer.getUUID());
            }
        }
    }

    @OnlyIn(value=Dist.CLIENT)
    private void spawnCrateOpeningParticles(ClientLevel world, BlockPos pos, BlockState state) {
        double y = 0.875;
        TerrainParticle.Provider factory = new TerrainParticle.Provider();
        int j = 0;
        while (j < 4) {
            for (int l = 0; l < 4; ++l) {
                double x = ((double)j + 0.5) / 4.0;
                double z = ((double)l + 0.5) / 4.0;
                Minecraft.getInstance().particleEngine.add(factory.createParticle(new BlockParticleOption(ParticleTypes.BLOCK, state), world, (double)pos.getX() + x, (double)pos.getY() + y, (double)pos.getZ() + z, x - 0.5, y - 0.5, z - 0.5));
            }
            ++j;
        }
        return;
    }

    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VehicleCrateTileEntity(pos, state);
    }

    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return VehicleCrateBlock.createTickerHelper(type, (BlockEntityType)((BlockEntityType)ModTileEntities.VEHICLE_CRATE.get()), VehicleCrateTileEntity::tick);
    }

    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    @OnlyIn(value=Dist.CLIENT)
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter reader, List<Component> list, TooltipFlag advanced) {
        CompoundTag blockEntityTag;
        String entityType;
        Component vehicleName = EntityType.PIG.getDescription();
        CompoundTag tagCompound = stack.getTag();
        if (tagCompound != null && tagCompound.contains("BlockEntityTag", 10) && !Strings.isNullOrEmpty((String)(entityType = (blockEntityTag = tagCompound.getCompound("BlockEntityTag")).getString("Vehicle")))) {
            vehicleName = EntityType.byString((String)entityType).orElse(EntityType.PIG).getDescription();
        }
        Component finalVehicleName = vehicleName;
        Boolean shiftDown = (Boolean)DistExecutor.unsafeCallWhenOn((Dist)Dist.CLIENT, () -> () -> ClientTooltipHelper.isShiftDown());
        if (shiftDown != null && shiftDown.booleanValue()) {
            DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientTooltipHelper.addLines(list, this.getDescriptionId() + ".info", 150, finalVehicleName));
        } else {
            list.add((Component)vehicleName.copy().withStyle(ChatFormatting.BLUE));
            list.add((Component)Component.translatable((String)"vehicle.info_help").withStyle(ChatFormatting.YELLOW));
        }
    }

    public static ItemStack create(ResourceLocation entityId, int color, ItemStack engine, ItemStack wheel) {
        CompoundTag blockEntityTag = new CompoundTag();
        blockEntityTag.putString("Vehicle", entityId.toString());
        blockEntityTag.putInt("Color", color);
        if (engine != null) {
            blockEntityTag.put("EngineStack", (Tag)engine.save(new CompoundTag()));
        }
        blockEntityTag.put("WheelStack", (Tag)wheel.save(new CompoundTag()));
        CompoundTag itemTag = new CompoundTag();
        itemTag.put("BlockEntityTag", (Tag)blockEntityTag);
        ItemStack stack = new ItemStack((ItemLike)ModBlocks.VEHICLE_CRATE.get());
        stack.setTag(itemTag);
        return stack;
    }

    public static synchronized void registerVehicle(ResourceLocation id) {
        if (!REGISTERED_CRATES.contains(id) && !("fvehicle".equals(id.getNamespace()) && NO_MODEL.contains(id.getPath()))) {
            REGISTERED_CRATES.add(id);
            Collections.sort(REGISTERED_CRATES);
        }
    }
}
