package ro.solarstudios.flowcity.egk.utility.medical;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.server.ServerLifecycleHooks;
import ro.solarstudios.flowcity.egk.utility.EUtility;
import ro.solarstudios.flowcity.egk.utility.event.GameplayEvents;
import ro.solarstudios.flowcity.egk.utility.items.ModItems;
import ro.solarstudios.flowcity.egk.utility.logic.DownedManager;
import ro.solarstudios.flowcity.egk.utility.logic.HandcuffManager;
import ro.solarstudios.flowcity.egk.utility.logic.MedicalConfigManager;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalCare;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalRoster;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalService;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalTransport;
import ro.solarstudios.flowcity.egk.utility.medical.MedkitDefibEntity;
import ro.solarstudios.flowcity.egk.utility.medical.StretcherEntity;

public final class MedicalClaimBridge {
    private static volatile boolean registered = false;
    private static volatile Object registeredHostPlugin = null;
    private static volatile Method pluginIsEnabledMethod = null;
    private static volatile UUID allowedSpawnEntityUuid = null;
    private static Class<?> interactEntityEventClass;
    private static Class<?> interactAtEntityEventClass;
    private static Class<?> playerInteractEventClass;
    private static Class<?> entitySpawnEventClass;
    private static Object resultAllow;
    private static Object resultDeny;
    private static Method entityEventGetPlayer;
    private static Method entityEventGetRightClicked;
    private static Method entityEventGetHand;
    private static Method entityEventIsCancelled;
    private static Method entityEventSetCancelled;
    private static Method interactEventGetPlayer;
    private static Method interactEventGetAction;
    private static Method interactEventGetHand;
    private static Method interactEventUseItemInHand;
    private static Method interactEventSetUseItemInHand;
    private static Method spawnEventGetEntity;
    private static Method spawnEventIsCancelled;
    private static Method spawnEventSetCancelled;
    private static Method bukkitEntityGetUniqueId;
    private static Method bukkitEntityGetEntityId;
    private static Method enumNameMethod;

    private MedicalClaimBridge() {
    }

    public static void allowEntitySpawn(@Nullable UUID entityUuid) {
        allowedSpawnEntityUuid = entityUuid;
    }

    public static void clearAllowedEntitySpawn(@Nullable UUID entityUuid) {
        if (entityUuid == null || entityUuid.equals(allowedSpawnEntityUuid)) {
            allowedSpawnEntityUuid = null;
        }
    }

    static boolean shouldAllowEntitySpawn(@Nullable UUID entityUuid) {
        return entityUuid != null && entityUuid.equals(allowedSpawnEntityUuid);
    }

    static boolean isMedicalSupply(ItemStack stack) {
        return GameplayEvents.isMedkitItem(stack) || GameplayEvents.isBandageItem(stack);
    }

    static boolean shouldAllowMedicalItemUse(boolean actorDowned, boolean actorHandcuffed, boolean actorSneaking, ItemStack held) {
        if (held == null || held.isEmpty()) {
            return false;
        }
        return MedicalClaimBridge.shouldAllowMedicalItemUse(actorDowned, actorHandcuffed, actorSneaking, MedicalClaimBridge.isMedicalSupply(held), held.is((Item)ModItems.MEDICAL_TABLET.get()));
    }

    static boolean shouldAllowMedicalItemUse(boolean actorDowned, boolean actorHandcuffed, boolean actorSneaking, boolean isMedicalSupply, boolean isMedicalTablet) {
        if (actorDowned || actorHandcuffed) {
            return false;
        }
        if (isMedicalTablet) {
            return true;
        }
        return actorSneaking && isMedicalSupply;
    }

    public static boolean shouldAllowMedicalEntityInteract(ServerPlayer actor, Entity target, InteractionHand hand) {
        if (actor == null || target == null || !actor.isAlive() || actor.isSpectator()) {
            return false;
        }
        if (DownedManager.isDowned((Player)actor) || HandcuffManager.isHandcuffed((Player)actor)) {
            return false;
        }
        ItemStack held = actor.getItemInHand(hand);
        if (target instanceof ServerPlayer) {
            ServerPlayer patient = (ServerPlayer)target;
            if (!DownedManager.isDowned((Player)patient)) {
                return false;
            }
            if (MedicalClaimBridge.isMedicalSupply(held)) {
                return true;
            }
            if (hand == InteractionHand.MAIN_HAND && held.isEmpty()) {
                if (patient.getVehicle() instanceof StretcherEntity && (MedicalService.working(actor, MedicalRoster.Right.TRANSPORT) || MedicalService.working(actor, MedicalRoster.Right.TREAT))) {
                    return true;
                }
                return actor.getOffhandItem().isEmpty() && !patient.isPassenger() && MedicalTransport.canTransport(actor);
            }
            return false;
        }
        if (target instanceof MedkitDefibEntity) {
            MedkitDefibEntity defib = (MedkitDefibEntity)target;
            UUID owner = defib.getOwnerUuid();
            return owner == null || owner.equals(actor.getUUID()) || actor.hasPermissions(2) || MedicalService.working(actor, MedicalRoster.Right.TREAT);
        }
        if (target instanceof StretcherEntity) {
            return MedicalTransport.canTransport(actor) || MedicalService.working(actor, MedicalRoster.Right.TREAT);
        }
        return false;
    }

    public static synchronized void ensureRegistered() {
        if (registered && MedicalClaimBridge.isRegisteredPluginStillEnabled()) {
            return;
        }
        MedicalClaimBridge.registerIfBukkitPresent();
    }

    private static boolean isRegisteredPluginStillEnabled() {
        if (registeredHostPlugin == null || pluginIsEnabledMethod == null) {
            return false;
        }
        try {
            return (Boolean)pluginIsEnabledMethod.invoke(registeredHostPlugin, new Object[0]);
        }
        catch (Exception ignored) {
            return false;
        }
    }

    public static synchronized boolean registerIfBukkitPresent() {
        try {
            Class<?> bukkitClass;
            try {
                bukkitClass = Class.forName("org.bukkit.Bukkit");
            }
            catch (ClassNotFoundException e) {
                return false;
            }
            Object server = bukkitClass.getMethod("getServer", new Class[0]).invoke(null, new Object[0]);
            if (server == null) {
                return false;
            }
            Object pluginManager = server.getClass().getMethod("getPluginManager", new Class[0]).invoke(server, new Object[0]);
            if (pluginManager == null) {
                return false;
            }
            Class<?> pluginClass = Class.forName("org.bukkit.plugin.Plugin");
            pluginIsEnabledMethod = pluginClass.getMethod("isEnabled", new Class[0]);
            Object hostPlugin = MedicalClaimBridge.resolveHostPlugin(pluginManager);
            if (hostPlugin == null) {
                return false;
            }
            if (registered && hostPlugin == registeredHostPlugin && MedicalClaimBridge.isRegisteredPluginStillEnabled()) {
                return true;
            }
            ClassLoader bukkitLoader = bukkitClass.getClassLoader();
            Class<?> listenerClass = Class.forName("org.bukkit.event.Listener", true, bukkitLoader);
            Class<?> eventClass = Class.forName("org.bukkit.event.Event", true, bukkitLoader);
            Class<?> priorityClass = Class.forName("org.bukkit.event.EventPriority", true, bukkitLoader);
            Class<?> executorClass = Class.forName("org.bukkit.plugin.EventExecutor", true, bukkitLoader);
            Class<?> resultClass = Class.forName("org.bukkit.event.Event$Result", true, bukkitLoader);
            interactEntityEventClass = Class.forName("org.bukkit.event.player.PlayerInteractEntityEvent", true, bukkitLoader);
            interactAtEntityEventClass = Class.forName("org.bukkit.event.player.PlayerInteractAtEntityEvent", true, bukkitLoader);
            playerInteractEventClass = Class.forName("org.bukkit.event.player.PlayerInteractEvent", true, bukkitLoader);
            entitySpawnEventClass = Class.forName("org.bukkit.event.entity.EntitySpawnEvent", true, bukkitLoader);
            Class<?> bukkitEntityClass = Class.forName("org.bukkit.entity.Entity", true, bukkitLoader);
            bukkitEntityGetUniqueId = bukkitEntityClass.getMethod("getUniqueId", new Class[0]);
            bukkitEntityGetEntityId = bukkitEntityClass.getMethod("getEntityId", new Class[0]);
            enumNameMethod = Enum.class.getMethod("name", new Class[0]);
            entityEventGetPlayer = interactEntityEventClass.getMethod("getPlayer", new Class[0]);
            entityEventGetRightClicked = interactEntityEventClass.getMethod("getRightClicked", new Class[0]);
            entityEventGetHand = interactEntityEventClass.getMethod("getHand", new Class[0]);
            entityEventIsCancelled = interactEntityEventClass.getMethod("isCancelled", new Class[0]);
            entityEventSetCancelled = interactEntityEventClass.getMethod("setCancelled", Boolean.TYPE);
            interactEventGetPlayer = playerInteractEventClass.getMethod("getPlayer", new Class[0]);
            interactEventGetAction = playerInteractEventClass.getMethod("getAction", new Class[0]);
            interactEventGetHand = playerInteractEventClass.getMethod("getHand", new Class[0]);
            interactEventUseItemInHand = playerInteractEventClass.getMethod("useItemInHand", new Class[0]);
            interactEventSetUseItemInHand = playerInteractEventClass.getMethod("setUseItemInHand", resultClass);
            spawnEventGetEntity = entitySpawnEventClass.getMethod("getEntity", new Class[0]);
            spawnEventIsCancelled = entitySpawnEventClass.getMethod("isCancelled", new Class[0]);
            spawnEventSetCancelled = entitySpawnEventClass.getMethod("setCancelled", Boolean.TYPE);
            Object highestPriority = priorityClass.getField("HIGHEST").get(null);
            Object allowConst = resultClass.getField("ALLOW").get(null);
            Object denyConst = resultClass.getField("DENY").get(null);
            resultAllow = allowConst;
            resultDeny = denyConst;
            Object listenerProxy = Proxy.newProxyInstance(bukkitLoader, new Class[]{listenerClass}, (proxy, method, args) -> null);
            Object executorProxy = Proxy.newProxyInstance(bukkitLoader, new Class[]{executorClass}, (proxy, method, args) -> {
                if ("execute".equals(method.getName()) && args != null && args.length == 2) {
                    MedicalClaimBridge.handleBukkitEvent(args[1]);
                }
                return null;
            });
            Method registerEventMethod = pluginManager.getClass().getMethod("registerEvent", Class.class, listenerClass, priorityClass, executorClass, pluginClass, Boolean.TYPE);
            registerEventMethod.invoke(pluginManager, interactEntityEventClass, listenerProxy, highestPriority, executorProxy, hostPlugin, false);
            registerEventMethod.invoke(pluginManager, interactAtEntityEventClass, listenerProxy, highestPriority, executorProxy, hostPlugin, false);
            registerEventMethod.invoke(pluginManager, playerInteractEventClass, listenerProxy, highestPriority, executorProxy, hostPlugin, false);
            registerEventMethod.invoke(pluginManager, entitySpawnEventClass, listenerProxy, highestPriority, executorProxy, hostPlugin, false);
            registeredHostPlugin = hostPlugin;
            registered = true;
            EUtility.LOGGER.info("MedicalClaimBridge: Registered Bukkit claim compatibility hooks.");
            return true;
        }
        catch (Throwable t) {
            EUtility.LOGGER.warn("MedicalClaimBridge: Could not register Bukkit hooks (" + t.getMessage() + ")");
            return false;
        }
    }

    @Nullable
    private static Object resolveHostPlugin(Object pluginManager) {
        try {
            Method getPlugin = pluginManager.getClass().getMethod("getPlugin", String.class);
            for (String preferred : new String[]{"WorldGuard", "LuckPerms", "Vault", "eClaim"}) {
                Object plugin = getPlugin.invoke(pluginManager, preferred);
                if (plugin == null || !((Boolean)pluginIsEnabledMethod.invoke(plugin, new Object[0])).booleanValue()) continue;
                return plugin;
            }
            Object[] plugins = (Object[])pluginManager.getClass().getMethod("getPlugins", new Class[0]).invoke(pluginManager, new Object[0]);
            if (plugins != null) {
                for (Object plugin : plugins) {
                    if (plugin == null || !((Boolean)pluginIsEnabledMethod.invoke(plugin, new Object[0])).booleanValue()) continue;
                    return plugin;
                }
            }
        }
        catch (Exception exception) {
            // empty catch block
        }
        return null;
    }

    private static void handleBukkitEvent(@Nullable Object event) {
        if (event == null) {
            return;
        }
        try {
            if (entitySpawnEventClass.isInstance(event)) {
                MedicalClaimBridge.handleEntitySpawn(event);
            } else if (interactEntityEventClass.isInstance(event)) {
                MedicalClaimBridge.handleEntityInteract(event);
            } else if (playerInteractEventClass.isInstance(event)) {
                MedicalClaimBridge.handlePlayerInteract(event);
            }
        }
        catch (Throwable t) {
            EUtility.LOGGER.debug("MedicalClaimBridge: Event hook error: {}", t.getMessage());
        }
    }

    private static void handleEntitySpawn(Object event) throws Exception {
        if (!((Boolean)spawnEventIsCancelled.invoke(event, new Object[0])).booleanValue()) {
            return;
        }
        Object bukkitEntity = spawnEventGetEntity.invoke(event, new Object[0]);
        if (bukkitEntity == null) {
            return;
        }
        UUID uuid = (UUID)bukkitEntityGetUniqueId.invoke(bukkitEntity, new Object[0]);
        if (MedicalClaimBridge.shouldAllowEntitySpawn(uuid)) {
            spawnEventSetCancelled.invoke(event, false);
        }
    }

    private static void handleEntityInteract(Object event) throws Exception {
        if (!((Boolean)entityEventIsCancelled.invoke(event, new Object[0])).booleanValue()) {
            return;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null || !server.isSameThread()) {
            return;
        }
        Object bukkitPlayer = entityEventGetPlayer.invoke(event, new Object[0]);
        Object bukkitTarget = entityEventGetRightClicked.invoke(event, new Object[0]);
        if (bukkitPlayer == null || bukkitTarget == null) {
            return;
        }
        UUID actorUuid = (UUID)bukkitEntityGetUniqueId.invoke(bukkitPlayer, new Object[0]);
        ServerPlayer actor = server.getPlayerList().getPlayer(actorUuid);
        if (actor == null) {
            return;
        }
        int targetId = (Integer)bukkitEntityGetEntityId.invoke(bukkitTarget, new Object[0]);
        Entity target = actor.level().getEntity(targetId);
        if (target == null) {
            return;
        }
        InteractionHand hand = MedicalClaimBridge.resolveHand(entityEventGetHand.invoke(event, new Object[0]));
        if (MedicalClaimBridge.shouldAllowMedicalEntityInteract(actor, target, hand)) {
            entityEventSetCancelled.invoke(event, false);
        }
    }

    private static void handlePlayerInteract(Object event) throws Exception {
        Object useItem = interactEventUseItemInHand.invoke(event, new Object[0]);
        if (useItem != resultDeny) {
            return;
        }
        Object action = interactEventGetAction.invoke(event, new Object[0]);
        if (action == null) {
            return;
        }
        String actionName = (String)enumNameMethod.invoke(action, new Object[0]);
        if (!"RIGHT_CLICK_BLOCK".equals(actionName) && !"RIGHT_CLICK_AIR".equals(actionName)) {
            return;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null || !server.isSameThread()) {
            return;
        }
        Object bukkitPlayer = interactEventGetPlayer.invoke(event, new Object[0]);
        if (bukkitPlayer == null) {
            return;
        }
        UUID actorUuid = (UUID)bukkitEntityGetUniqueId.invoke(bukkitPlayer, new Object[0]);
        ServerPlayer actor = server.getPlayerList().getPlayer(actorUuid);
        if (actor == null) {
            return;
        }
        InteractionHand hand = MedicalClaimBridge.resolveHand(interactEventGetHand.invoke(event, new Object[0]));
        ItemStack held = actor.getItemInHand(hand);
        if (MedicalClaimBridge.shouldAllowMedicalItemUse(DownedManager.isDowned((Player)actor), HandcuffManager.isHandcuffed((Player)actor), actor.isShiftKeyDown(), held)) {
            interactEventSetUseItemInHand.invoke(event, resultAllow);
        }
    }

    private static InteractionHand resolveHand(@Nullable Object equipmentSlot) throws Exception {
        if (equipmentSlot == null) {
            return InteractionHand.MAIN_HAND;
        }
        String slotName = (String)enumNameMethod.invoke(equipmentSlot, new Object[0]);
        return "OFF_HAND".equals(slotName) ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }
}
