package ro.solarstudios.flowcity.egk.jobs.cavou.network;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.cavou.client.ClientAccess;

public class ClientboundOpenMinigamePacket {
    private final BlockPos pos;
    private final int minigameType;
    private final List<ItemStack> previewItems;

    public ClientboundOpenMinigamePacket(BlockPos pos, int minigameType, List<ItemStack> previewItems) {
        this.pos = pos;
        this.minigameType = minigameType;
        this.previewItems = previewItems != null ? previewItems : Collections.emptyList();
    }

    public ClientboundOpenMinigamePacket(FriendlyByteBuf buf) {
        this.pos = buf.readBlockPos();
        this.minigameType = buf.readInt();
        this.previewItems = (List)buf.readCollection(ArrayList::new, FriendlyByteBuf::readItem);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBlockPos(this.pos);
        buf.writeInt(this.minigameType);
        buf.writeCollection(this.previewItems, FriendlyByteBuf::writeItem);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientAccess.openMinigameScreen(this.pos, this.minigameType, this.previewItems)));
        context.setPacketHandled(true);
        return true;
    }
}
