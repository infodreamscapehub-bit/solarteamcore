package ro.solarstudios.flowcity.egk.ecapes;

import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ro.solarstudios.flowcity.egk.ecapes.database.ModDatabase;
import ro.solarstudios.flowcity.egk.ecapes.network.ModNetwork;
import ro.solarstudios.flowcity.egk.ecapes.network.packet.S2C_SyncCapesPacket;

public class ECapes {
    public static final String MODID = "flowcitycore";
    public static final Logger LOGGER = LogManager.getLogger();

    /** Pornit din EgkInit (inainte era un mod separat). */
    public static void init(IEventBus modEventBus) {
        ECapes self = new ECapes();
        modEventBus.addListener(self::commonSetup);
        modEventBus.addListener(self::clientSetup);
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) {
            modEventBus.addListener(ro.solarstudios.flowcity.egk.ecapes.client.FlowCapeLayer::addLayers);
        }
        MinecraftForge.EVENT_BUS.register(self);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> ModNetwork.register());
    }

    private void clientSetup(FMLClientSetupEvent event) {
    }

    @SubscribeEvent(priority=EventPriority.LOW)
    public void onServerAboutToStart(ServerAboutToStartEvent event) {
        ModDatabase.init();
    }

    @SubscribeEvent
    public void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        Player player = event.getEntity();
        if (player instanceof ServerPlayer) {
            ServerPlayer player2 = (ServerPlayer)player;
            ModDatabase.getAllActiveCapes().thenAccept(capes -> player2.server.execute(() -> ModNetwork.sendToPlayer(new S2C_SyncCapesPacket((Map<UUID, String>)capes, true), player2)));
        }
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
    }
}
