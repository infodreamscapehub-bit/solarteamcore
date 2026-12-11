package ro.solarstudios.flowcity.egk.ecase.core.block;

import java.util.Iterator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import ro.solarstudios.flowcity.egk.ecase.client.ClientAccess;
import ro.solarstudios.flowcity.egk.ecase.core.Crate;
import ro.solarstudios.flowcity.egk.ecase.core.CrateManager;
import ro.solarstudios.flowcity.egk.ecase.core.block.ModBlocks;
import ro.solarstudios.flowcity.egk.ecase.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.ecase.core.network.packet.PacketOpenCratesGui;

public class CrateBlockEntity
extends BlockEntity {
    private String crateId = "";
    private int tickCount = 0;
    private String lastKnownName = "";

    public CrateBlockEntity(BlockPos pos, BlockState state) {
        super((BlockEntityType)ModBlocks.CRATE_BLOCK_ENTITY.get(), pos, state);
    }

    public String getCrateId() {
        return this.crateId;
    }

    public void setCrateId(String crateId) {
        this.crateId = crateId;
        this.setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
            this.updateHologram();
        }
    }

    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("CrateId")) {
            this.crateId = tag.getString("CrateId");
        }
    }

    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("CrateId", this.crateId);
    }

    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create((BlockEntity)this);
    }

    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        this.saveAdditional(tag);
        return tag;
    }

    public void onLoad() {
        super.onLoad();
        if (this.level != null && !this.level.isClientSide()) {
            this.updateHologram();
        }
    }

    public void onRightClick(Player player) {
        if (this.level != null && !this.level.isClientSide() && player instanceof ServerPlayer) {
            ServerPlayer serverPlayer = (ServerPlayer)player;
            if (this.crateId == null || this.crateId.isEmpty()) {
                player.sendSystemMessage((Component)Component.literal((String)"\u00a7cAcest block nu este legat de niciun crate!"));
                return;
            }
            Crate crate = CrateManager.getCrate(this.crateId);
            if (crate == null) {
                player.sendSystemMessage((Component)Component.literal((String)("\u00a7cEroare: Crate-ul '" + this.crateId + "' nu exista in baza de date!")));
                return;
            }
            if (!crate.isEnabled() && !serverPlayer.hasPermissions(2)) {
                player.sendSystemMessage((Component)Component.literal((String)"\u00a7cAcest crate este dezactivat temporar!"));
                return;
            }
            PacketOpenCratesGui packet = new PacketOpenCratesGui(CrateManager.getVisibleCratesFor(serverPlayer), this.crateId, serverPlayer.hasPermissions(2));
            ModNetwork.sendToPlayer(packet, serverPlayer);
        }
    }

    public void updateHologram() {
        if (this.level == null || this.level.isClientSide()) {
            return;
        }
        if (this.crateId == null || this.crateId.isEmpty()) {
            return;
        }
        double x = (double)this.worldPosition.getX() + 0.5;
        double y = (double)this.worldPosition.getY() + 1.25;
        double z = (double)this.worldPosition.getZ() + 0.5;
        AABB aabb = new AABB(x - 0.1, y - 0.1, z - 0.1, x + 0.1, y + 0.1, z + 0.1);
        List list = this.level.getEntitiesOfClass(Display.TextDisplay.class, aabb);
        Display.TextDisplay display = null;
        if (!list.isEmpty()) {
            display = (Display.TextDisplay)list.get(0);
            for (int i = 1; i < list.size(); ++i) {
                ((Display.TextDisplay)list.get(i)).discard();
            }
        }
        if (display == null && (display = (Display.TextDisplay)EntityType.TEXT_DISPLAY.create(this.level)) != null) {
            CompoundTag nbt = new CompoundTag();
            nbt.putString("billboard", "center");
            nbt.putInt("background", 0);
            nbt.putBoolean("shadow", true);
            nbt.putBoolean("default_background", false);
            display.load(nbt);
            display.setPos(x, y, z);
            display.addTag("ecase_hologram");
            this.level.addFreshEntity((Entity)display);
        }
        if (display != null) {
            display.addTag("ecase_hologram");
            Crate crate = CrateManager.getCrate(this.crateId);
            String displayName = crate != null ? crate.getDisplayName() : "Crate";
            String text = "\u00a7b\u00a7l" + displayName + "\n\u00a7aClick Dreapta";
            CompoundTag nbt = new CompoundTag();
            nbt.putString("text", Component.Serializer.toJson((Component)Component.literal((String)text)));
            display.load(nbt);
            display.setPos(x, y, z);
            this.lastKnownName = displayName;
        }
    }

    public void removeHologram() {
        if (this.level == null || this.level.isClientSide()) {
            return;
        }
        double x = (double)this.worldPosition.getX() + 0.5;
        double y = (double)this.worldPosition.getY() + 1.25;
        double z = (double)this.worldPosition.getZ() + 0.5;
        AABB aabb = new AABB(x - 0.1, y - 0.1, z - 0.1, x + 0.1, y + 0.1, z + 0.1);
        List list = this.level.getEntitiesOfClass(Display.TextDisplay.class, aabb);
        Iterator iterator = list.iterator();
        while (iterator.hasNext()) {
            Display.TextDisplay entity = (Display.TextDisplay)iterator.next();
            entity.discard();
        }
        return;
    }

    private Crate getClientCrate() {
        Crate c;
        Iterator<Crate> iterator = ClientAccess.SYNCED_CRATES.iterator();
        do {
            if (iterator.hasNext()) continue;
            return null;
        } while (!(c = iterator.next()).getId().equalsIgnoreCase(this.crateId));
        return c;
    }

    private void spawnParticles() {
        if (this.level == null || this.crateId.isEmpty()) {
            return;
        }
        if (this.level.random.nextInt(4) != 0) {
            return;
        }
        Crate crate = this.getClientCrate();
        if (crate == null) {
            return;
        }
        String pType = crate.getParticles();
        if ("NONE".equalsIgnoreCase(pType)) {
            return;
        }
        SimpleParticleType options = null;
        switch (pType.toUpperCase()) {
            case "FLAME": {
                options = ParticleTypes.FLAME;
                break;
            }
            case "GOLD": {
                options = ParticleTypes.END_ROD;
                break;
            }
            case "PORTAL": {
                options = ParticleTypes.PORTAL;
                break;
            }
            case "HEART": {
                options = ParticleTypes.HEART;
                break;
            }
            case "SMOKE": {
                options = ParticleTypes.SMOKE;
                break;
            }
        }
        if (options != null) {
            double px = (double)this.worldPosition.getX() + 0.2 + this.level.random.nextDouble() * 0.6;
            double py = (double)this.worldPosition.getY() + 0.1 + this.level.random.nextDouble() * 0.8;
            double pz = (double)this.worldPosition.getZ() + 0.2 + this.level.random.nextDouble() * 0.6;
            this.level.addParticle((ParticleOptions)options, px, py, pz, 0.0, 0.02, 0.0);
        }
    }

    public static <T extends BlockEntity> void tick(Level level, BlockPos pos, BlockState state, T blockEntity) {
        if (blockEntity instanceof CrateBlockEntity) {
            CrateBlockEntity crateBe = (CrateBlockEntity)blockEntity;
            if (level.isClientSide()) {
                crateBe.spawnParticles();
            } else {
                ++crateBe.tickCount;
                if (crateBe.tickCount % 40 == 0) {
                    String currentName;
                    Crate crate = CrateManager.getCrate(crateBe.crateId);
                    String string = currentName = crate != null ? crate.getDisplayName() : "";
                    if (!currentName.equals(crateBe.lastKnownName)) {
                        crateBe.updateHologram();
                    }
                }
            }
        }
    }
}
