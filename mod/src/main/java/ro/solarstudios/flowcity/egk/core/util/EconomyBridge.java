package ro.solarstudios.flowcity.egk.core.util;

import java.util.UUID;

/** EGK platea prin Vault; in FlowCity totul trece prin banca FlowCity (EconomyManager). */
public final class EconomyBridge {
    private EconomyBridge() {}

    public static boolean isAvailable() {
        return true;
    }

    public static boolean deposit(UUID uuid, double amount) {
        try {
            return Boolean.TRUE.equals(EconomyManager.depositBank(uuid, amount).join());
        } catch (RuntimeException e) {
            return false;
        }
    }
}
