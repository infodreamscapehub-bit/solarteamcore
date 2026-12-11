package ro.solarstudios.flowcity.egk.utility.ecoinshop.network;

import java.util.ArrayList;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopModels;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopPermissions;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopRateLimiter;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopRepository;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopVehicleService;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.ECoinShopCodec;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.ECoinShopNetwork;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.S2C_ECoinMessage;
import ro.solarstudios.flowcity.egk.net.EgkNet;

public record C2S_SaveECoinProduct(ECoinShopModels.ProductDraft draft) {
    public C2S_SaveECoinProduct(FriendlyByteBuf b) {
        this(ECoinShopCodec.readProductDraft(b));
    }

    public void encode(FriendlyByteBuf b) {
        ECoinShopCodec.writeProductDraft(b, this.draft);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer p = ctx.getSender();
            if (p == null || !ECoinShopPermissions.admin(p) || !ECoinShopRateLimiter.allow(p.getUUID(), ECoinShopRateLimiter.Action.ADMIN)) {
                return;
            }
            ArrayList<ItemStack> stacks = new ArrayList<ItemStack>();
            for (int slot : this.draft.inventorySlots()) {
                if (slot < 0 || slot >= p.getInventory().getContainerSize()) {
                    return;
                }
                ItemStack real = p.getInventory().getItem(slot);
                if (real.isEmpty()) {
                    return;
                }
                stacks.add(real.copy());
            }
            ECoinShopRepository.VehicleTemplate vehicle = null;
            try {
                if (this.draft.vehicleAction() == 1) {
                    vehicle = ECoinShopVehicleService.capture(p);
                }
            }
            catch (Exception e) {
                EgkNet.sendToPlayer(new S2C_ECoinMessage(e.getMessage(), false), p);
                return;
            }
            ECoinShopRepository.saveProduct(this.draft, stacks, vehicle, p.getGameProfile().getName()).whenComplete((id, error) -> p.server.execute(() -> {
                EgkNet.sendToPlayer(new S2C_ECoinMessage(error == null ? "Produs salvat (#" + id + ")." : "Salvarea a esuat: " + error.getMessage(), error == null), p);
                ECoinShopNetwork.sendSnapshot(p, 0, true);
            }));
        });
        ctx.setPacketHandled(true);
    }
}
