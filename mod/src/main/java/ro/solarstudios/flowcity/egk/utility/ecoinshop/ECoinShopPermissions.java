package ro.solarstudios.flowcity.egk.utility.ecoinshop;

import net.minecraft.server.level.ServerPlayer;
import ro.solarstudios.flowcity.maps.util.PermissionHelper;

public final class ECoinShopPermissions {
    public static final String ADMIN = "eutility.ecoinshop.admin";
    public static final String MANAGE_COINS = "eutility.ecoinshop.ecoins.manage";

    private ECoinShopPermissions() {
    }

    public static boolean admin(ServerPlayer player) {
        return ECoinShopPermissions.permitted(player, ADMIN);
    }

    public static boolean manageCoins(ServerPlayer player) {
        return ECoinShopPermissions.permitted(player, MANAGE_COINS);
    }

    private static boolean permitted(ServerPlayer player, String node) {
        return player != null && (player.hasPermissions(2) || PermissionHelper.hasRawPermission(player, node));
    }
}
