package ro.solarstudios.flowcity.interact;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.util.Mth;

/**
 * Animatia de salut: bratul drept al jucatorului care salută se ridica si face cateva miscari de "fluturare".
 * Pornirea vine de la server (mesajul "wave" din canalul de interactiune); aplicarea se face din mixinul PlayerModel,
 * dupa calculul standard al bratelor, ca sa nu fie suprascrisa de animatia de mers sau de stat.
 */
public final class GreetWave {
    private static final long DURATION_MS = 1600L;
    private static final float RAISE = -2.6f;
    private static final float WAVE_AMPLITUDE = 0.35f;
    private static final float WAVE_SPEED = 0.012f;

    private static final Map<UUID, Long> STARTED = new ConcurrentHashMap<>();

    private GreetWave() {
    }

    public static void start(UUID playerId) {
        if (playerId != null) {
            STARTED.put(playerId, System.currentTimeMillis());
        }
    }

    /** Apelat din PlayerModelMixin, dupa setarea standard a bratelor si inainte de copierea mansetelor. */
    public static void onSetupAngles(Player player, PlayerModel<Player> model) {
        if (player == null || model == null || STARTED.isEmpty()) {
            return;
        }
        Long started = STARTED.get(player.getUUID());
        if (started == null) {
            return;
        }
        long elapsed = System.currentTimeMillis() - started;
        if (elapsed < 0L || elapsed >= DURATION_MS) {
            STARTED.remove(player.getUUID(), started);
            return;
        }
        float progress = elapsed / (float) DURATION_MS;
        // curba: ridicare rapida, mentinere, coborare lina
        float envelope = (float) Math.sin(Math.PI * progress);
        float wave = (float) Math.sin(elapsed * WAVE_SPEED) * WAVE_AMPLITUDE;
        model.rightArm.xRot = Mth.lerp(envelope, model.rightArm.xRot, RAISE);
        model.rightArm.zRot = Mth.lerp(envelope, model.rightArm.zRot, wave);
    }
}
