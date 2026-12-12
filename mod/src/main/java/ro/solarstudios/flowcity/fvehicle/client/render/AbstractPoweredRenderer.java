package ro.solarstudios.flowcity.fvehicle.client.render;

import ro.solarstudios.flowcity.fvehicle.client.EntityRayTracer;
import ro.solarstudios.flowcity.fvehicle.client.RayTraceFunction;
import ro.solarstudios.flowcity.fvehicle.client.model.ISpecialModel;
import ro.solarstudios.flowcity.fvehicle.client.model.SpecialModels;
import ro.solarstudios.flowcity.fvehicle.client.render.AbstractVehicleRenderer;
import ro.solarstudios.flowcity.fvehicle.client.util.ClientFuelPortModels;
import ro.solarstudios.flowcity.fvehicle.client.util.RenderUtil;
import ro.solarstudios.flowcity.fvehicle.common.entity.PartPosition;
import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;

public abstract class AbstractPoweredRenderer<T extends PoweredVehicleEntity>
extends AbstractVehicleRenderer<T> {
    protected final AbstractVehicleRenderer.PropertyFunction<T, Boolean> renderEngineProperty = new AbstractVehicleRenderer.PropertyFunction<PoweredVehicleEntity, Boolean>(PoweredVehicleEntity::shouldRenderEngine, true);
    protected final AbstractVehicleRenderer.PropertyFunction<T, Boolean> hasEngineProperty = new AbstractVehicleRenderer.PropertyFunction<PoweredVehicleEntity, Boolean>(PoweredVehicleEntity::hasEngine, true);
    protected final AbstractVehicleRenderer.PropertyFunction<T, Boolean> renderFuelPortProperty = new AbstractVehicleRenderer.PropertyFunction<PoweredVehicleEntity, Boolean>(PoweredVehicleEntity::shouldRenderFuelPort, true);
    protected final AbstractVehicleRenderer.PropertyFunction<T, Boolean> requiresFuelProperty = new AbstractVehicleRenderer.PropertyFunction<PoweredVehicleEntity, Boolean>(PoweredVehicleEntity::requiresFuel, true);
    protected final AbstractVehicleRenderer.PropertyFunction<T, ItemStack> engineStackProperty = new AbstractVehicleRenderer.PropertyFunction<PoweredVehicleEntity, ItemStack>(PoweredVehicleEntity::getEngineStack, ItemStack.EMPTY);
    protected final AbstractVehicleRenderer.PropertyFunction<T, ItemStack> wheelStackProperty = new AbstractVehicleRenderer.PropertyFunction<PoweredVehicleEntity, ItemStack>(PoweredVehicleEntity::getWheelStack, ItemStack.EMPTY);

    public AbstractPoweredRenderer(Supplier<VehicleProperties> defaultProperties) {
        super(defaultProperties);
    }

    public void setRenderEngine(boolean renderEngine) {
        this.renderEngineProperty.setDefaultValue(renderEngine);
    }

    public void setEngineStack(ItemStack engine) {
        this.engineStackProperty.setDefaultValue(engine);
    }

    public void setRenderFuelPort(boolean renderFuelPort) {
        this.renderFuelPortProperty.setDefaultValue(renderFuelPort);
    }

    public void setRequiresFuel(boolean requiresFuel) {
        this.requiresFuelProperty.setDefaultValue(requiresFuel);
    }

    public void setWheelStack(ItemStack wheel) {
        this.wheelStackProperty.setDefaultValue(wheel);
    }

    protected void renderEngine(@Nullable T vehicle, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, int light) {
        ItemStack engine;
        if (this.renderEngineProperty.get(vehicle).booleanValue() && this.hasEngineProperty.get(vehicle).booleanValue() && !(engine = this.engineStackProperty.get(vehicle)).isEmpty()) {
            VehicleProperties properties = (VehicleProperties)this.vehiclePropertiesProperty.get(vehicle);
            BakedModel engineModel = RenderUtil.getModel(this.engineStackProperty.get(vehicle));
            this.renderEngine((PoweredVehicleEntity)vehicle, properties.getEnginePosition(), engineModel, matrixStack, renderTypeBuffer, light);
        }
    }

    protected void renderFuelPort(@Nullable T vehicle, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, int light) {
        if (vehicle != null && ((PoweredVehicleEntity)vehicle).shouldRenderFuelPort() && ((PoweredVehicleEntity)vehicle).requiresFuel()) {
            VehicleProperties properties = (VehicleProperties)this.vehiclePropertiesProperty.get(vehicle);
            PoweredVehicleEntity.FuelPortType fuelPortType = ((PoweredVehicleEntity)vehicle).getFuelPortType();
            EntityRayTracer.RayTraceResultRotated result = EntityRayTracer.instance().getContinuousInteraction();
            if (result != null && result.getType() == HitResult.Type.ENTITY && result.getEntity() == vehicle && result.equalsContinuousInteraction(RayTraceFunction.FUNCTION_FUELING)) {
                ISpecialModel openModel = ClientFuelPortModels.getOpenModel(fuelPortType);
                this.renderPart(properties.getFuelPortPosition(), openModel.getModel(), matrixStack, renderTypeBuffer, ((VehicleEntity)(vehicle)).getColor(), light, OverlayTexture.NO_OVERLAY);
                if (this.shouldRenderFuelLid()) {
                    // empty if block
                }
                ((PoweredVehicleEntity)vehicle).playFuelPortOpenSound();
            } else {
                ISpecialModel closedModel = ClientFuelPortModels.getClosedModel(fuelPortType);
                this.renderPart(properties.getFuelPortPosition(), closedModel.getModel(), matrixStack, renderTypeBuffer, ((VehicleEntity)(vehicle)).getColor(), light, OverlayTexture.NO_OVERLAY);
                ((PoweredVehicleEntity)vehicle).playFuelPortCloseSound();
            }
        }
    }

    protected void renderKeyPort(@Nullable T vehicle, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, int light) {
        if (vehicle != null && ((PoweredVehicleEntity)vehicle).isKeyNeeded()) {
            VehicleProperties properties = (VehicleProperties)this.vehiclePropertiesProperty.get(vehicle);
            PartPosition keyPortPosition = properties.getKeyPortPosition();
            this.renderPart(keyPortPosition, this.getKeyHoleModel().getModel(), matrixStack, renderTypeBuffer, ((VehicleEntity)(vehicle)).getColor(), light, OverlayTexture.NO_OVERLAY);
            if (!((PoweredVehicleEntity)vehicle).getKeyStack().isEmpty()) {
                PartPosition keyPosition = properties.getKeyPosition();
                if (keyPosition == null) {
                    keyPosition = keyPortPosition;
                }
                this.renderKey(keyPosition, ((PoweredVehicleEntity)vehicle).getKeyStack(), RenderUtil.getModel(((PoweredVehicleEntity)vehicle).getKeyStack()), matrixStack, renderTypeBuffer, -1, light, OverlayTexture.NO_OVERLAY);
            }
        }
    }

    protected void renderTrunkHandle(@Nullable T vehicle, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, int light) {
        VehicleProperties properties;
        if (vehicle != null && ((PoweredVehicleEntity)vehicle).hasTrunk() && (properties = (VehicleProperties)this.vehiclePropertiesProperty.get(vehicle)) != null && properties.getTrunkPosition() != null) {
            this.renderPart(properties.getTrunkPosition(), SpecialModels.TRUNK_HANDLE.getModel(), matrixStack, renderTypeBuffer, ((VehicleEntity)(vehicle)).getColor(), light, OverlayTexture.NO_OVERLAY);
        }
    }
}
