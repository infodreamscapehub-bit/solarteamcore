package ro.solarstudios.flowcity.egk.jobs.core.registries;

import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.egk.utility.smoking.SmokingModule;
import ro.solarstudios.flowcity.egk.utility.weaponrack.item.ShoppingReceiptItem;
import org.jetbrains.annotations.Nullable;

public class FluidBinBlock
extends HorizontalDirectionalBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    public FluidBinBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue((Property)FACING, (Comparable)Direction.NORTH));
    }

    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(new Property[]{FACING});
    }

    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return (BlockState)this.defaultBlockState().setValue((Property)FACING, (Comparable)context.getHorizontalDirection().getOpposite());
    }

    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.isEmpty()) {
            if (FluidBinBlock.isReceiptItem(held)) {
                if (!level.isClientSide) {
                    held.shrink(1);
                    level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.8f, 0.9f);
                    level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.6f, 1.2f);
                    if (level instanceof ServerLevel) {
                        ServerLevel sl = (ServerLevel)level;
                        sl.sendParticles((ParticleOptions)ParticleTypes.SMOKE, (double)pos.getX() + 0.5, (double)pos.getY() + 0.85, (double)pos.getZ() + 0.5, 6, 0.12, 0.05, 0.12, 0.02);
                    }
                    player.displayClientMessage((Component)Component.literal((String)"\u00a7a[Cos de Gunoi] Ai aruncat bonul fiscal la cos."), true);
                }
                return InteractionResult.sidedSuccess((boolean)level.isClientSide);
            }
            if (FluidBinBlock.isCigaretteButt(held)) {
                if (!level.isClientSide) {
                    held.shrink(1);
                    level.playSound(null, pos, SoundEvents.CANDLE_EXTINGUISH, SoundSource.BLOCKS, 0.8f, 1.2f);
                    level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.6f, 1.0f);
                    if (level instanceof ServerLevel) {
                        ServerLevel sl = (ServerLevel)level;
                        sl.sendParticles((ParticleOptions)ParticleTypes.SMOKE, (double)pos.getX() + 0.5, (double)pos.getY() + 0.85, (double)pos.getZ() + 0.5, 8, 0.12, 0.05, 0.12, 0.02);
                        sl.sendParticles((ParticleOptions)ParticleTypes.ASH, (double)pos.getX() + 0.5, (double)pos.getY() + 0.85, (double)pos.getZ() + 0.5, 6, 0.1, 0.05, 0.1, 0.01);
                    }
                    player.displayClientMessage((Component)Component.literal((String)"\u00a7a[Cos de Gunoi] Ai aruncat chistocul de tigara la cos."), true);
                }
                return InteractionResult.sidedSuccess((boolean)level.isClientSide);
            }
        }
        return super.use(state, level, pos, player, hand, hit);
    }

    public static boolean isReceiptItem(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() instanceof ShoppingReceiptItem) {
            return true;
        }
        ResourceLocation id = FluidBinBlock.getItemId(stack.getItem());
        if (id != null) {
            String path = id.getPath().toLowerCase(Locale.ROOT);
            return path.contains("receipt") || path.contains("bon");
        }
        return false;
    }

    public static boolean isCigaretteButt(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (SmokingModule.BUTT.isPresent() && stack.is((Item)SmokingModule.BUTT.get())) {
            return true;
        }
        ResourceLocation id = FluidBinBlock.getItemId(stack.getItem());
        if (id != null) {
            String path = id.getPath().toLowerCase(Locale.ROOT);
            return path.equals("smoking_butt") || path.contains("cigarette_butt") || path.contains("chistoc") || path.endsWith("_butt");
        }
        return false;
    }

    @Nullable
    private static ResourceLocation getItemId(Item item) {
        if (item == null) {
            return null;
        }
        try {
            ResourceLocation key;
            if (ForgeRegistries.ITEMS != null && (key = ForgeRegistries.ITEMS.getKey((Object)item)) != null) {
                return key;
            }
        }
        catch (Throwable key) {
            // empty catch block
        }
        try {
            return BuiltInRegistries.ITEM.getKey((Object)item);
        }
        catch (Throwable ignored) {
            return null;
        }
    }
}
