package ro.solarstudios.flowcity.egk.utility.medical.client;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.util.Mth;

public final class MedkitConvulsionState {
    private static final long DURATION_NANOS = 650000000L;
    private static final Map<UUID, ShockEntry> ACTIVE = new ConcurrentHashMap<UUID, ShockEntry>();

    private MedkitConvulsionState() {
    }

    public static void trigger(UUID patientUuid, boolean hit) {
        if (patientUuid != null) {
            ACTIVE.put(patientUuid, new ShockEntry(System.nanoTime(), hit));
        }
    }

    public static void clear() {
        ACTIVE.clear();
    }

    public static ConvulsionSample sample(UUID patientUuid) {
        if (patientUuid == null) {
            return ConvulsionSample.NONE;
        }
        ShockEntry entry = ACTIVE.get(patientUuid);
        if (entry == null) {
            return ConvulsionSample.NONE;
        }
        return MedkitConvulsionState.sampleAt(entry.startNanos(), System.nanoTime(), entry.hit(), patientUuid);
    }

    static ConvulsionSample sampleAt(long startNanos, long nowNanos, boolean hit, UUID patientUuid) {
        long elapsed = nowNanos - startNanos;
        if (elapsed < 0L || elapsed >= 650000000L) {
            if (patientUuid != null) {
                ACTIVE.remove(patientUuid);
            }
            return ConvulsionSample.NONE;
        }
        float u = (float)elapsed / 6.5E8f;
        float inv = 1.0f - u;
        float intensity = inv * inv;
        float attack = Mth.clamp((float)(u / 0.14f), (float)0.0f, (float)1.0f);
        float amp = intensity * attack;
        float chestLift = (float)Math.sin((double)Math.min(1.0f, u * 2.2f) * Math.PI) * intensity * (hit ? 0.042f : 0.028f);
        float tremor = (float)Math.sin((double)u * Math.PI * 9.0) * amp;
        float rollDeg = (float)Math.sin((double)u * Math.PI * 7.0) * amp * (hit ? 2.6f : 1.9f);
        return new ConvulsionSample(true, amp, chestLift, rollDeg, tremor, hit);
    }

    private record ShockEntry(long startNanos, boolean hit) {
    }

    public record ConvulsionSample(boolean active, float intensity, float chestLiftBlocks, float rollDeg, float tremorWave, boolean hit) {
        public static final ConvulsionSample NONE = new ConvulsionSample(false, 0.0f, 0.0f, 0.0f, 0.0f, false);
    }
}
