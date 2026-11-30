package ro.solarstudios.flowcity.menu;

import java.util.Set;

/**
 * Decizia de la apasarea JOACA PE FLOWCITY (logica pura): verifica statusul serverului, versiunea si update-ul inainte
 * sa conecteze. Fiecare avertisment poate fi ignorat o data de jucator (apoi se reevalueaza cu setul "ignored").
 */
public final class JoinGate {
    private JoinGate() {}

    public enum Decision { CONNECT, CONFIRM_OFFLINE, CONFIRM_VERSION, OFFER_UPDATE, REQUIRE_UPDATE }

    public static Decision decide(boolean statusKnown, boolean online, boolean protocolMismatch, boolean updateAvailable,
                                  boolean forceUpdate, Set<Decision> ignored) {
        // update obligatoriu (doar daca administratorul a activat "forceUpdate" in config) nu poate fi ignorat
        if (updateAvailable && forceUpdate) return Decision.REQUIRE_UPDATE;
        if (updateAvailable && !ignored.contains(Decision.OFFER_UPDATE)) return Decision.OFFER_UPDATE;
        if (statusKnown && !online && !ignored.contains(Decision.CONFIRM_OFFLINE)) return Decision.CONFIRM_OFFLINE;
        if (protocolMismatch && !ignored.contains(Decision.CONFIRM_VERSION)) return Decision.CONFIRM_VERSION;
        return Decision.CONNECT;
    }
}
