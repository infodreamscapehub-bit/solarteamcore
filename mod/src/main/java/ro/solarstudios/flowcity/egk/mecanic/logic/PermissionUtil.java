package ro.solarstudios.flowcity.egk.mecanic.logic;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ro.solarstudios.flowcity.maps.util.PermissionHelper;

public class PermissionUtil {
    private static final Logger LOGGER = LogManager.getLogger();
    private static volatile boolean isLuckPermsReflectionInitialized = false;
    private static boolean isLuckPermsAvailable = false;
    private static Object luckPermsInstance = null;
    private static Method getUserManagerMethod = null;
    private static Method getUserMethod = null;
    private static Method getCachedDataMethod = null;
    private static Method getPermissionDataMethod = null;
    private static Method checkPermissionMethod = null;
    private static Method asBooleanMethod = null;

    private static synchronized void initLuckPermsReflection() {
        if (isLuckPermsReflectionInitialized) {
            return;
        }
        try {
            Class<?> lppClass = Class.forName("net.luckperms.api.LuckPermsProvider");
            Class<?> lpClass = Class.forName("net.luckperms.api.LuckPerms");
            Class<?> userManagerClass = Class.forName("net.luckperms.api.model.user.UserManager");
            Class<?> userClass = Class.forName("net.luckperms.api.model.user.User");
            Class<?> cachedDataClass = Class.forName("net.luckperms.api.cacheddata.CachedData");
            Class<?> cachedPermDataClass = Class.forName("net.luckperms.api.cacheddata.CachedPermissionData");
            Class<?> tristateClass = Class.forName("net.luckperms.api.util.Tristate");
            luckPermsInstance = lppClass.getMethod("get", new Class[0]).invoke(null, new Object[0]);
            getUserManagerMethod = lpClass.getMethod("getUserManager", new Class[0]);
            getUserMethod = userManagerClass.getMethod("getUser", UUID.class);
            getCachedDataMethod = userClass.getMethod("getCachedData", new Class[0]);
            getPermissionDataMethod = cachedDataClass.getMethod("getPermissionData", new Class[0]);
            checkPermissionMethod = cachedPermDataClass.getMethod("checkPermission", String.class);
            asBooleanMethod = tristateClass.getMethod("asBoolean", new Class[0]);
            isLuckPermsAvailable = true;
        }
        catch (Exception e) {
            isLuckPermsAvailable = false;
        }
        isLuckPermsReflectionInitialized = true;
    }

    public static boolean hasExplicitPermission(ServerPlayer player, String permissionNode) {
        if (player == null) {
            return false;
        }
        if (permissionNode == null || permissionNode.isEmpty()) {
            return true;
        }
        if (ro.solarstudios.flowcity.maps.util.PermissionHelper.hasRawPermission(player, permissionNode)) {
            return true;
        }
        try {
            boolean hasPerm;
            Object asBoolean;
            Object cachedData;
            Object permissionData;
            Object checkResult;
            Object userManager;
            Object user;
            if (!isLuckPermsReflectionInitialized) {
                PermissionUtil.initLuckPermsReflection();
            }
            if (isLuckPermsAvailable && luckPermsInstance != null && (user = getUserMethod.invoke(userManager = getUserManagerMethod.invoke(luckPermsInstance, new Object[0]), player.getUUID())) != null && (checkResult = checkPermissionMethod.invoke(permissionData = getPermissionDataMethod.invoke(cachedData = getCachedDataMethod.invoke(user, new Object[0]), new Object[0]), permissionNode)) != null && (asBoolean = asBooleanMethod.invoke(checkResult, new Object[0])) instanceof Boolean && (hasPerm = ((Boolean)asBoolean).booleanValue())) {
                if (player.hasPermissions(2) && "emecanic.roleplay.mechanic".equals(permissionNode)) {
                    return PermissionUtil.hasNodeOrGroup(user, permissionNode, "mecanic", "mechanic");
                }
                return true;
            }
        }
        catch (Exception e) {
            LOGGER.error("LuckPerms explicit check failed for node: " + permissionNode, (Throwable)e);
        }
        if ("emecanic.roleplay.mechanic".equals(permissionNode)) {
            return player.getTags().contains("mechanic") || player.getTags().contains("mecanic");
        }
        return player.hasPermissions(2);
    }

    public static boolean isOwnerRank(ServerPlayer player) {
        block12: {
            String team;
            if (player == null) {
                return false;
            }
            if (player.getServer() != null && player.getServer().isSingleplayerOwner(player.getGameProfile())) {
                return true;
            }
            for (String tag : player.getTags()) {
                String lower = tag.toLowerCase(Locale.ROOT);
                if (!lower.equals("s_owner") && !lower.equals("owner") && !lower.equals("fondator") && !lower.equals("server_owner") && !lower.equals("emecanic.colant.owner")) continue;
                return true;
            }
            if (player.getTeam() != null && ((team = player.getTeam().getName().toLowerCase(Locale.ROOT)).contains("s_owner") || team.contains("owner") || team.contains("fondator"))) {
                return true;
            }
            if (PermissionHelper.hasStrictPermission(player, "emecanic.colant.owner") || PermissionHelper.hasStrictPermission(player, "group.s_owner") || PermissionHelper.hasStrictPermission(player, "group.s_Owner") || PermissionHelper.hasStrictPermission(player, "group.owner") || PermissionHelper.hasStrictPermission(player, "group.Owner") || PermissionHelper.hasStrictPermission(player, "group.fondator") || PermissionHelper.hasStrictPermission(player, "s_owner") || PermissionHelper.hasStrictPermission(player, "s_Owner") || PermissionHelper.hasStrictPermission(player, "owner") || PermissionHelper.hasStrictPermission(player, "Owner") || PermissionHelper.hasStrictPermission(player, "fondator")) {
                return true;
            }
            try {
                Object userManager;
                Object user;
                if (!isLuckPermsReflectionInitialized) {
                    PermissionUtil.initLuckPermsReflection();
                }
                if (!isLuckPermsAvailable || luckPermsInstance == null || (user = getUserMethod.invoke(userManager = getUserManagerMethod.invoke(luckPermsInstance, new Object[0]), player.getUUID())) == null) break block12;
                try {
                    String pLow;
                    String primary = (String)user.getClass().getMethod("getPrimaryGroup", new Class[0]).invoke(user, new Object[0]);
                    if (primary != null && ((pLow = primary.toLowerCase(Locale.ROOT)).equals("s_owner") || pLow.equals("owner") || pLow.equals("fondator") || pLow.contains("s_owner") || pLow.contains("owner") || pLow.contains("fondator"))) {
                        return true;
                    }
                }
                catch (Exception exception) {
                    // empty catch block
                }
                if (PermissionUtil.hasNodeOrGroup(user, "emecanic.colant.owner", "owner", "s_owner", "fondator")) {
                    return true;
                }
            }
            catch (Exception e) {
                LOGGER.error("LuckPerms owner rank check failed", (Throwable)e);
            }
        }
        return player.hasPermissions(4);
    }

    private static boolean hasNodeOrGroup(Object user, String permissionNode, String ... groupNames) {
        try {
            Collection nodes = (Collection)user.getClass().getMethod("getNodes", new Class[0]).invoke(user, new Object[0]);
            if (nodes != null) {
                for (Object node : nodes) {
                    Class<?> nodeClass = node.getClass();
                    Method getKeyMethod = null;
                    Method getValueMethod = null;
                    for (Method m : nodeClass.getMethods()) {
                        if (m.getName().equals("getKey") && m.getParameterCount() == 0) {
                            getKeyMethod = m;
                        }
                        if (!m.getName().equals("getValue") || m.getParameterCount() != 0) continue;
                        getValueMethod = m;
                    }
                    if (getKeyMethod == null || getValueMethod == null) continue;
                    String key = (String)getKeyMethod.invoke(node, new Object[0]);
                    boolean value = (Boolean)getValueMethod.invoke(node, new Object[0]);
                    if (!value) continue;
                    if (key.equalsIgnoreCase(permissionNode)) {
                        return true;
                    }
                    for (String group : groupNames) {
                        if (!key.equalsIgnoreCase("group." + group)) continue;
                        return true;
                    }
                }
            }
        }
        catch (Exception e) {
            LOGGER.error("Failed to inspect LuckPerms nodes directly", (Throwable)e);
        }
        return false;
    }
}
