// STUB doar pentru compilare (semnaturi API ale modului "vehicle"); EXCLUS din jar. Fara cod din modul.
package com.mrcrayfish.vehicle.client.model;

import net.minecraft.resources.ResourceLocation;

public class ComponentModel {
    private final ResourceLocation modelLocation;
    public ComponentModel(ResourceLocation modelLocation) { this.modelLocation = modelLocation; }
    public ResourceLocation getModelLocation() { return modelLocation; }
}
