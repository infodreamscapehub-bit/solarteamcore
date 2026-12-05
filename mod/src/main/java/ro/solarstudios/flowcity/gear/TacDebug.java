package ro.solarstudios.flowcity.gear;

import com.mojang.brigadier.Command;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.FlowCity;

/** Client: /vestdebug arata ce vede clientul (item pe piept, textura, model, contor randari) + golire cache la reload. */
public final class TacDebug {
    private TacDebug() {}

    @Mod.EventBusSubscriber(modid = FlowCity.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModBus {
        @SubscribeEvent
        public static void reload(RegisterClientReloadListenersEvent e) {
            e.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) rm -> TacModels.clear());
        }
    }

    @Mod.EventBusSubscriber(modid = FlowCity.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class ForgeBus {
        @SubscribeEvent
        public static void cmd(RegisterClientCommandsEvent e) {
            e.getDispatcher().register(net.minecraft.commands.Commands.literal("vestdebug").executes(c -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.player == null) return 0;
                ItemStack st = mc.player.getItemBySlot(EquipmentSlot.CHEST);
                String info;
                if (st.getItem() instanceof TacVestItem v) {
                    ResourceLocation tex = new ResourceLocation(FlowCity.MODID, "textures/models/armor/" + v.vest().id() + ".png");
                    boolean has = mc.getResourceManager().getResource(tex).isPresent();
                    String baked;
                    try {
                        baked = TacModels.model(v.vest().id()) != null ? "OK" : "null";
                    } catch (Throwable t) {
                        baked = "EROARE " + t;
                    }
                    info = "vesta=" + v.vest().id() + " textura=" + (has ? "gasita" : "LIPSA") + " model=" + baked + " randari=" + TacModels.rendered
                            + " camera=" + (mc.options.getCameraType().isFirstPerson() ? "persoana intai (vesta nu se vede pe propriul corp, apasa F5)" : "persoana a 3-a");
                } else {
                    info = "pe piept ai: " + st.getItem() + " (nu e o vesta FlowCity pe client)";
                }
                mc.player.sendSystemMessage(Component.literal("[vestdebug] " + info));
                return Command.SINGLE_SUCCESS;
            }));
        }
    }
}
