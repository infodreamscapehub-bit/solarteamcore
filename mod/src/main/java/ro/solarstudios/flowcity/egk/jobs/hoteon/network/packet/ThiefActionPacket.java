package ro.solarstudios.flowcity.egk.jobs.hoteon.network.packet;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.hoteon.EonJobHelper;
import ro.solarstudios.flowcity.egk.jobs.hoteon.block.AntennaType;
import ro.solarstudios.flowcity.egk.jobs.hoteon.block.EonAntennaBlock;
import ro.solarstudios.flowcity.egk.jobs.hoteon.block.EonAntennaBlockEntity;
import ro.solarstudios.flowcity.egk.jobs.hoteon.command.EonLocationManager;
import ro.solarstudios.flowcity.egk.jobs.hoteon.command.ModCommands;
import ro.solarstudios.flowcity.egk.jobs.hoteon.item.ModItems;
import ro.solarstudios.flowcity.egk.core.util.BattlepassManager;

public class ThiefActionPacket {
    private final BlockPos pos;
    private final int actionType;
    private final int antennaTypeOrdinal;

    public ThiefActionPacket(BlockPos pos, int actionType, int antennaTypeOrdinal) {
        this.pos = pos;
        this.actionType = actionType;
        this.antennaTypeOrdinal = antennaTypeOrdinal;
    }

    public ThiefActionPacket(FriendlyByteBuf buf) {
        this.pos = buf.readBlockPos();
        this.actionType = buf.readInt();
        this.antennaTypeOrdinal = buf.readInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBlockPos(this.pos);
        buf.writeInt(this.actionType);
        buf.writeInt(this.antennaTypeOrdinal);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) {
                return;
            }
            JobDatabase.getActiveJob(player.getUUID()).thenAccept(activeJob -> player.getServer().execute(() -> {
                ResourceLocation lootKey;
                CompoundTag data;
                long currentTick;
                EonAntennaBlockEntity antennaBE;
                if (player.isRemoved()) {
                    return;
                }
                if (!player.hasPermissions(2) && !EonJobHelper.isHoteonJob(activeJob)) {
                    CompoundTag data2 = player.getPersistentData();
                    data2.remove("EonMinigameStartTime");
                    data2.remove("EonMinigameX");
                    data2.remove("EonMinigameY");
                    data2.remove("EonMinigameZ");
                    return;
                }
                Level level = player.level();
                BlockEntity be = level.getBlockEntity(this.pos);
                boolean isRealBlock = be instanceof EonAntennaBlockEntity;
                EonLocationManager.EonLocation loc = null;
                String dimension = level.dimension().location().toString();
                if (!isRealBlock && (loc = EonLocationManager.getLocation(this.pos.getX(), this.pos.getY(), this.pos.getZ(), dimension)) == null && !player.hasPermissions(2)) {
                    return;
                }
                if (!player.hasPermissions(2) && player.distanceToSqr((double)this.pos.getX() + 0.5, (double)this.pos.getY() + 0.5, (double)this.pos.getZ() + 0.5) > 64.0) {
                    return;
                }
                if (!player.hasPermissions(2) && (isRealBlock ? (antennaBE = (EonAntennaBlockEntity)be).isOnCooldown(player.getUUID()) : loc != null && (currentTick = level.getGameTime()) < loc.getCooldownEndTick(player.getUUID()))) {
                    return;
                }
                if (!player.hasPermissions(2)) {
                    data = player.getPersistentData();
                    if (!data.contains("EonMinigameStartTime")) {
                        return;
                    }
                    long startTime = data.getLong("EonMinigameStartTime");
                    int expX = data.getInt("EonMinigameX");
                    int expY = data.getInt("EonMinigameY");
                    int expZ = data.getInt("EonMinigameZ");
                    if (expX != this.pos.getX()) return;
                    if (expY != this.pos.getY()) return;
                    if (expZ != this.pos.getZ()) {
                        return;
                    }
                    long duration = level.getGameTime() - startTime;
                    if (duration < 60L) {
                        return;
                    }
                }
                data = player.getPersistentData();
                data.remove("EonMinigameStartTime");
                data.remove("EonMinigameX");
                data.remove("EonMinigameY");
                data.remove("EonMinigameZ");
                BlockState state = level.getBlockState(this.pos);
                if (this.actionType != 2) {
                    if (this.actionType != 0) return;
                    player.hurt(level.damageSources().magic(), 2.0f);
                    level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.8f, 1.6f);
                    ModNetwork.sendToPlayer(new PacketShowNotification("Te-ai electrocutat!", true), player);
                    return;
                }
                if (this.antennaTypeOrdinal < 0) return;
                if (this.antennaTypeOrdinal >= AntennaType.values().length) {
                    return;
                }
                AntennaType type = AntennaType.values()[this.antennaTypeOrdinal];
                if (isRealBlock && state.hasProperty(EonAntennaBlock.TYPE)) {
                    type = (AntennaType)((Object)((Object)((Object)((Object)state.getValue(EonAntennaBlock.TYPE)))));
                }
                if (isRealBlock) {
                    EonAntennaBlockEntity antennaBE2 = (EonAntennaBlockEntity)be;
                    antennaBE2.startCooldown(player.getUUID(), 600L);
                } else if (loc != null) {
                    int cdSec = loc.cooldownSeconds > 0 ? loc.cooldownSeconds : 600;
                    loc.setCooldown(player.getUUID(), level.getGameTime() + (long)cdSec * 20L);
                }
                ItemStack loot = ItemStack.EMPTY;
                int typeIndex = type.ordinal();
                if (typeIndex >= 0 && typeIndex < 5) {
                    ItemStack[] expZ = ModCommands.customLoots;
                    // MONITORENTER : ro.solarstudios.flowcity.egk.jobs.hoteon.command.ModCommands.customLoots
                    if (!ModCommands.customLoots[typeIndex].isEmpty()) {
                        loot = ModCommands.customLoots[typeIndex].copy();
                    }
                    // MONITOREXIT : expZ
                }
                if (loot.isEmpty()) {
                    switch (type) {
                        case WIRE: {
                            loot = new ItemStack((ItemLike)ModItems.COPPER_WIRE.get(), level.random.nextInt(3) + 2);
                            break;
                        }
                        case CPU: {
                            loot = new ItemStack((ItemLike)ModItems.EON_CPU.get(), 1);
                            break;
                        }
                        case HDD: {
                            loot = new ItemStack((ItemLike)ModItems.EON_HARD_DRIVE.get(), 1);
                            break;
                        }
                        case COIL: {
                            loot = new ItemStack((ItemLike)ModItems.COPPER_COIL.get(), 1);
                            break;
                        }
                        case BATTERY: {
                            loot = new ItemStack((ItemLike)ModItems.LITHIUM_BATTERY.get(), 1);
                            break;
                        }
                    }
                }
                if (!loot.isEmpty() && !player.getInventory().add(loot)) {
                    level.addFreshEntity((Entity)new ItemEntity(level, player.getX(), player.getY() + 1.0, player.getZ(), loot));
                }
                ModNetwork.sendToPlayer(new PacketShowNotification("[E.ON] Ai finalizat jaful cu succes! Componentele au fost extrase.", false), player);
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0f, 1.0f);
                BattlepassManager.onJobAction(player, "hoteon", "STEAL", "hoteon:eon_antenna", 0, 1);
                BattlepassManager.onJobAction(player, "hoteon", "STEAL", "antenna", 0, 1);
                BattlepassManager.onJobAction(player, "hoteon", "STEAL", "panou", 0, 1);
                BattlepassManager.onJobAction(player, "hoteon", "STEAL", "all", 0, 1);
                BattlepassManager.onJobAction(player, "hoteon", "STEAL", type.name().toLowerCase(), 0, 1);
                if (!loot.isEmpty() && (lootKey = ForgeRegistries.ITEMS.getKey((Object)loot.getItem())) != null) {
                    BattlepassManager.onJobAction(player, "hoteon", "STEAL", lootKey.toString(), 0, loot.getCount());
                }
                BattlepassManager.onJobAction(player, "custom", "STEAL", "hoteon:eon_antenna", 0, 1);
            }));
        });
        context.setPacketHandled(true);
        return true;
    }

    public static void startSession(ServerPlayer player, BlockPos pos) {
        CompoundTag data = player.getPersistentData();
        data.putLong("EonMinigameStartTime", player.level().getGameTime());
        data.putInt("EonMinigameX", pos.getX());
        data.putInt("EonMinigameY", pos.getY());
        data.putInt("EonMinigameZ", pos.getZ());
    }
}
