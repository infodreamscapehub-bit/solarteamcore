package ro.solarstudios.flowcity.egk.utility.network.packet;

import com.google.gson.Gson;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.maps.util.PermissionHelper;
import ro.solarstudios.flowcity.egk.utility.logic.MedicalConfigManager;
import ro.solarstudios.flowcity.egk.utility.network.ModNetwork;
import ro.solarstudios.flowcity.egk.utility.network.packet.S2C_SyncMedicalConfig;

public class C2S_SaveMedicalConfig {
    private final String jsonConfig;

    public C2S_SaveMedicalConfig(String jsonConfig) {
        this.jsonConfig = jsonConfig;
    }

    public C2S_SaveMedicalConfig(FriendlyByteBuf buf) {
        this.jsonConfig = buf.readUtf(262144);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.jsonConfig, 262144);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) {
                return;
            }
            if (player.hasPermissions(2) || PermissionHelper.hasRawPermission(player, "eutility.medical.admin")) {
                try {
                    MedicalConfigManager.ConfigHolder holder = (MedicalConfigManager.ConfigHolder)new Gson().fromJson(this.jsonConfig, MedicalConfigManager.ConfigHolder.class);
                    if (holder != null && holder.items != null) {
                        this.sanitizeConfig(holder);
                        MedicalConfigManager.updateConfig(holder);
                        CompletableFuture.runAsync(MedicalConfigManager::save);
                        player.sendSystemMessage((Component)Component.literal((String)"\u00a76[Medical] \u00a7aConfiguratia medicala a fost salvata cu succes!"));
                        String updatedJson = new Gson().toJson(MedicalConfigManager.getFullConfig());
                        ModNetwork.sendToAll(new S2C_SyncMedicalConfig(updatedJson));
                    }
                }
                catch (Exception e) {
                    player.sendSystemMessage((Component)Component.literal((String)"\u00a76[Medical] \u00a7cEroare la salvarea configuratiei!"));
                    e.printStackTrace();
                }
            }
        });
        context.setPacketHandled(true);
        return true;
    }

    private void sanitizeConfig(MedicalConfigManager.ConfigHolder holder) {
        if (holder == null || holder.items == null) {
            return;
        }
        for (Map.Entry<String, MedicalConfigManager.MedicalItemConfig> entry : holder.items.entrySet()) {
            MedicalConfigManager.MedicalItemConfig item = entry.getValue();
            if (item == null) continue;
            item.cooldownTicks = Math.max(0, Math.min(72000, item.cooldownTicks));
            item.useTicks = Math.max(10, Math.min(1200, item.useTicks));
            item.healthToAdd = Math.max(0.0f, Math.min(100.0f, item.healthToAdd));
            item.regenDurationTicks = Math.max(0, Math.min(12000, item.regenDurationTicks));
            item.regenAmplifier = Math.max(0, Math.min(5, item.regenAmplifier));
            item.reviveHp = Math.max(1.0f, Math.min(100.0f, item.reviveHp));
            item.debuffWeaknessTicks = Math.max(0, Math.min(24000, item.debuffWeaknessTicks));
            item.debuffWeaknessAmplifier = Math.max(0, Math.min(5, item.debuffWeaknessAmplifier));
            item.debuffSlownessTicks = Math.max(0, Math.min(24000, item.debuffSlownessTicks));
            item.debuffSlownessAmplifier = Math.max(0, Math.min(5, item.debuffSlownessAmplifier));
            item.stabilizeSeconds = Math.max(1, Math.min(3600, item.stabilizeSeconds));
            if (item.permissionNode != null) continue;
            item.permissionNode = "";
        }
    }
}
