package ro.solarstudios.flowcity.egk.utility.network.packet;

import io.netty.handler.codec.DecoderException;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.egk.utility.items.ModItems;
import ro.solarstudios.flowcity.egk.utility.logic.DownedManager;
import ro.solarstudios.flowcity.egk.utility.logic.MedicalConfigManager;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalCare;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalRoster;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalService;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalTransport;
import ro.solarstudios.flowcity.egk.utility.medical.MedkitDefibEntity;
import ro.solarstudios.flowcity.egk.utility.medical.TreatmentInputs;
import ro.solarstudios.flowcity.egk.utility.network.ModNetwork;
import ro.solarstudios.flowcity.egk.utility.network.packet.S2C_SyncInteractionState;

public class C2S_MedicalMinigameResult {
    private final int targetEntityId;
    private final boolean isMedkit;
    private final int tier;
    private final boolean success;
    private final boolean aborted;
    private final long token;
    private final byte[] inputs;

    public C2S_MedicalMinigameResult(int targetEntityId, boolean isMedkit, int tier, boolean success, boolean aborted, long token, byte ... inputs) {
        this.inputs = inputs;
        this.targetEntityId = targetEntityId;
        this.isMedkit = isMedkit;
        this.tier = tier;
        this.success = success;
        this.aborted = aborted;
        this.token = token;
    }

    public C2S_MedicalMinigameResult(FriendlyByteBuf buf) {
        this.targetEntityId = buf.readInt();
        this.isMedkit = buf.readBoolean();
        this.tier = buf.readInt();
        this.success = buf.readBoolean();
        this.aborted = buf.readBoolean();
        this.token = buf.readLong();
        this.inputs = buf.readByteArray(600);
        if (buf.isReadable()) {
            throw new DecoderException("Trailing treatment data");
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.targetEntityId);
        buf.writeBoolean(this.isMedkit);
        buf.writeInt(this.tier);
        buf.writeBoolean(this.success);
        buf.writeBoolean(this.aborted);
        buf.writeLong(this.token);
        buf.writeByteArray(this.inputs);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            MedicalConfigManager.MedicalItemConfig itemConfig;
            boolean holdingCorrect;
            ItemStack heldItem;
            ItemStack itemStack;
            MedkitDefibEntity defib;
            ServerPlayer clicker = context.getSender();
            if (clicker == null) {
                return;
            }
            Level level = clicker.level();
            Entity entity = level.getEntity(this.targetEntityId);
            if (!DownedManager.isHelpInteractor(this.targetEntityId, clicker.getUUID())) {
                return;
            }
            if (entity instanceof ServerPlayer && !MedicalCare.matches(this.targetEntityId, this.token)) {
                return;
            }
            MedkitDefibEntity medkitDefibEntity = defib = entity instanceof ServerPlayer ? MedicalCare.activeDefib(clicker, this.targetEntityId) : null;
            if (!(entity instanceof LivingEntity)) {
                if (defib != null) {
                    defib.finishMinigame(false, true);
                }
                DownedManager.stopHelpInteraction(this.targetEntityId);
                return;
            }
            LivingEntity targetLiving = (LivingEntity)entity;
            if (!clicker.level().equals(targetLiving.level()) || clicker.distanceToSqr((Entity)targetLiving) > 64.0) {
                if (defib != null) {
                    defib.finishMinigame(false, true);
                }
                DownedManager.stopHelpInteraction(this.targetEntityId);
                return;
            }
            if (targetLiving instanceof ServerPlayer) {
                ServerPlayer patient = (ServerPlayer)targetLiving;
                itemStack = MedicalCare.held(clicker, patient, this.token);
            } else {
                itemStack = ItemStack.EMPTY;
            }
            ItemStack reserved = itemStack;
            long duration = DownedManager.getHelpInteractionDuration(this.targetEntityId);
            if (this.success && !this.aborted && duration >= 0L && duration < 1200L) {
                if (defib != null) {
                    defib.finishMinigame(false, true);
                }
                DownedManager.stopHelpInteraction(this.targetEntityId);
                if (targetLiving instanceof ServerPlayer) {
                    ServerPlayer targetPlayer = (ServerPlayer)targetLiving;
                    ModNetwork.sendToPlayer(new S2C_SyncInteractionState(false), targetPlayer);
                }
                return;
            }
            DownedManager.stopHelpInteraction(this.targetEntityId);
            if (targetLiving instanceof ServerPlayer) {
                ServerPlayer targetPlayer = (ServerPlayer)targetLiving;
                ModNetwork.sendToPlayer(new S2C_SyncInteractionState(false), targetPlayer);
            }
            if (targetLiving instanceof ServerPlayer && !this.aborted && !TreatmentInputs.confirms(this.isMedkit, this.tier, this.token, duration, this.inputs, this.success)) {
                if (defib != null) {
                    defib.finishMinigame(false, true);
                }
                return;
            }
            if (this.aborted) {
                if (defib != null) {
                    defib.finishMinigame(false, true);
                }
                return;
            }
            ItemStack itemStack2 = heldItem = targetLiving instanceof ServerPlayer ? reserved : clicker.getMainHandItem();
            holdingCorrect = this.isMedkit ? heldItem.getItem() == ModItems.M_MEDKIT1.get() || heldItem.getItem() == ModItems.M_MEDKIT2.get() || heldItem.getItem() == ModItems.M_MEDKIT3.get() || heldItem.getItem() == ModItems.M_MEDKIT4.get() : (heldItem.getItem() == ModItems.M_BANDAGE1.get() || heldItem.getItem() == ModItems.M_BANDAGE2.get() || heldItem.getItem() == ModItems.M_BANDAGE3.get() || heldItem.getItem() == ModItems.M_BANDAGE4.get() || heldItem.getItem() == ModItems.M_BANDAGE5.get());
            if (!holdingCorrect && !(targetLiving instanceof ServerPlayer)) {
                heldItem = clicker.getOffhandItem();
                holdingCorrect = this.isMedkit ? heldItem.getItem() == ModItems.M_MEDKIT1.get() || heldItem.getItem() == ModItems.M_MEDKIT2.get() || heldItem.getItem() == ModItems.M_MEDKIT3.get() || heldItem.getItem() == ModItems.M_MEDKIT4.get() : (heldItem.getItem() == ModItems.M_BANDAGE1.get() || heldItem.getItem() == ModItems.M_BANDAGE2.get() || heldItem.getItem() == ModItems.M_BANDAGE3.get() || heldItem.getItem() == ModItems.M_BANDAGE4.get() || heldItem.getItem() == ModItems.M_BANDAGE5.get());
            }
            if (!holdingCorrect) {
                if (defib != null) {
                    defib.finishMinigame(false, true);
                }
                return;
            }
            if (targetLiving instanceof ServerPlayer) {
                if (reserved.isEmpty() || reserved.getItem() != heldItem.getItem()) {
                    if (defib != null) {
                        defib.finishMinigame(false, true);
                    }
                    return;
                }
                heldItem = reserved;
            }
            if ((itemConfig = MedicalConfigManager.getConfig(heldItem)) == null) {
                if (defib != null) {
                    defib.finishMinigame(false, true);
                }
                return;
            }
            int actualTier = 1;
            try {
                String name = ForgeRegistries.ITEMS.getKey(heldItem.getItem()).getPath();
                actualTier = Character.getNumericValue(name.charAt(name.length() - 1));
            }
            catch (Exception name) {
                // empty catch block
            }
            if (this.tier != actualTier) {
                if (defib != null) {
                    defib.finishMinigame(false, true);
                }
                return;
            }
            if (targetLiving instanceof ServerPlayer) {
                ServerPlayer targetPlayer = (ServerPlayer)targetLiving;
                if (this.success) {
                    if (MedicalService.working(clicker, MedicalRoster.Right.TREAT)) {
                        MedicalTransport.record(clicker, targetPlayer, itemConfig.canRevive ? "Tratament" : "Stabilizare");
                    }
                    if (itemConfig.canRevive) {
                        float hp = itemConfig.reviveHp;
                        MobEffectInstance debuff1 = null;
                        MobEffectInstance debuff2 = null;
                        if (itemConfig.debuffWeaknessTicks > 0) {
                            debuff1 = new MobEffectInstance(MobEffects.WEAKNESS, itemConfig.debuffWeaknessTicks, itemConfig.debuffWeaknessAmplifier);
                        }
                        if (itemConfig.debuffSlownessTicks > 0) {
                            debuff2 = new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, itemConfig.debuffSlownessTicks, itemConfig.debuffSlownessAmplifier);
                        }
                        DownedManager.revive(targetPlayer, hp, true);
                        if (debuff1 != null) {
                            targetPlayer.addEffect(debuff1);
                        }
                        if (debuff2 != null) {
                            targetPlayer.addEffect(debuff2);
                        }
                        if (defib != null) {
                            defib.finishMinigame(true, false);
                        } else if (!clicker.isCreative()) {
                            heldItem.shrink(1);
                        }
                        DownedManager.sendTitle(clicker, "REVIVE REUSIT", "L-ai resuscitat pe " + targetPlayer.getGameProfile().getName(), ChatFormatting.GREEN, ChatFormatting.YELLOW);
                    } else {
                        int seconds = itemConfig.stabilizeSeconds;
                        DownedManager.stabilize(targetPlayer, seconds);
                        if (!clicker.isCreative()) {
                            heldItem.shrink(1);
                        }
                        DownedManager.sendTitle(clicker, "STABILIZARE REUSITA", "I-ai bandajat ranile lui " + targetPlayer.getGameProfile().getName(), ChatFormatting.GREEN, ChatFormatting.YELLOW);
                    }
                } else {
                    if (defib != null) {
                        defib.finishMinigame(false, false);
                    } else if (!clicker.isCreative()) {
                        heldItem.shrink(1);
                    }
                    CompoundTag data = targetPlayer.getPersistentData();
                    if (data.contains("eutility.bleedout_time")) {
                        int bleedout = data.getInt("eutility.bleedout_time");
                        bleedout = Math.max(1, bleedout - 15);
                        data.putInt("eutility.bleedout_time", bleedout);
                    }
                    DownedManager.sendTitle(clicker, "TRATAMENT ESUAT", "Ai gresit procedura medicala!", ChatFormatting.RED, ChatFormatting.GRAY);
                    DownedManager.sendTitle(targetPlayer, "TRATAMENT ESUAT", clicker.getGameProfile().getName() + " a gresit tratamentul! (-15s bleedout)", ChatFormatting.RED, ChatFormatting.GRAY);
                }
            }
        });
        context.setPacketHandled(true);
        return true;
    }
}
