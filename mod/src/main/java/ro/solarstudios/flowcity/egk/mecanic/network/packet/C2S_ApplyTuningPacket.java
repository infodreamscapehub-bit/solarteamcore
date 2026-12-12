package ro.solarstudios.flowcity.egk.mecanic.network.packet;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.HondaCbrRrEntity;
import ro.solarstudios.flowcity.fvehicle.item.EngineItem;
import ro.solarstudios.flowcity.fvehicle.item.HornItem;
import ro.solarstudios.flowcity.fvehicle.item.IDyeable;
import ro.solarstudios.flowcity.fvehicle.item.SpoilerItem;
import ro.solarstudios.flowcity.fvehicle.item.SteeringWheelItem;
import ro.solarstudios.flowcity.fvehicle.item.WheelItem;
import ro.solarstudios.flowcity.fvehicle.compat.GarageManager;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.egk.core.util.AdminLogger;
import ro.solarstudios.flowcity.egk.core.util.EconomyManager;
import ro.solarstudios.flowcity.egk.mecanic.EMecanic;
import ro.solarstudios.flowcity.egk.mecanic.logic.MechanicManager;
import ro.solarstudios.flowcity.egk.mecanic.logic.PermissionUtil;
import ro.solarstudios.flowcity.egk.mecanic.logic.PriceManager;
import ro.solarstudios.flowcity.egk.mecanic.network.ModNetwork;
import ro.solarstudios.flowcity.egk.mecanic.network.packet.S2C_ShowNotificationPacket;
import ro.solarstudios.flowcity.fvehicle.compat.BattlepassManager;

public class C2S_ApplyTuningPacket {
    private static final Set<UUID> activeTuningLocks = ConcurrentHashMap.newKeySet();
    private final int vehicleEntityId;
    private final ItemStack engineStack;
    private final ItemStack wheelStack;
    private final ItemStack steeringWheelStack;
    private final ItemStack spoilerStack;
    private final ItemStack hornStack;
    private final int color;

    public C2S_ApplyTuningPacket(int vehicleEntityId, ItemStack engine, ItemStack wheel, ItemStack steering, ItemStack spoiler, ItemStack horn, int color) {
        this.vehicleEntityId = vehicleEntityId;
        this.engineStack = engine;
        this.wheelStack = wheel;
        this.steeringWheelStack = steering;
        this.spoilerStack = spoiler;
        this.hornStack = horn;
        this.color = color;
    }

    public C2S_ApplyTuningPacket(FriendlyByteBuf buf) {
        this.vehicleEntityId = buf.readInt();
        this.engineStack = buf.readItem();
        this.wheelStack = buf.readItem();
        this.steeringWheelStack = buf.readItem();
        this.spoilerStack = buf.readItem();
        this.hornStack = buf.readItem();
        this.color = buf.readInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.vehicleEntityId);
        buf.writeItem(this.engineStack);
        buf.writeItem(this.wheelStack);
        buf.writeItem(this.steeringWheelStack);
        buf.writeItem(this.spoilerStack);
        buf.writeItem(this.hornStack);
        buf.writeInt(this.color);
    }

    public static int sanitizePaintColor(int color) {
        return color & 0xFFFFFF;
    }

    public static boolean isRestrictedChristmasLivery(PoweredVehicleEntity vehicle, int sanitizedColor) {
        return vehicle instanceof HondaCbrRrEntity && sanitizedColor == 1320989 && (vehicle.getColor() & 0xFFFFFF) != sanitizedColor;
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> {
            double price;
            boolean hornChanged;
            boolean spoilerChanged;
            boolean steeringChanged;
            double price2;
            boolean wheelItemChanged;
            boolean engineChanged;
            boolean isPoliceVehicle;
            ItemStack cleanWheel;
            ItemStack cleanEngine;
            ServerPlayer player = ctx.getSender();
            if (player == null) {
                return;
            }
            int sanitizedColor = C2S_ApplyTuningPacket.sanitizePaintColor(this.color);
            if (this.engineStack.getCount() > 1 || this.wheelStack.getCount() > 1 || this.steeringWheelStack.getCount() > 1 || this.spoilerStack.getCount() > 1 || this.hornStack.getCount() > 1) {
                ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Cantitate piese invalida!", true), player);
                return;
            }
            if (!this.engineStack.isEmpty() && !(this.engineStack.getItem() instanceof EngineItem)) {
                ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Item motor invalid!", true), player);
                return;
            }
            if (!this.wheelStack.isEmpty() && !(this.wheelStack.getItem() instanceof WheelItem)) {
                ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Item roata invalid!", true), player);
                return;
            }
            if (!this.steeringWheelStack.isEmpty() && !(this.steeringWheelStack.getItem() instanceof SteeringWheelItem)) {
                ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Item volan invalid!", true), player);
                return;
            }
            if (!this.spoilerStack.isEmpty() && !(this.spoilerStack.getItem() instanceof SpoilerItem)) {
                ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Item spoiler invalid!", true), player);
                return;
            }
            if (!this.hornStack.isEmpty() && !(this.hornStack.getItem() instanceof HornItem)) {
                ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Item claxon invalid!", true), player);
                return;
            }
            ItemStack itemStack = cleanEngine = this.engineStack.isEmpty() ? ItemStack.EMPTY : new ItemStack((ItemLike)this.engineStack.getItem());
            if (!this.wheelStack.isEmpty()) {
                ItemStack tempWheel = new ItemStack((ItemLike)this.wheelStack.getItem());
                if (this.wheelStack.getItem() instanceof IDyeable && this.wheelStack.hasTag()) {
                    int col = IDyeable.getColorFromStack(this.wheelStack);
                    ((IDyeable)tempWheel.getItem()).setColor(tempWheel, col);
                }
                cleanWheel = tempWheel;
            } else {
                cleanWheel = ItemStack.EMPTY;
            }
            ItemStack cleanSteering = this.steeringWheelStack.isEmpty() ? ItemStack.EMPTY : new ItemStack((ItemLike)this.steeringWheelStack.getItem());
            ItemStack cleanSpoiler = this.spoilerStack.isEmpty() ? ItemStack.EMPTY : new ItemStack((ItemLike)this.spoilerStack.getItem());
            ItemStack cleanHorn = this.hornStack.isEmpty() ? ItemStack.EMPTY : new ItemStack((ItemLike)this.hornStack.getItem());
            Entity entity = player.level().getEntity(this.vehicleEntityId);
            if (!(entity instanceof PoweredVehicleEntity)) {
                ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Vehicul invalid!", true), player);
                return;
            }
            PoweredVehicleEntity vehicle = (PoweredVehicleEntity)entity;
            if (vehicle.getPersistentData().getBoolean("IsJobVehicle") || vehicle.getPersistentData().getBoolean("IsTestDrive")) {
                ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Nu poti modifica un vehicul de test drive!", true), player);
                return;
            }
            ResourceLocation registryName = ForgeRegistries.ENTITY_TYPES.getKey((Object)vehicle.getType());
            boolean bl = isPoliceVehicle = registryName != null && registryName.getPath().contains("police") || "police".equalsIgnoreCase(vehicle.getPersistentData().getString("FactionOwner"));
            if (isPoliceVehicle && !player.hasPermissions(2)) {
                ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Vehiculele de politie pot fi tunate doar de catre administratori!", true), player);
                return;
            }
            if (player.distanceToSqr((Entity)vehicle) > PriceManager.getMaxEditDistanceSq()) {
                ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Esti prea departe de vehicul!", true), player);
                return;
            }
            if (!MechanicManager.isVehicleInMechanicZone(vehicle)) {
                ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Vehiculul nu este parcat pe un slot de mecanic!", true), player);
                return;
            }
            if (!MechanicManager.isVehicleOwner((Player)player, vehicle)) {
                ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Acest vehicul nu iti apartine!", true), player);
                return;
            }
            double totalCost = 0.0;
            boolean bl2 = engineChanged = cleanEngine.getItem() != vehicle.getEngineStack().getItem();
            if (engineChanged && !cleanEngine.isEmpty()) {
                double price3 = PriceManager.getPrice(cleanEngine.getItem().getDescriptionId());
                if (!Double.isFinite(price3) || price3 < 0.0) {
                    ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Aceasta piesa (motor) este dezactivata!", true), player);
                    return;
                }
                totalCost += price3;
            }
            ItemStack currentWheel = vehicle.getWheelStack();
            boolean bl3 = wheelItemChanged = cleanWheel.getItem() != currentWheel.getItem();
            if (wheelItemChanged) {
                if (!cleanWheel.isEmpty()) {
                    double price4 = PriceManager.getPrice(cleanWheel.getItem().getDescriptionId());
                    if (!Double.isFinite(price4) || price4 < 0.0) {
                        ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Aceasta piesa (roti) este dezactivata!", true), player);
                        return;
                    }
                    totalCost += price4;
                }
            } else {
                int newWheelColor;
                int currentWheelColor = currentWheel.isEmpty() ? -1 : IDyeable.getColorFromStack(currentWheel);
                int n = newWheelColor = cleanWheel.isEmpty() ? -1 : IDyeable.getColorFromStack(cleanWheel);
                if (newWheelColor != currentWheelColor && !currentWheel.isEmpty()) {
                    price2 = PriceManager.getPrice("wheel_color_change");
                    if (!Double.isFinite(price2) || price2 < 0.0) {
                        ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Schimbarea culorii rotilor este dezactivata!", true), player);
                        return;
                    }
                    totalCost += price2;
                }
            }
            boolean bl4 = steeringChanged = cleanSteering.getItem() != vehicle.getSteeringWheelStack().getItem();
            if (steeringChanged && !cleanSteering.isEmpty()) {
                double price5 = PriceManager.getPrice(cleanSteering.getItem().getDescriptionId());
                if (!Double.isFinite(price5) || price5 < 0.0) {
                    ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Aceasta piesa (volan) este dezactivata!", true), player);
                    return;
                }
                totalCost += price5;
            }
            boolean bl5 = spoilerChanged = cleanSpoiler.getItem() != vehicle.getSpoilerStack().getItem();
            if (spoilerChanged && !cleanSpoiler.isEmpty()) {
                price2 = PriceManager.getPrice(cleanSpoiler.getItem().getDescriptionId());
                if (!Double.isFinite(price2) || price2 < 0.0) {
                    ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Aceasta piesa (spoiler) este dezactivata!", true), player);
                    return;
                }
                totalCost += price2;
            }
            boolean bl6 = hornChanged = cleanHorn.getItem() != vehicle.getHornStack().getItem();
            if (hornChanged && !cleanHorn.isEmpty()) {
                price = PriceManager.getPrice(cleanHorn.getItem().getDescriptionId());
                if (!Double.isFinite(price) || price < 0.0) {
                    ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Aceasta piesa (claxon) este dezactivata!", true), player);
                    return;
                }
                totalCost += price;
            }
            if ((vehicle.getColor() & 0xFFFFFF) != sanitizedColor) {
                if (C2S_ApplyTuningPacket.isRestrictedChristmasLivery(vehicle, sanitizedColor) && !PermissionUtil.isOwnerRank(player)) {
                    ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Doar gradele de Owner pot aplica acest colant!", true), player);
                    return;
                }
                price = PriceManager.getPrice("color_change");
                if (!Double.isFinite(price) || price < 0.0) {
                    ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Schimbarea culorii vehiculului este dezactivata!", true), player);
                    return;
                }
                totalCost += price;
            }
            if (!Double.isFinite(totalCost) || totalCost < 0.0) {
                ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Pret total calculat invalid!", true), player);
                return;
            }
            if (totalCost == 0.0) {
                ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Nu s-a schimbat nimic!", true), player);
                return;
            }
            double cost = totalCost;
            UUID playerUUID = player.getUUID();
            MinecraftServer server = player.getServer();
            if (!activeTuningLocks.add(playerUUID)) {
                ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("O tranzactie este deja in curs!", true), player);
                return;
            }
            ((CompletableFuture)EconomyManager.getBankBalance(playerUUID).thenAccept(balance -> {
                if (balance < cost) {
                    activeTuningLocks.remove(playerUUID);
                    server.execute(() -> {
                        ServerPlayer p = server.getPlayerList().getPlayer(playerUUID);
                        if (p != null) {
                            ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Nu ai suficienti bani in contul bancar! Cost total: " + String.format("%.0f", cost) + " Lei.", true), p);
                        }
                    });
                    return;
                }
                ((CompletableFuture)EconomyManager.withdrawBank(playerUUID, cost).thenAccept(success -> {
                    if (success.booleanValue()) {
                        server.execute(() -> {
                            block25: {
                                try {
                                    PoweredVehicleEntity v;
                                    ServerPlayer p = server.getPlayerList().getPlayer(playerUUID);
                                    if (p == null || p.isRemoved()) {
                                        EconomyManager.depositBank(playerUUID, cost);
                                        return;
                                    }
                                    Entity vEntity = p.level().getEntity(this.vehicleEntityId);
                                    if (vEntity instanceof PoweredVehicleEntity && (v = (PoweredVehicleEntity)vEntity).isAlive() && p.distanceToSqr((Entity)v) <= PriceManager.getMaxEditDistanceSq() && MechanicManager.isVehicleInMechanicZone(v) && MechanicManager.isVehicleOwner((Player)p, v) && (!C2S_ApplyTuningPacket.isRestrictedChristmasLivery(v, sanitizedColor) || PermissionUtil.isOwnerRank(p))) {
                                        try {
                                            String val;
                                            boolean applyColor;
                                            String plate = v.getPersistentData().getString("LicensePlate");
                                            if (plate.isEmpty()) {
                                                plate = "FARA_PLACUTA";
                                            }
                                            boolean applyEngine = cleanEngine.getItem() != v.getEngineStack().getItem();
                                            boolean applyWheel = cleanWheel.getItem() != v.getWheelStack().getItem() || cleanWheel.getItem() instanceof IDyeable && !v.getWheelStack().isEmpty() && IDyeable.getColorFromStack(cleanWheel) != IDyeable.getColorFromStack(v.getWheelStack());
                                            boolean applySteering = cleanSteering.getItem() != v.getSteeringWheelStack().getItem();
                                            boolean applySpoiler = cleanSpoiler.getItem() != v.getSpoilerStack().getItem();
                                            boolean applyHorn = cleanHorn.getItem() != v.getHornStack().getItem();
                                            boolean bl = applyColor = (v.getColor() & 0xFFFFFF) != sanitizedColor;
                                            if (applyEngine) {
                                                val = cleanEngine.isEmpty() ? "Dezinstalat" : cleanEngine.getHoverName().getString().replaceAll("\u00a7.", "");
                                                AdminLogger.logTuningUpgrade(plate, "ENGINE", val, cost);
                                            }
                                            if (applyWheel) {
                                                val = cleanWheel.isEmpty() ? "Dezinstalat" : cleanWheel.getHoverName().getString().replaceAll("\u00a7.", "");
                                                AdminLogger.logTuningUpgrade(plate, "WHEEL", val, cost);
                                            }
                                            if (applySteering) {
                                                val = cleanSteering.isEmpty() ? "Dezinstalat" : cleanSteering.getHoverName().getString().replaceAll("\u00a7.", "");
                                                AdminLogger.logTuningUpgrade(plate, "STEERING", val, cost);
                                            }
                                            if (applySpoiler) {
                                                val = cleanSpoiler.isEmpty() ? "Dezinstalat" : cleanSpoiler.getHoverName().getString().replaceAll("\u00a7.", "");
                                                AdminLogger.logTuningUpgrade(plate, "SPOILER", val, cost);
                                            }
                                            if (applyHorn) {
                                                val = cleanHorn.isEmpty() ? "Dezinstalat" : cleanHorn.getHoverName().getString().replaceAll("\u00a7.", "");
                                                AdminLogger.logTuningUpgrade(plate, "HORN", val, cost);
                                            }
                                            if (applyColor) {
                                                AdminLogger.logTuningUpgrade(plate, "COLOR", String.format("#%06X", sanitizedColor), cost);
                                            }
                                        }
                                        catch (Exception plate) {
                                            // empty catch block
                                        }
                                        if (cleanEngine.getItem() != v.getEngineStack().getItem()) {
                                            v.setEngineStack(cleanEngine);
                                        }
                                        if (cleanWheel.getItem() != v.getWheelStack().getItem() || cleanWheel.getItem() instanceof IDyeable && !v.getWheelStack().isEmpty() && IDyeable.getColorFromStack(cleanWheel) != IDyeable.getColorFromStack(v.getWheelStack())) {
                                            v.setWheelStack(cleanWheel);
                                        }
                                        if (cleanSteering.getItem() != v.getSteeringWheelStack().getItem()) {
                                            v.setSteeringWheelStack(cleanSteering);
                                        }
                                        if (cleanSpoiler.getItem() != v.getSpoilerStack().getItem()) {
                                            v.setSpoilerStack(cleanSpoiler);
                                        }
                                        if (cleanHorn.getItem() != v.getHornStack().getItem()) {
                                            v.setHornStack(cleanHorn);
                                        }
                                        if ((v.getColor() & 0xFFFFFF) != sanitizedColor) {
                                            v.setColor(sanitizedColor);
                                        }
                                        try {
                                            GarageManager.saveVehicleTuning(p, v);
                                        }
                                        catch (Throwable t) {
                                            EMecanic.LOGGER.error("Eroare la salvarea automata a tuning-ului in garaj pentru entitatea " + v.getId(), t);
                                        }
                                        EconomyManager.logTransaction(playerUUID, "Tuning " + v.getType().getDescription().getString(), -cost, "PURCHASE", "eMecanic");
                                        try {
                                            BattlepassManager.onJobAction(p, "vehicle", "TUNE", "vehicle", (int)cost, 1);
                                            BattlepassManager.onJobAction(p, "custom", "TUNE", "vehicle", (int)cost, 1);
                                        }
                                        catch (Throwable throwable) {
                                            // empty catch block
                                        }
                                        ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Tuning-ul a fost aplicat cu succes! S-a retras suma de " + String.format("%.0f", cost) + " Lei.", false), p);
                                        break block25;
                                    }
                                    EconomyManager.depositBank(playerUUID, cost);
                                    ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Tranzactia a fost anulata deoarece vehiculul nu mai este disponibil sau esti prea departe!", true), p);
                                }
                                finally {
                                    activeTuningLocks.remove(playerUUID);
                                }
                            }
                        });
                    } else {
                        activeTuningLocks.remove(playerUUID);
                        server.execute(() -> {
                            ServerPlayer p = server.getPlayerList().getPlayer(playerUUID);
                            if (p != null) {
                                ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("A aparut o eroare la procesarea platii!", true), p);
                            }
                        });
                    }
                })).exceptionally(ex -> {
                    activeTuningLocks.remove(playerUUID);
                    EMecanic.LOGGER.error("Error withdrawing bank for player " + String.valueOf(playerUUID), ex);
                    return null;
                });
            })).exceptionally(ex -> {
                activeTuningLocks.remove(playerUUID);
                EMecanic.LOGGER.error("Error getting bank balance for player " + String.valueOf(playerUUID), ex);
                return null;
            });
        });
        ctx.setPacketHandled(true);
        return true;
    }
}
