package ro.solarstudios.flowcity.fvehicle.item;

import ro.solarstudios.flowcity.fvehicle.client.ClientItemExtensionHelper;
import ro.solarstudios.flowcity.fvehicle.item.PartItem;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.forgespi.locating.IModFile;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

public class SpoilerItem
extends PartItem
implements GeoItem {
    private final ResourceLocation modelResource;
    private final ResourceLocation textureResource;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache((GeoAnimatable)this);

    public SpoilerItem(String name, Item.Properties properties) {
        super(properties);
        this.modelResource = new ResourceLocation("fvehicle", "geo/spoiler/" + name + ".geo.json");
        this.textureResource = new ResourceLocation("fvehicle", "textures/entity/spoiler_standard.png");
    }

    private static boolean resourceExists(ResourceLocation resource) {
        IModFile modFile;
        Path path;
        if (FMLEnvironment.dist.isClient()) {
            try {
                Class<?> clazz = Class.forName("ro.solarstudios.flowcity.fvehicle.client.resource.EncryptedPackResources");
                Map map = (Map)clazz.getField("DYNAMIC_ASSETS").get(null);
                if (map != null && map.containsKey(resource)) {
                    return true;
                }
            }
            catch (Throwable clazz) {
                // empty catch block
            }
        }
        if (Files.exists(path = (modFile = ModList.get().getModFileById("flowcitycore").getFile()).findResource(new String[]{"assets", resource.getNamespace(), resource.getPath()}), new LinkOption[0])) {
            return true;
        }
        try {
            String fullPath = "assets/" + resource.getNamespace() + "/" + resource.getPath();
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] hash = md.digest(fullPath.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            byte[] byArray = hash;
            int n = byArray.length;
            int n2 = 0;
            while (true) {
                if (n2 >= n) {
                    Path cachePath = modFile.findResource(new String[]{"assets", "fvehicle", "cache", hexString.toString() + ".dat"});
                    return Files.exists(cachePath, new LinkOption[0]);
                }
                byte b = byArray[n2];
                String hex = Integer.toHexString(0xFF & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
                ++n2;
            }
        }
        catch (Exception e) {
            return false;
        }
    }

    public ResourceLocation getModelResource() {
        if (SpoilerItem.resourceExists(this.modelResource)) {
            return this.modelResource;
        }
        return new ResourceLocation("fvehicle", "geo/spoiler/spoiler_standard.geo.json");
    }

    public ResourceLocation getTextureResource() {
        return this.textureResource;
    }

    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(ClientItemExtensionHelper.getSpoilerItemExtension());
    }
}
