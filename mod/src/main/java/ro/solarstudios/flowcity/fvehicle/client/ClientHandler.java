package ro.solarstudios.flowcity.fvehicle.client;

import ro.solarstudios.flowcity.fvehicle.client.ClientEvents;
import ro.solarstudios.flowcity.fvehicle.client.ClientRayTraceRegistry;
import ro.solarstudios.flowcity.fvehicle.client.EntityRayTracer;
import ro.solarstudios.flowcity.fvehicle.client.handler.CameraHandler;
import ro.solarstudios.flowcity.fvehicle.client.handler.ControllerHandler;
import ro.solarstudios.flowcity.fvehicle.client.handler.FuelingHandler;
import ro.solarstudios.flowcity.fvehicle.client.handler.HeldVehicleHandler;
import ro.solarstudios.flowcity.fvehicle.client.handler.InputHandler;
import ro.solarstudios.flowcity.fvehicle.client.handler.OverlayHandler;
import ro.solarstudios.flowcity.fvehicle.client.handler.PlayerModelHandler;
import ro.solarstudios.flowcity.fvehicle.client.handler.SprayCanHandler;
import ro.solarstudios.flowcity.fvehicle.client.init.KeyBinds;
import ro.solarstudios.flowcity.fvehicle.client.init.ModBlockEntityRenderers;
import ro.solarstudios.flowcity.fvehicle.client.model.SpecialModels;
import ro.solarstudios.flowcity.fvehicle.client.render.VehicleGeoModel;
import ro.solarstudios.flowcity.fvehicle.client.render.VehiclePolyMeshModelFactory;
import ro.solarstudios.flowcity.fvehicle.client.screen.EditVehicleScreen;
import ro.solarstudios.flowcity.fvehicle.client.screen.FluidExtractorScreen;
import ro.solarstudios.flowcity.fvehicle.client.screen.FluidMixerScreen;
import ro.solarstudios.flowcity.fvehicle.client.screen.GasPumpScreen;
import ro.solarstudios.flowcity.fvehicle.client.screen.StorageScreen;
import ro.solarstudios.flowcity.fvehicle.client.screen.WorkstationScreen;
import ro.solarstudios.flowcity.fvehicle.client.util.FluidClientUtils;
import ro.solarstudios.flowcity.fvehicle.client.util.VehicleAssetHelper;
import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;
import ro.solarstudios.flowcity.fvehicle.init.ModContainers;
import ro.solarstudios.flowcity.fvehicle.init.ModFluids;
import ro.solarstudios.flowcity.fvehicle.item.PartItem;
import ro.solarstudios.flowcity.fvehicle.item.SprayCanItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.item.ItemColor;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid="flowcitycore", bus=Mod.EventBusSubscriber.Bus.MOD, value={Dist.CLIENT})
public class ClientHandler {
    private static boolean controllableLoaded = false;

    public static boolean isControllableLoaded() {
        return controllableLoaded;
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        ClientHandler.setup();
    }

    public static void setup() {
        ClientRayTraceRegistry.init();
        if (ModList.get().isLoaded("controllable")) {
            controllableLoaded = true;
            MinecraftForge.EVENT_BUS.register(new ControllerHandler());
        }
        MinecraftForge.EVENT_BUS.register(EntityRayTracer.instance());
        MinecraftForge.EVENT_BUS.register(new CameraHandler());
        MinecraftForge.EVENT_BUS.register(new FuelingHandler());
        MinecraftForge.EVENT_BUS.register(new HeldVehicleHandler());
        MinecraftForge.EVENT_BUS.register(new InputHandler());
        MinecraftForge.EVENT_BUS.register(new OverlayHandler());
        MinecraftForge.EVENT_BUS.register(new PlayerModelHandler());
        MinecraftForge.EVENT_BUS.register(new SprayCanHandler());
        MinecraftForge.EVENT_BUS.register(new ClientEvents());
        MinecraftForge.EVENT_BUS.register(new ModBlockEntityRenderers());
        MinecraftForge.EVENT_BUS.register(new KeyBinds());
        ClientHandler.setupCustomBlockModels();
        ClientHandler.setupRenderLayers();
        ClientHandler.setupScreenFactories();
        ClientHandler.setupItemColors();
        ResourceManager manager = Minecraft.getInstance().getResourceManager();
        if (manager instanceof ReloadableResourceManager) {
            ((ReloadableResourceManager)manager).registerReloadListener((stage, resourceManager, preparationsProfiler, reloadProfiler, backgroundExecutor, gameExecutor) -> stage.wait(Unit.INSTANCE).thenRunAsync(() -> {
                FluidClientUtils.clearCacheFluidColor();
                EntityRayTracer.instance().clearDataForReregistration();
                SpecialModels.clearModelCache();
                VehicleAssetHelper.reset();
                VehicleGeoModel.clearAllCaches();
            }, gameExecutor));
        }
    }

    private static void setupCustomBlockModels() {
    }

    private static void setupRenderLayers() {
        ItemBlockRenderTypes.setRenderLayer((Fluid)((Fluid)ModFluids.FUELIUM.get()), (RenderType)RenderType.translucent());
        ItemBlockRenderTypes.setRenderLayer((Fluid)((Fluid)ModFluids.FLOWING_FUELIUM.get()), (RenderType)RenderType.translucent());
        ItemBlockRenderTypes.setRenderLayer((Fluid)((Fluid)ModFluids.ENDER_SAP.get()), (RenderType)RenderType.translucent());
        ItemBlockRenderTypes.setRenderLayer((Fluid)((Fluid)ModFluids.FLOWING_ENDER_SAP.get()), (RenderType)RenderType.translucent());
        ItemBlockRenderTypes.setRenderLayer((Fluid)((Fluid)ModFluids.BLAZE_JUICE.get()), (RenderType)RenderType.translucent());
        ItemBlockRenderTypes.setRenderLayer((Fluid)((Fluid)ModFluids.FLOWING_BLAZE_JUICE.get()), (RenderType)RenderType.translucent());
    }

    private static void setupScreenFactories() {
        MenuScreens.register((MenuType)((MenuType)ModContainers.FLUID_EXTRACTOR.get()), FluidExtractorScreen::new);
        MenuScreens.register((MenuType)((MenuType)ModContainers.FLUID_MIXER.get()), FluidMixerScreen::new);
        MenuScreens.register((MenuType)((MenuType)ModContainers.EDIT_VEHICLE.get()), EditVehicleScreen::new);
        MenuScreens.register((MenuType)((MenuType)ModContainers.WORKSTATION.get()), WorkstationScreen::new);
        MenuScreens.register((MenuType)((MenuType)ModContainers.STORAGE.get()), StorageScreen::new);
        MenuScreens.register((MenuType)((MenuType)ModContainers.GAS_PUMP.get()), GasPumpScreen::new);
    }

    private static void setupItemColors() {
        ItemColor color = (stack, index) -> {
            if (index == 0 && stack.hasTag() && stack.getTag().contains("Color", 3)) {
                return stack.getTag().getInt("Color");
            }
            return 0xFFFFFF;
        };
        ForgeRegistries.ITEMS.forEach(item -> {
            if (item instanceof SprayCanItem || item instanceof PartItem && ((PartItem)(item)).isColored()) {
                Minecraft.getInstance().getItemColors().register(color, new ItemLike[]{item});
            }
        });
    }

    public static int getLocalPlayerId() {
        return Minecraft.getInstance().player != null ? Minecraft.getInstance().player.getId() : 0;
    }

    public static void swingLocalPlayerHand() {
        if (Minecraft.getInstance().player != null) {
            Minecraft.getInstance().player.swing(InteractionHand.MAIN_HAND);
        }
    }

    static {
        VehiclePolyMeshModelFactory.ensureRegistered();
    }

    public static class PropertiesSupplier {
        private VehicleProperties properties;

        private PropertiesSupplier(VehicleProperties properties) {
            this.properties = properties;
        }

        public VehicleProperties get() {
            return this.properties;
        }

        private static PropertiesSupplier of(VehicleProperties properties) {
            return new PropertiesSupplier(properties);
        }
    }
}
