package ro.solarstudios.flowcity.fvehicle.init;

import com.mrcrayfish.framework.api.FrameworkAPI;
import com.mrcrayfish.framework.api.sync.IDataSerializer;
import com.mrcrayfish.framework.api.sync.Serializers;
import com.mrcrayfish.framework.api.sync.SyncedClassKey;
import com.mrcrayfish.framework.api.sync.SyncedDataKey;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

public class ModDataKeys {
    public static final SyncedDataKey<Player, Integer> TRAILER = SyncedDataKey.builder((SyncedClassKey)SyncedClassKey.PLAYER, (IDataSerializer)Serializers.INTEGER).id(new ResourceLocation("fvehicle", "trailer")).defaultValueSupplier(() -> -1).resetOnDeath().build();
    public static final SyncedDataKey<Player, Optional<BlockPos>> GAS_PUMP = SyncedDataKey.builder((SyncedClassKey)SyncedClassKey.PLAYER, ro.solarstudios.flowcity.fvehicle.common.data.Serializers.OPTIONAL_BLOCK_POS).id(new ResourceLocation("fvehicle", "gas_pump")).defaultValueSupplier(Optional::empty).resetOnDeath().build();

    public static void register() {
        FrameworkAPI.registerSyncedDataKey(TRAILER);
        FrameworkAPI.registerSyncedDataKey(GAS_PUMP);
    }
}
