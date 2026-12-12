package ro.solarstudios.flowcity.fvehicle.client.handler;

import ro.solarstudios.flowcity.fvehicle.client.init.KeyBinds;
import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceControl;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceEntity;
import ro.solarstudios.flowcity.fvehicle.network.PacketHandler;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageAmbulanceControl;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageCycleSeats;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageSiren;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.loading.FMLLoader;
import ro.solarstudios.flowcity.fvehicle.compat.ClientHandcuffState;

public class InputHandler {
    @SubscribeEvent
    public void onKeyInput(InputEvent.Key event) {
        AmbulanceEntity ambulance;
        Entity nextSirenState2;
        PoweredVehicleEntity vehicle;
        Entity entity;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.screen != null) {
            return;
        }
        if (event.getAction() != 1) {
            return;
        }
        if (KeyBinds.KEY_CYCLE_SEATS.isDown()) {
            if (ClientHandcuffState.isCuffed((UUID)minecraft.player.getUUID())) {
                return;
            }
            if (minecraft.player.getVehicle() instanceof VehicleEntity) {
                PacketHandler.instance.sendToServer(new MessageCycleSeats());
            }
        }
        if (KeyBinds.KEY_HORN.getKey().getType() == InputConstants.Type.KEYSYM && event.getKey() == KeyBinds.KEY_HORN.getKey().getValue() && !Screen.hasControlDown() && (entity = minecraft.player.getVehicle()) instanceof PoweredVehicleEntity && (vehicle = (PoweredVehicleEntity)entity).getSirenSound() != null && vehicle.canOperateSiren((Player)minecraft.player)) {
            boolean nextSirenStateH = !vehicle.getSiren();
            vehicle.setSirenFromToggle(nextSirenStateH);
            PacketHandler.instance.sendToServer(new MessageSiren(nextSirenStateH));
            String text = vehicle instanceof AmbulanceEntity ? (nextSirenStateH ? "[Ambulanta 112] Sirena si girofarurile au fost pornite." : "[Ambulanta 112] Sirena si girofarurile au fost oprite.") : (nextSirenStateH ? "[Sirena] Sirena pornita." : "[Sirena] Sirena oprita.");
            minecraft.player.displayClientMessage((Component)Component.literal((String)text).withStyle(nextSirenStateH ? ChatFormatting.AQUA : ChatFormatting.GRAY), true);
        }
        if (KeyBinds.KEY_HEADLIGHTS.isActiveAndMatches(InputConstants.getKey((int)event.getKey(), (int)event.getScanCode())) && !Screen.hasControlDown() && (nextSirenState2 = minecraft.player.getVehicle()) instanceof AmbulanceEntity && (ambulance = (AmbulanceEntity)nextSirenState2).canSelect((Player)minecraft.player, AmbulanceControl.HEADLIGHTS)) {
            boolean nextHeadlights = !ambulance.active(AmbulanceControl.HEADLIGHTS);
            PacketHandler.instance.sendToServer(new MessageAmbulanceControl(ambulance.getUUID(), AmbulanceControl.HEADLIGHTS, nextHeadlights));
        }
        if (!FMLLoader.isProduction() && event.getKey() == 93) {
            VehicleProperties.reloadAllProperties();
        }
    }
}
