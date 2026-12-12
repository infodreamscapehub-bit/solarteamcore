package ro.solarstudios.flowcity.egk.utility.bankrobbery;

import net.minecraft.server.level.ServerPlayer;

/** Jaful la banca EGK nu e adus inca; sistemul medical il anunta doar cand moare/iese un participant. */
public final class BankRobberyLifecycle {
    private BankRobberyLifecycle() {}
    public static void checkParticipantDeath(ServerPlayer p) {}
    public static void checkParticipantLogout(ServerPlayer p) {}
}
