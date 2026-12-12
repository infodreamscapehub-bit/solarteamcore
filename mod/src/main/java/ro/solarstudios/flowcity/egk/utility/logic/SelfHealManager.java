package ro.solarstudios.flowcity.egk.utility.logic;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import ro.solarstudios.flowcity.egk.utility.items.ModItems;
import ro.solarstudios.flowcity.egk.utility.logic.DownedManager;
import ro.solarstudios.flowcity.egk.utility.logic.HandcuffManager;
import ro.solarstudios.flowcity.egk.utility.logic.MedicalConfigManager;
import ro.solarstudios.flowcity.egk.utility.network.ModNetwork;
import ro.solarstudios.flowcity.egk.utility.network.packet.S2C_SyncSelfHealState;

public class SelfHealManager {
    public static final UUID SELF_HEAL_SPEED_MODIFIER_UUID = UUID.fromString("f3b7c8d9-4fa2-4c28-98e3-f09db3214e6d");
    private static final Map<UUID, ActiveSelfHeal> ACTIVE_HEALS = new ConcurrentHashMap<UUID, ActiveSelfHeal>();

    public static void applySpeedModifier(ServerPlayer player) {
        AttributeInstance speedAttribute = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttribute != null && speedAttribute.getModifier(SELF_HEAL_SPEED_MODIFIER_UUID) == null) {
            speedAttribute.addTransientModifier(new AttributeModifier(SELF_HEAL_SPEED_MODIFIER_UUID, "eutility_self_heal_speed_penalty", -0.8, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
    }

    public static void removeSpeedModifier(ServerPlayer player) {
        AttributeInstance speedAttribute = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttribute != null) {
            speedAttribute.removeModifier(SELF_HEAL_SPEED_MODIFIER_UUID);
        }
    }

    public static boolean isHealing(Player player) {
        if (player == null) {
            return false;
        }
        return ACTIVE_HEALS.containsKey(player.getUUID());
    }

    public static void startSelfHeal(ServerPlayer player, ItemStack stack, boolean isMedkit, int tier) {
        MedicalConfigManager.MedicalItemConfig itemConfig;
        boolean offHandUse;
        if (player == null) {
            return;
        }
        if (DownedManager.isDowned((Player)player)) {
            ModNetwork.sendGuiNotification(player, "Nu te poti trata cand esti doborat!", -52429);
            return;
        }
        if (HandcuffManager.isHandcuffed((Player)player)) {
            ModNetwork.sendGuiNotification(player, "Nu te poti trata cand esti incatusat!", -52429);
            return;
        }
        if (player.getHealth() >= player.getMaxHealth()) {
            ModNetwork.sendGuiNotification(player, "Ai deja viata plina!", -171);
            return;
        }
        ItemStack mainHand = player.getMainHandItem();
        ItemStack offHand = player.getOffhandItem();
        boolean mainHandUse = mainHand.getItem() == stack.getItem();
        offHandUse = offHand.getItem() == stack.getItem();
        if (mainHandUse) {
            if (!offHand.isEmpty()) {
                ModNetwork.sendGuiNotification(player, "Trebuie sa ai cealalta mana libera!", -52429);
                return;
            }
        } else if (offHandUse && !mainHand.isEmpty()) {
            ModNetwork.sendGuiNotification(player, "Trebuie sa ai cealalta mana libera!", -52429);
            return;
        }
        int totalTicks = (itemConfig = MedicalConfigManager.getConfig(stack)) != null ? itemConfig.useTicks : (isMedkit ? 340 : 200);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 1.0f, 0.8f);
        SelfHealManager.applySpeedModifier(player);
        ActiveSelfHeal heal = new ActiveSelfHeal(stack.copy(), isMedkit, tier, player.getX(), player.getY(), player.getZ(), totalTicks);
        ACTIVE_HEALS.put(player.getUUID(), heal);
        ModNetwork.sendToPlayer(new S2C_SyncSelfHealState(true, totalTicks, isMedkit), player);
    }

    public static void tickPlayerHeal(ServerPlayer player) {
        boolean holdingInOff;
        ActiveSelfHeal heal = ACTIVE_HEALS.get(player.getUUID());
        if (heal == null) {
            return;
        }
        if (DownedManager.isDowned((Player)player) || HandcuffManager.isHandcuffed((Player)player)) {
            SelfHealManager.cancelSelfHeal(player, "Tratamentul a fost intrerupt!");
            return;
        }
        ItemStack mainHand = player.getMainHandItem();
        ItemStack offHand = player.getOffhandItem();
        boolean holdingInMain = mainHand.getItem() == heal.itemStack.getItem();
        holdingInOff = offHand.getItem() == heal.itemStack.getItem();
        if (!holdingInMain && !holdingInOff) {
            SelfHealManager.cancelSelfHeal(player, "Ai schimbat itemul din mana!");
            return;
        }
        if (holdingInMain && !offHand.isEmpty()) {
            SelfHealManager.cancelSelfHeal(player, "Trebuie sa ai cealalta mana libera!");
            return;
        }
        if (holdingInOff && !mainHand.isEmpty()) {
            SelfHealManager.cancelSelfHeal(player, "Trebuie sa ai cealalta mana libera!");
            return;
        }
        ++heal.ticksElapsed;
        if (heal.ticksElapsed >= heal.totalTicks) {
            SelfHealManager.completeSelfHeal(player, heal);
        }
    }

    public static void cancelSelfHeal(ServerPlayer player, String reason) {
        if (player == null) {
            return;
        }
        if (ACTIVE_HEALS.remove(player.getUUID()) != null) {
            SelfHealManager.removeSpeedModifier(player);
            ModNetwork.sendToPlayer(new S2C_SyncSelfHealState(false, 0, false), player);
            ModNetwork.sendGuiNotification(player, "Aplicare anulata: " + reason, -52429);
        }
    }

    public static void clearSelfHealOnDisconnect(ServerPlayer player) {
        if (player == null) {
            return;
        }
        if (ACTIVE_HEALS.remove(player.getUUID()) != null) {
            SelfHealManager.removeSpeedModifier(player);
        }
    }

    private static void completeSelfHeal(ServerPlayer player, ActiveSelfHeal heal) {
        int cooldownTicks;
        int regenAmplifier;
        int regenDurationTicks;
        float healthToAdd;
        boolean consumed = false;
        ItemStack mainHand = player.getMainHandItem();
        ItemStack offHand = player.getOffhandItem();
        if (mainHand.getItem() == heal.itemStack.getItem()) {
            if (!player.isCreative()) {
                mainHand.shrink(1);
            }
            consumed = true;
        } else if (offHand.getItem() == heal.itemStack.getItem()) {
            if (!player.isCreative()) {
                offHand.shrink(1);
            }
            consumed = true;
        }
        if (!consumed) {
            SelfHealManager.cancelSelfHeal(player, "Nu mai ai itemul in mana!");
            return;
        }
        ACTIVE_HEALS.remove(player.getUUID());
        SelfHealManager.removeSpeedModifier(player);
        ModNetwork.sendToPlayer(new S2C_SyncSelfHealState(false, 0, false), player);
        MedicalConfigManager.MedicalItemConfig itemConfig = MedicalConfigManager.getConfig(heal.itemStack);
        if (itemConfig != null) {
            healthToAdd = itemConfig.healthToAdd;
            regenDurationTicks = itemConfig.regenDurationTicks;
            regenAmplifier = itemConfig.regenAmplifier;
            cooldownTicks = itemConfig.cooldownTicks;
        } else {
            regenAmplifier = heal.isMedkit ? 1 : 0;
            if (heal.isMedkit) {
                if (heal.tier == 4) {
                    healthToAdd = 16.0f;
                    regenDurationTicks = 140;
                } else if (heal.tier == 3) {
                    healthToAdd = 14.0f;
                    regenDurationTicks = 120;
                } else if (heal.tier == 2) {
                    healthToAdd = 12.0f;
                    regenDurationTicks = 100;
                } else {
                    healthToAdd = 10.0f;
                    regenDurationTicks = 60;
                }
                cooldownTicks = 1200;
            } else {
                if (heal.tier == 5) {
                    healthToAdd = 10.0f;
                    regenDurationTicks = 140;
                } else if (heal.tier == 4) {
                    healthToAdd = 8.0f;
                    regenDurationTicks = 120;
                } else if (heal.tier == 3) {
                    healthToAdd = 6.0f;
                    regenDurationTicks = 100;
                } else if (heal.tier == 2) {
                    healthToAdd = 4.0f;
                    regenDurationTicks = 80;
                } else {
                    healthToAdd = 2.0f;
                    regenDurationTicks = 60;
                }
                cooldownTicks = 700;
            }
        }
        float currentHealth = player.getHealth();
        float maxHealth = player.getMaxHealth();
        player.setHealth(Math.min(maxHealth, currentHealth + healthToAdd));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, regenDurationTicks, regenAmplifier));
        player.getPersistentData().putInt("eutility.allowed_regen_ticks", regenDurationTicks);
        SelfHealManager.applyGlobalCooldown(player, cooldownTicks);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.2f);
        ModNetwork.sendGuiNotification(player, "Tratament finalizat cu succes!", -11141291);
    }

    private static void applyGlobalCooldown(ServerPlayer player, int ticks) {
        Item[] medicalItems;
        for (Item item : medicalItems = new Item[]{(Item)ModItems.M_BANDAGE1.get(), (Item)ModItems.M_BANDAGE2.get(), (Item)ModItems.M_BANDAGE3.get(), (Item)ModItems.M_BANDAGE4.get(), (Item)ModItems.M_BANDAGE5.get(), (Item)ModItems.M_MEDKIT1.get(), (Item)ModItems.M_MEDKIT2.get(), (Item)ModItems.M_MEDKIT3.get(), (Item)ModItems.M_MEDKIT4.get()}) {
            player.getCooldowns().addCooldown(item, ticks);
        }
    }

    public static class ActiveSelfHeal {
        public final ItemStack itemStack;
        public final boolean isMedkit;
        public final int tier;
        public final double startX;
        public final double startY;
        public final double startZ;
        public final int totalTicks;
        public int ticksElapsed;

        public ActiveSelfHeal(ItemStack itemStack, boolean isMedkit, int tier, double x, double y, double z, int totalTicks) {
            this.itemStack = itemStack;
            this.isMedkit = isMedkit;
            this.tier = tier;
            this.startX = x;
            this.startY = y;
            this.startZ = z;
            this.totalTicks = totalTicks;
            this.ticksElapsed = 0;
        }
    }
}
