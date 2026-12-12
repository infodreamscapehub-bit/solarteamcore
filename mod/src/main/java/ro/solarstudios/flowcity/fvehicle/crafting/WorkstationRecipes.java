package ro.solarstudios.flowcity.fvehicle.crafting;

import ro.solarstudios.flowcity.fvehicle.crafting.WorkstationRecipe;
import ro.solarstudios.flowcity.fvehicle.init.ModRecipeTypes;
import java.util.List;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class WorkstationRecipes {
    @Nullable
    public static WorkstationRecipe getRecipe(EntityType<?> entityType, Level world) {
        List recipes = world.getRecipeManager().getRecipes().stream().filter(recipe -> recipe.getType() == ModRecipeTypes.WORKSTATION.get()).map(recipe -> (WorkstationRecipe)recipe).collect(Collectors.toList());
        return recipes.stream().filter(recipe -> recipe.getVehicle() == entityType).findFirst().orElse(null);
    }
}
