package ro.solarstudios.flowcity.fvehicle.client.init;

import ro.solarstudios.flowcity.fvehicle.client.render.JackRenderer;
import ro.solarstudios.flowcity.fvehicle.client.render.TireRepairKitRenderer;
import ro.solarstudios.flowcity.fvehicle.client.render.tileentity.EgkMotorsportSignBlockRenderer;
import ro.solarstudios.flowcity.fvehicle.client.render.tileentity.FluidExtractorRenderer;
import ro.solarstudios.flowcity.fvehicle.client.render.tileentity.FluidPumpRenderer;
import ro.solarstudios.flowcity.fvehicle.client.render.tileentity.FuelDrumRenderer;
import ro.solarstudios.flowcity.fvehicle.client.render.tileentity.GasPumpRenderer;
import ro.solarstudios.flowcity.fvehicle.client.render.tileentity.GasPumpTankRenderer;
import ro.solarstudios.flowcity.fvehicle.client.render.tileentity.JackBlockRenderer;
import ro.solarstudios.flowcity.fvehicle.client.render.tileentity.VehicleCrateRenderer;
import ro.solarstudios.flowcity.fvehicle.init.ModEntities;
import ro.solarstudios.flowcity.fvehicle.init.ModTileEntities;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="flowcitycore", bus=Mod.EventBusSubscriber.Bus.MOD, value={Dist.CLIENT})
public class ModEntityRenderers {
    @SubscribeEvent
    public static void registerSomeRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer((BlockEntityType)ModTileEntities.FLUID_EXTRACTOR.get(), FluidExtractorRenderer::new);
        event.registerBlockEntityRenderer((BlockEntityType)ModTileEntities.FUEL_DRUM.get(), FuelDrumRenderer::new);
        event.registerBlockEntityRenderer((BlockEntityType)ModTileEntities.INDUSTRIAL_FUEL_DRUM.get(), FuelDrumRenderer::new);
        event.registerBlockEntityRenderer((BlockEntityType)ModTileEntities.VEHICLE_CRATE.get(), VehicleCrateRenderer::new);
        event.registerBlockEntityRenderer((BlockEntityType)ModTileEntities.JACK.get(), JackBlockRenderer::new);
        event.registerBlockEntityRenderer((BlockEntityType)ModTileEntities.GAS_PUMP.get(), GasPumpRenderer::new);
        event.registerBlockEntityRenderer((BlockEntityType)ModTileEntities.GAS_PUMP_TANK.get(), GasPumpTankRenderer::new);
        event.registerBlockEntityRenderer((BlockEntityType)ModTileEntities.FLUID_PUMP.get(), FluidPumpRenderer::new);
        event.registerBlockEntityRenderer((BlockEntityType)ModTileEntities.EGK_MOTORSPORT_SIGN.get(), EgkMotorsportSignBlockRenderer::new);
        event.registerEntityRenderer((EntityType)ModEntities.JACK.get(), JackRenderer::new);
        event.registerEntityRenderer((EntityType)ModEntities.TIRE_REPAIR_KIT.get(), TireRepairKitRenderer::new);
    }
}
