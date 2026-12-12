package ro.solarstudios.flowcity.egk.utility.client;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Starea de "carat"/interactiune vazuta de client (medic care cara pacientul). */
public final class ClientHandcuffState {
    public static final Map<UUID, UUID> CARRY = new ConcurrentHashMap<>();
    public static volatile boolean interacting;

    private ClientHandcuffState() {}

    public static void handleSyncCarryRelation(UUID carrier, UUID passenger, boolean mount) {
        if (carrier == null) return;
        if (mount && passenger != null) CARRY.put(carrier, passenger); else CARRY.remove(carrier);
    }

    /** Relatia "cine pe cine cara", pe id-uri de entitate. */
    public static final Map<Integer, Integer> CARRY_IDS = new ConcurrentHashMap<>();

    public static void handleSyncCarryRelation(int carrier, int passenger, boolean mount) {
        if (mount) CARRY_IDS.put(carrier, passenger); else CARRY_IDS.remove(carrier);
    }

    public static void setInteractedWith(boolean value) {
        interacting = value;
    }
}
