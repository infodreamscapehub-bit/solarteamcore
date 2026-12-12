package ro.solarstudios.flowcity.egk.jobs.hoteon.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.hoteon.EonJobHelper;
import ro.solarstudios.flowcity.egk.jobs.hoteon.block.AntennaType;
import ro.solarstudios.flowcity.egk.jobs.hoteon.block.EonAntennaBlockEntity;
import ro.solarstudios.flowcity.egk.jobs.hoteon.block.ModBlockEntities;
import ro.solarstudios.flowcity.egk.jobs.hoteon.item.ModItems;
import ro.solarstudios.flowcity.egk.jobs.hoteon.network.ModMessages;
import ro.solarstudios.flowcity.egk.jobs.hoteon.network.packet.OpenThiefScreenPacket;
import ro.solarstudios.flowcity.egk.jobs.hoteon.network.packet.ThiefActionPacket;
import org.jetbrains.annotations.Nullable;

public class EonAntennaBlock
extends BaseEntityBlock {
    public static final EnumProperty<AntennaType> TYPE = EnumProperty.create((String)"type", AntennaType.class);
    public static final BooleanProperty COOLDOWN = BooleanProperty.create((String)"cooldown");

    public EonAntennaBlock() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4.0f).requiresCorrectToolForDrops().noOcclusion());
        this.registerDefaultState((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(TYPE, (Comparable)((Object)AntennaType.WIRE))).setValue((Property)COOLDOWN, (Comparable)Boolean.valueOf(false)));
    }

    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Block.box((double)6.0, (double)0.0, (double)5.0, (double)10.0, (double)16.0, (double)10.0);
    }

    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(new Property[]{TYPE, COOLDOWN});
    }

    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return (BlockState)((BlockState)this.defaultBlockState().setValue(TYPE, (Comparable)((Object)AntennaType.WIRE))).setValue((Property)COOLDOWN, (Comparable)Boolean.valueOf(false));
    }

    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer) {
            ServerPlayer serverPlayer = (ServerPlayer)player;
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof EonAntennaBlockEntity) {
                EonAntennaBlockEntity antennaBE = (EonAntennaBlockEntity)blockEntity;
                JobDatabase.getActiveJob(serverPlayer.getUUID()).thenAccept(activeJob -> serverPlayer.getServer().execute(() -> {
                    if (serverPlayer.isRemoved()) {
                        return;
                    }
                    if (!serverPlayer.hasPermissions(2) && !EonJobHelper.isHoteonJob(activeJob)) {
                        return;
                    }
                    if (antennaBE.isOnCooldown(serverPlayer.getUUID())) {
                        long remaining = antennaBE.getCooldownSeconds(serverPlayer.getUUID());
                        long mins = remaining / 60L;
                        long secs = remaining % 60L;
                        ModNetwork.sendToPlayer(new PacketShowNotification("[E.ON] Aceasta componenta a fost vandalizata recent. Mentenanta in curs: " + mins + " min " + secs + " sec.", true), serverPlayer);
                    } else if (serverPlayer.getItemInHand(InteractionHand.MAIN_HAND).is((Item)ModItems.PLIERS.get()) || serverPlayer.getItemInHand(InteractionHand.OFF_HAND).is((Item)ModItems.PLIERS.get())) {
                        ThiefActionPacket.startSession(serverPlayer, pos);
                        ModMessages.sendToPlayer(new OpenThiefScreenPacket(pos, ((AntennaType)((Object)((Object)((Object)state.getValue(TYPE))))).ordinal()), serverPlayer);
                    } else {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Ai nevoie de cleste in mana pentru a deschide!", true), serverPlayer);
                    }
                }));
            }
        }
        return InteractionResult.sidedSuccess((boolean)level.isClientSide);
    }

    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EonAntennaBlockEntity(pos, state);
    }

    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return EonAntennaBlock.createTickerHelper(type, (BlockEntityType)((BlockEntityType)ModBlockEntities.EON_ANTENNA.get()), EonAntennaBlockEntity::tick);
    }
}
