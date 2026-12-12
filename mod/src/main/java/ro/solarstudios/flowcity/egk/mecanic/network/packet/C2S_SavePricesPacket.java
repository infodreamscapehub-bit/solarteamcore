package ro.solarstudios.flowcity.egk.mecanic.network.packet;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.maps.util.PermissionHelper;
import ro.solarstudios.flowcity.egk.mecanic.EMecanic;
import ro.solarstudios.flowcity.egk.mecanic.logic.PriceManager;
import ro.solarstudios.flowcity.egk.mecanic.network.ModNetwork;
import ro.solarstudios.flowcity.egk.mecanic.network.packet.S2C_ShowNotificationPacket;

public class C2S_SavePricesPacket {
    private final Map<String, Double> newPrices;

    public C2S_SavePricesPacket(Map<String, Double> newPrices) {
        this.newPrices = newPrices;
    }

    public C2S_SavePricesPacket(FriendlyByteBuf buf) {
        int size = buf.readInt();
        if (size < 0 || size > 500) {
            throw new IllegalArgumentException("Marime invalida a pachetului de preturi!");
        }
        this.newPrices = new HashMap<String, Double>(size);
        for (int i = 0; i < size; ++i) {
            this.newPrices.put(buf.readUtf(128), buf.readDouble());
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.newPrices.size());
        for (Map.Entry<String, Double> entry : this.newPrices.entrySet()) {
            buf.writeUtf(entry.getKey(), 128);
            buf.writeDouble(entry.getValue().doubleValue());
        }
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) {
                return;
            }
            if (!PermissionHelper.checkPermission(player, "emecanic.command.admin")) {
                ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Nu ai permisiunea sa faci asta!", true), player);
                return;
            }
            for (Map.Entry<String, Double> entry : this.newPrices.entrySet()) {
                double val = entry.getValue();
                if (Double.isNaN(val) || Double.isInfinite(val) || val < 0.0 && val != -1.0) {
                    EMecanic.LOGGER.warn("Jucatorul {} a trimis un pret invalid ({}) pentru piesa {}", (Object)player.getName().getString(), (Object)val, (Object)entry.getKey());
                    continue;
                }
                PriceManager.updatePrice(entry.getKey(), val);
            }
            ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Preturile de tuning au fost salvate cu succes!", false), player);
        });
        ctx.setPacketHandled(true);
        return true;
    }
}
