// STUB doar pentru compilare (semnaturi API ale modului "vehicle"); EXCLUS din jar. Fara cod din modul.
package com.mrcrayfish.vehicle.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mrcrayfish.vehicle.client.model.ComponentModel;
import com.mrcrayfish.vehicle.client.raytrace.RayTraceTransforms;
import com.mrcrayfish.vehicle.entity.VehicleEntity;
import com.mrcrayfish.vehicle.entity.properties.VehicleProperties;
import java.util.function.Supplier;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.EntityType;

public abstract class AbstractVehicleRenderer<T extends VehicleEntity> {
    public AbstractVehicleRenderer(EntityType<T> type, Supplier<VehicleProperties> properties) {}
    public abstract RayTraceTransforms getRayTraceTransforms();
    protected abstract void render(T vehicle, PoseStack matrices, MultiBufferSource buffers, float partialTicks, int light);
    protected void renderDamagedPart(T vehicle, ComponentModel model, PoseStack matrices, MultiBufferSource buffers, int light, float partialTicks) {}
}
