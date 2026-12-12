package ro.solarstudios.flowcity.fvehicle.crafting;

import ro.solarstudios.flowcity.fvehicle.crafting.WorkstationIngredient;
import ro.solarstudios.flowcity.fvehicle.init.ModRecipeSerializers;
import ro.solarstudios.flowcity.fvehicle.init.ModRecipeTypes;
import ro.solarstudios.flowcity.fvehicle.tileentity.WorkstationTileEntity;
import ro.solarstudios.flowcity.fvehicle.util.InventoryUtil;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.UnmodifiableIterator;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

public class WorkstationRecipe
implements Recipe<WorkstationTileEntity> {
    private ResourceLocation id;
    private EntityType<?> vehicle;
    private ImmutableList<WorkstationIngredient> materials;

    public WorkstationRecipe(ResourceLocation id, EntityType<?> vehicle, ImmutableList<WorkstationIngredient> materials) {
        this.id = id;
        this.vehicle = vehicle;
        this.materials = materials;
    }

    public EntityType<?> getVehicle() {
        return this.vehicle;
    }

    public ImmutableList<WorkstationIngredient> getMaterials() {
        return this.materials;
    }

    public boolean matches(WorkstationTileEntity inv, Level worldIn) {
        return false;
    }

    public ItemStack assemble(WorkstationTileEntity inv, RegistryAccess registries) {
        return ItemStack.EMPTY;
    }

    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    public ItemStack getResultItem(RegistryAccess registries) {
        return ItemStack.EMPTY;
    }

    public ResourceLocation getId() {
        return this.id;
    }

    public RecipeSerializer<?> getSerializer() {
        return (RecipeSerializer)ModRecipeSerializers.WORKSTATION.get();
    }

    public RecipeType<?> getType() {
        return (RecipeType)ModRecipeTypes.WORKSTATION.get();
    }

    public boolean hasMaterials(Player player) {
        WorkstationIngredient ingredient;
        UnmodifiableIterator unmodifiableIterator = this.getMaterials().iterator();
        do {
            if (unmodifiableIterator.hasNext()) continue;
            return true;
        } while (InventoryUtil.hasWorkstationIngredient(player, ingredient = (WorkstationIngredient)(unmodifiableIterator.next())));
        return false;
    }

    public void consumeMaterials(Player player) {
        UnmodifiableIterator unmodifiableIterator = this.getMaterials().iterator();
        while (unmodifiableIterator.hasNext()) {
            WorkstationIngredient ingredient = (WorkstationIngredient)(unmodifiableIterator.next());
            InventoryUtil.removeWorkstationIngredient(player, ingredient);
        }
        return;
    }
}
