package ro.solarstudios.flowcity.egk.jobs.cavou.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.cavou.config.ModCommonConfigs;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;

public class ServerboundSaveConfigPacket {
    private final double bronzeChance;
    private final int bronzeMin;
    private final int bronzeMax;
    private final double silverChance;
    private final int silverMin;
    private final int silverMax;
    private final double goldChance;
    private final int goldMin;
    private final int goldMax;
    private final double daggerChance;
    private final double goldChainChance;
    private final int goldChainMin;
    private final int goldChainMax;
    private final double goldRingChance;
    private final int goldRingMin;
    private final int goldRingMax;
    private final double royalCrownChance;
    private final int royalCrownMin;
    private final int royalCrownMax;
    private final double silverChainChance;
    private final int silverChainMin;
    private final int silverChainMax;
    private final double silverRingChance;
    private final int silverRingMin;
    private final int silverRingMax;
    private final double aluminumTeethChance;
    private final int aluminumTeethMin;
    private final int aluminumTeethMax;
    private final double aluminumDogTagChance;
    private final int aluminumDogTagMin;
    private final int aluminumDogTagMax;
    private final int cooldownMinutes;
    private final int merchantDespawnSeconds;
    private final int merchantWalkRadius;
    private final int robStartHour;
    private final int robEndHour;

    public ServerboundSaveConfigPacket(double bronzeChance, int bronzeMin, int bronzeMax, double silverChance, int silverMin, int silverMax, double goldChance, int goldMin, int goldMax, double daggerChance, double goldChainChance, int goldChainMin, int goldChainMax, double goldRingChance, int goldRingMin, int goldRingMax, double royalCrownChance, int royalCrownMin, int royalCrownMax, double silverChainChance, int silverChainMin, int silverChainMax, double silverRingChance, int silverRingMin, int silverRingMax, double aluminumTeethChance, int aluminumTeethMin, int aluminumTeethMax, double aluminumDogTagChance, int aluminumDogTagMin, int aluminumDogTagMax, int cooldownMinutes, int merchantDespawnSeconds, int merchantWalkRadius, int robStartHour, int robEndHour) {
        this.bronzeChance = bronzeChance;
        this.bronzeMin = bronzeMin;
        this.bronzeMax = bronzeMax;
        this.silverChance = silverChance;
        this.silverMin = silverMin;
        this.silverMax = silverMax;
        this.goldChance = goldChance;
        this.goldMin = goldMin;
        this.goldMax = goldMax;
        this.daggerChance = daggerChance;
        this.goldChainChance = goldChainChance;
        this.goldChainMin = goldChainMin;
        this.goldChainMax = goldChainMax;
        this.goldRingChance = goldRingChance;
        this.goldRingMin = goldRingMin;
        this.goldRingMax = goldRingMax;
        this.royalCrownChance = royalCrownChance;
        this.royalCrownMin = royalCrownMin;
        this.royalCrownMax = royalCrownMax;
        this.silverChainChance = silverChainChance;
        this.silverChainMin = silverChainMin;
        this.silverChainMax = silverChainMax;
        this.silverRingChance = silverRingChance;
        this.silverRingMin = silverRingMin;
        this.silverRingMax = silverRingMax;
        this.aluminumTeethChance = aluminumTeethChance;
        this.aluminumTeethMin = aluminumTeethMin;
        this.aluminumTeethMax = aluminumTeethMax;
        this.aluminumDogTagChance = aluminumDogTagChance;
        this.aluminumDogTagMin = aluminumDogTagMin;
        this.aluminumDogTagMax = aluminumDogTagMax;
        this.cooldownMinutes = cooldownMinutes;
        this.merchantDespawnSeconds = merchantDespawnSeconds;
        this.merchantWalkRadius = merchantWalkRadius;
        this.robStartHour = robStartHour;
        this.robEndHour = robEndHour;
    }

    public ServerboundSaveConfigPacket(FriendlyByteBuf buf) {
        this.bronzeChance = buf.readDouble();
        this.bronzeMin = buf.readInt();
        this.bronzeMax = buf.readInt();
        this.silverChance = buf.readDouble();
        this.silverMin = buf.readInt();
        this.silverMax = buf.readInt();
        this.goldChance = buf.readDouble();
        this.goldMin = buf.readInt();
        this.goldMax = buf.readInt();
        this.daggerChance = buf.readDouble();
        this.goldChainChance = buf.readDouble();
        this.goldChainMin = buf.readInt();
        this.goldChainMax = buf.readInt();
        this.goldRingChance = buf.readDouble();
        this.goldRingMin = buf.readInt();
        this.goldRingMax = buf.readInt();
        this.royalCrownChance = buf.readDouble();
        this.royalCrownMin = buf.readInt();
        this.royalCrownMax = buf.readInt();
        this.silverChainChance = buf.readDouble();
        this.silverChainMin = buf.readInt();
        this.silverChainMax = buf.readInt();
        this.silverRingChance = buf.readDouble();
        this.silverRingMin = buf.readInt();
        this.silverRingMax = buf.readInt();
        this.aluminumTeethChance = buf.readDouble();
        this.aluminumTeethMin = buf.readInt();
        this.aluminumTeethMax = buf.readInt();
        this.aluminumDogTagChance = buf.readDouble();
        this.aluminumDogTagMin = buf.readInt();
        this.aluminumDogTagMax = buf.readInt();
        this.cooldownMinutes = buf.readInt();
        this.merchantDespawnSeconds = buf.readInt();
        this.merchantWalkRadius = buf.readInt();
        this.robStartHour = buf.readInt();
        this.robEndHour = buf.readInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeDouble(this.bronzeChance);
        buf.writeInt(this.bronzeMin);
        buf.writeInt(this.bronzeMax);
        buf.writeDouble(this.silverChance);
        buf.writeInt(this.silverMin);
        buf.writeInt(this.silverMax);
        buf.writeDouble(this.goldChance);
        buf.writeInt(this.goldMin);
        buf.writeInt(this.goldMax);
        buf.writeDouble(this.daggerChance);
        buf.writeDouble(this.goldChainChance);
        buf.writeInt(this.goldChainMin);
        buf.writeInt(this.goldChainMax);
        buf.writeDouble(this.goldRingChance);
        buf.writeInt(this.goldRingMin);
        buf.writeInt(this.goldRingMax);
        buf.writeDouble(this.royalCrownChance);
        buf.writeInt(this.royalCrownMin);
        buf.writeInt(this.royalCrownMax);
        buf.writeDouble(this.silverChainChance);
        buf.writeInt(this.silverChainMin);
        buf.writeInt(this.silverChainMax);
        buf.writeDouble(this.silverRingChance);
        buf.writeInt(this.silverRingMin);
        buf.writeInt(this.silverRingMax);
        buf.writeDouble(this.aluminumTeethChance);
        buf.writeInt(this.aluminumTeethMin);
        buf.writeInt(this.aluminumTeethMax);
        buf.writeDouble(this.aluminumDogTagChance);
        buf.writeInt(this.aluminumDogTagMin);
        buf.writeInt(this.aluminumDogTagMax);
        buf.writeInt(this.cooldownMinutes);
        buf.writeInt(this.merchantDespawnSeconds);
        buf.writeInt(this.merchantWalkRadius);
        buf.writeInt(this.robStartHour);
        buf.writeInt(this.robEndHour);
    }

    private boolean isValidChance(double chance) {
        return !Double.isNaN(chance) && !Double.isInfinite(chance) && chance >= 0.0 && chance <= 1.0;
    }

    private boolean isValidRange(int min, int max) {
        return min >= 1 && max >= 1 && min <= max && max <= 64;
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) {
                return;
            }
            if (!player.hasPermissions(2)) {
                ModNetwork.sendToPlayer(new PacketShowNotification("\u00a7c[Cavou] Salvare esuata: Sunt necesare permisiuni de administrator (OP nivel 2).", true), player);
                return;
            }
            if (!(this.isValidChance(this.bronzeChance) && this.isValidRange(this.bronzeMin, this.bronzeMax) && this.isValidChance(this.silverChance) && this.isValidRange(this.silverMin, this.silverMax) && this.isValidChance(this.goldChance) && this.isValidRange(this.goldMin, this.goldMax) && this.isValidChance(this.daggerChance) && this.isValidChance(this.goldChainChance) && this.isValidRange(this.goldChainMin, this.goldChainMax) && this.isValidChance(this.goldRingChance) && this.isValidRange(this.goldRingMin, this.goldRingMax) && this.isValidChance(this.royalCrownChance) && this.isValidRange(this.royalCrownMin, this.royalCrownMax) && this.isValidChance(this.silverChainChance) && this.isValidRange(this.silverChainMin, this.silverChainMax) && this.isValidChance(this.silverRingChance) && this.isValidRange(this.silverRingMin, this.silverRingMax) && this.isValidChance(this.aluminumTeethChance) && this.isValidRange(this.aluminumTeethMin, this.aluminumTeethMax) && this.isValidChance(this.aluminumDogTagChance) && this.isValidRange(this.aluminumDogTagMin, this.aluminumDogTagMax) && this.cooldownMinutes >= 1 && this.cooldownMinutes <= 1440 && this.merchantDespawnSeconds >= 0 && this.merchantDespawnSeconds <= 86400 && this.merchantWalkRadius >= 2 && this.merchantWalkRadius <= 100 && this.robStartHour >= 0 && this.robStartHour <= 23 && this.robEndHour >= 0 && this.robEndHour <= 23)) {
                ModNetwork.sendToPlayer(new PacketShowNotification("\u00a7c[Cavou] Salvare esuata: Au fost trimise valori invalide.", true), player);
                return;
            }
            ModCommonConfigs.BRONZE_COIN_CHANCE.set((Object)this.bronzeChance);
            ModCommonConfigs.BRONZE_COIN_MIN.set((Object)this.bronzeMin);
            ModCommonConfigs.BRONZE_COIN_MAX.set((Object)this.bronzeMax);
            ModCommonConfigs.SILVER_COIN_CHANCE.set((Object)this.silverChance);
            ModCommonConfigs.SILVER_COIN_MIN.set((Object)this.silverMin);
            ModCommonConfigs.SILVER_COIN_MAX.set((Object)this.silverMax);
            ModCommonConfigs.GOLD_COIN_CHANCE.set((Object)this.goldChance);
            ModCommonConfigs.GOLD_COIN_MIN.set((Object)this.goldMin);
            ModCommonConfigs.GOLD_COIN_MAX.set((Object)this.goldMax);
            ModCommonConfigs.GOLDEN_DAGGER_CHANCE.set((Object)this.daggerChance);
            ModCommonConfigs.GOLD_CHAIN_CHANCE.set((Object)this.goldChainChance);
            ModCommonConfigs.GOLD_CHAIN_MIN.set((Object)this.goldChainMin);
            ModCommonConfigs.GOLD_CHAIN_MAX.set((Object)this.goldChainMax);
            ModCommonConfigs.GOLD_RING_CHANCE.set((Object)this.goldRingChance);
            ModCommonConfigs.GOLD_RING_MIN.set((Object)this.goldRingMin);
            ModCommonConfigs.GOLD_RING_MAX.set((Object)this.goldRingMax);
            ModCommonConfigs.ROYAL_CROWN_CHANCE.set((Object)this.royalCrownChance);
            ModCommonConfigs.ROYAL_CROWN_MIN.set((Object)this.royalCrownMin);
            ModCommonConfigs.ROYAL_CROWN_MAX.set((Object)this.royalCrownMax);
            ModCommonConfigs.SILVER_CHAIN_CHANCE.set((Object)this.silverChainChance);
            ModCommonConfigs.SILVER_CHAIN_MIN.set((Object)this.silverChainMin);
            ModCommonConfigs.SILVER_CHAIN_MAX.set((Object)this.silverChainMax);
            ModCommonConfigs.SILVER_RING_CHANCE.set((Object)this.silverRingChance);
            ModCommonConfigs.SILVER_RING_MIN.set((Object)this.silverRingMin);
            ModCommonConfigs.SILVER_RING_MAX.set((Object)this.silverRingMax);
            ModCommonConfigs.ALUMINUM_TEETH_CHANCE.set((Object)this.aluminumTeethChance);
            ModCommonConfigs.ALUMINUM_TEETH_MIN.set((Object)this.aluminumTeethMin);
            ModCommonConfigs.ALUMINUM_TEETH_MAX.set((Object)this.aluminumTeethMax);
            ModCommonConfigs.ALUMINUM_DOG_TAG_CHANCE.set((Object)this.aluminumDogTagChance);
            ModCommonConfigs.ALUMINUM_DOG_TAG_MIN.set((Object)this.aluminumDogTagMin);
            ModCommonConfigs.ALUMINUM_DOG_TAG_MAX.set((Object)this.aluminumDogTagMax);
            ModCommonConfigs.COOLDOWN_MINUTES.set((Object)this.cooldownMinutes);
            ModCommonConfigs.MERCHANT_DESPAWN_SECONDS.set((Object)this.merchantDespawnSeconds);
            ModCommonConfigs.MERCHANT_WALK_RADIUS.set((Object)this.merchantWalkRadius);
            ModCommonConfigs.ROB_START_HOUR.set((Object)this.robStartHour);
            ModCommonConfigs.ROB_END_HOUR.set((Object)this.robEndHour);
            ModCommonConfigs.SPEC.save();
            ModNetwork.sendToPlayer(new PacketShowNotification("\u00a7a[Cavou] Configurarile au fost salvate cu succes si aplicate in timp real!", false), player);
        });
        context.setPacketHandled(true);
        return true;
    }
}
