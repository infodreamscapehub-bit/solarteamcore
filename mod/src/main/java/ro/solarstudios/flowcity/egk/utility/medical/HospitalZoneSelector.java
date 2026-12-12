package ro.solarstudios.flowcity.egk.utility.medical;

import java.io.UncheckedIOException;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import ro.solarstudios.flowcity.egk.utility.EUtility;
import ro.solarstudios.flowcity.egk.utility.logic.HospitalManager;

public final class HospitalZoneSelector
extends Item {
    private static final String SELECTION = "egk.HospitalSelection";

    public HospitalZoneSelector() {
        super(new Item.Properties().stacksTo(1));
    }

    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        if (!(player instanceof ServerPlayer)) {
            return InteractionResult.SUCCESS;
        }
        ServerPlayer admin = (ServerPlayer)player;
        if (!admin.hasPermissions(2)) {
            admin.displayClientMessage((Component)Component.literal((String)"Doar un administrator poate delimita spitalul."), true);
            return InteractionResult.FAIL;
        }
        BlockPos pos = context.getClickedPos();
        CompoundTag data = admin.getPersistentData();
        String dim = admin.level().dimension().location().toString();
        CompoundTag selection = data.getCompound(SELECTION);
        if (admin.isShiftKeyDown() || !dim.equals(selection.getString("Dimension"))) {
            selection = new CompoundTag();
            selection.putString("Dimension", dim);
            selection.putLong("Pos1", pos.asLong());
            data.put(SELECTION, (Tag)selection);
            admin.sendSystemMessage((Component)Component.literal((String)("Spital Pos1: " + pos.toShortString() + ". Click dreapta pe coltul opus pentru Pos2.")));
        } else {
            BlockPos first = BlockPos.of((long)selection.getLong("Pos1"));
            try {
                HospitalManager.defineWard(admin, HospitalManager.Ward.between(first, pos));
            }
            catch (UncheckedIOException failure) {
                EUtility.LOGGER.error("Failed to save hospital zone", (Throwable)failure);
                admin.sendSystemMessage((Component)Component.literal((String)"Zona nu a fost salvata. Repeta selectia Pos2."));
                return InteractionResult.FAIL;
            }
            data.remove(SELECTION);
            admin.sendSystemMessage((Component)Component.literal((String)("Zona spitalului salvata de la " + first.toShortString() + " la " + pos.toShortString() + ".")));
        }
        return InteractionResult.CONSUME;
    }

    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add((Component)Component.translatable((String)"item.egk.hospital_zone_selector.hint"));
    }
}
