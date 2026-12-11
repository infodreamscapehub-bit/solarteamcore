package ro.solarstudios.flowcity.maps.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import ro.solarstudios.flowcity.maps.logic.StreetGraphManager;
import ro.solarstudios.flowcity.maps.network.ModNetwork;
import ro.solarstudios.flowcity.maps.registry.ModBlocks;

public class GPSWrenchItem
extends Item {
    public GPSWrenchItem() {
        super(new Item.Properties().stacksTo(1));
    }

    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        Player player = context.getPlayer();
        if (player == null || !player.hasPermissions(2)) {
            return InteractionResult.PASS;
        }
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (!this.isGpsBlock(state)) {
            return InteractionResult.PASS;
        }
        ItemStack stack = context.getItemInHand();
        CompoundTag tag = stack.getOrCreateTag();
        if (player.isSecondaryUseActive()) {
            tag.remove("startX");
            tag.remove("startY");
            tag.remove("startZ");
            String dimension = level.dimension().location().toString();
            if (StreetGraphManager.disconnectAll(pos, dimension)) {
                player.sendSystemMessage((Component)Component.literal((String)("\u00a7eToate conexiunile nodului de la " + pos.toShortString() + " au fost sterse.")));
                this.spawnDisconnectAllParticles((ServerLevel)level, pos);
                this.syncToAllPlayers(player.getServer());
            } else {
                player.sendSystemMessage((Component)Component.literal((String)"\u00a7cAcest bloc nu are conexiuni active."));
            }
            return InteractionResult.SUCCESS;
        }
        if (!tag.contains("startX")) {
            tag.putInt("startX", pos.getX());
            tag.putInt("startY", pos.getY());
            tag.putInt("startZ", pos.getZ());
            player.sendSystemMessage((Component)Component.literal((String)("\u00a7aPunct de pornire setat la: " + pos.toShortString())));
        } else {
            BlockPos startPos = new BlockPos(tag.getInt("startX"), tag.getInt("startY"), tag.getInt("startZ"));
            tag.remove("startX");
            tag.remove("startY");
            tag.remove("startZ");
            if (startPos.equals((Object)pos)) {
                player.sendSystemMessage((Component)Component.literal((String)"\u00a7cConexiune anulata."));
                return InteractionResult.SUCCESS;
            }
            BlockState startState = level.getBlockState(startPos);
            if (!this.isGpsBlock(startState)) {
                player.sendSystemMessage((Component)Component.literal((String)"\u00a7cEroare: Blocul de pornire nu mai exista!"));
                return InteractionResult.SUCCESS;
            }
            boolean isOneWay = tag.getBoolean("oneWayMode") || startState.is((Block)ModBlocks.GPS_ONEWAY.get()) || state.is((Block)ModBlocks.GPS_ONEWAY.get());
            String dimension = level.dimension().location().toString();
            boolean success = StreetGraphManager.connectNodes(startPos, pos, dimension, !isOneWay);
            if (success) {
                player.sendSystemMessage((Component)Component.literal((String)("\u00a7aConexiune creata intre " + startPos.toShortString() + " si " + pos.toShortString() + (isOneWay ? " (Sens Unic)" : " (Dublu Sens)"))));
                this.spawnConnectionParticles((ServerLevel)level, startPos, pos);
                this.syncToAllPlayers(player.getServer());
            } else {
                player.sendSystemMessage((Component)Component.literal((String)"\u00a7cEroare la crearea conexiunii."));
            }
        }
        return InteractionResult.SUCCESS;
    }

    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            CompoundTag tag;
            boolean currentMode = (tag = stack.getOrCreateTag()).getBoolean("oneWayMode");
            tag.putBoolean("oneWayMode", !currentMode);
            String modeStr = !currentMode ? "Sens Unic" : "Dublu Sens";
            player.sendSystemMessage((Component)Component.literal((String)("\u00a7e[eMaps] Mod conexiune setat la: " + (!currentMode ? "\u00a7b" : "\u00a7d") + modeStr)));
        }
        return InteractionResultHolder.sidedSuccess((Object)stack, (boolean)level.isClientSide());
    }

    private boolean isGpsBlock(BlockState state) {
        return state.is((Block)ModBlocks.GPS_INTERSECTION.get()) || state.is((Block)ModBlocks.GPS_PATH.get()) || state.is((Block)ModBlocks.GPS_ONEWAY.get()) || state.is((Block)ModBlocks.GPS_TWOWAY.get());
    }

    private void spawnConnectionParticles(ServerLevel level, BlockPos p1, BlockPos p2) {
        double dX = p2.getX() - p1.getX();
        double dY = p2.getY() - p1.getY();
        double dZ = p2.getZ() - p1.getZ();
        double steps = Math.max(10.0, Math.sqrt(dX * dX + dY * dY + dZ * dZ) * 4.0);
        int i = 0;
        while ((double)i <= steps) {
            double ratio = (double)i / steps;
            double px = (double)p1.getX() + 0.5 + dX * ratio;
            double py = (double)p1.getY() + 0.15 + dY * ratio;
            double pz = (double)p1.getZ() + 0.5 + dZ * ratio;
            level.sendParticles((ParticleOptions)ParticleTypes.END_ROD, px, py, pz, 1, 0.0, 0.0, 0.0, 0.0);
            ++i;
        }
    }

    private void spawnDisconnectParticles(ServerLevel level, BlockPos p1, BlockPos p2) {
        double dX = p2.getX() - p1.getX();
        double dY = p2.getY() - p1.getY();
        double dZ = p2.getZ() - p1.getZ();
        double steps = Math.max(10.0, Math.sqrt(dX * dX + dY * dY + dZ * dZ) * 4.0);
        int i = 0;
        while ((double)i <= steps) {
            double ratio = (double)i / steps;
            double px = (double)p1.getX() + 0.5 + dX * ratio;
            double py = (double)p1.getY() + 0.15 + dY * ratio;
            double pz = (double)p1.getZ() + 0.5 + dZ * ratio;
            level.sendParticles((ParticleOptions)ParticleTypes.HAPPY_VILLAGER, px, py, pz, 1, 0.0, 0.0, 0.0, 0.0);
            ++i;
        }
    }

    private void spawnDisconnectAllParticles(ServerLevel level, BlockPos pos) {
        double px = (double)pos.getX() + 0.5;
        double py = (double)pos.getY() + 0.2;
        double pz = (double)pos.getZ() + 0.5;
        level.sendParticles((ParticleOptions)ParticleTypes.HAPPY_VILLAGER, px, py, pz, 15, 0.3, 0.0, 0.3, 0.05);
    }

    private void syncToAllPlayers(MinecraftServer server) {
        if (server != null) {
            ModNetwork.syncStreetGraphToAll(server);
        }
    }

    public Component getName(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        boolean oneWay = tag != null && tag.getBoolean("oneWayMode");
        return Component.translatable((String)this.getDescriptionId(stack)).copy().append(oneWay ? " \u00a7b(Sens Unic)" : " \u00a7d(Dublu Sens)");
    }
}
