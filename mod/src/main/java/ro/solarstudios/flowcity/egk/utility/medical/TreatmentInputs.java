package ro.solarstudios.flowcity.egk.utility.medical;

import java.util.Random;

public final class TreatmentInputs {
    public static double speed(int tier) {
        return switch (tier) {
            case 4 -> 0.8;
            case 3 -> 1.2;
            case 2 -> 1.6;
            default -> 1.8;
        };
    }

    public static double tolerance(int tier) {
        return switch (tier) {
            case 4 -> 8.0;
            case 3 -> 6.0;
            case 2 -> 5.0;
            default -> 4.5;
        };
    }

    public static double needle(long elapsed, double speed) {
        double cycle = (double)elapsed * 0.001 * speed % 2.0;
        return (cycle > 1.0 ? 2.0 - cycle : cycle) * 100.0 - 50.0;
    }

    public static boolean confirms(boolean kit, int tier, long seed, long duration, byte[] inputs, boolean success) {
        if (duration < 0L || duration > 30000L || inputs.length == 0 || inputs.length > 600) {
            return false;
        }
        if (!kit) {
            if ((long)inputs.length * 50L > duration + 250L) {
                return false;
            }
            double pressure = 20.0;
            int inZone = 0;
            for (int i = 0; i < inputs.length; ++i) {
                if (inputs[i] != 0 && inputs[i] != 1) {
                    return false;
                }
                pressure = Math.max(0.0, Math.min(100.0, pressure + (inputs[i] == 1 ? 2.5 : -1.5)));
                inZone = pressure >= 55.0 && pressure <= 75.0 ? inZone + 1 : Math.max(0, inZone - 1);
                if (inZone < 60 && !(pressure >= 100.0)) continue;
                return i == inputs.length - 1 && success == inZone >= 60;
            }
            return false;
        }
        if ((inputs.length & 1) != 0 || inputs.length > 12) {
            return false;
        }
        Random random = new Random(seed);
        int hits = 0;
        int misses = 0;
        int last = -1;
        for (int i = 0; i < inputs.length; i += 2) {
            int ms = Byte.toUnsignedInt(inputs[i]) * 256 + Byte.toUnsignedInt(inputs[i + 1]);
            if (ms <= last || (long)ms > duration) {
                return false;
            }
            last = ms;
            double node = random.nextDouble() * 90.0 - 45.0;
            if (Math.abs(TreatmentInputs.needle(ms, TreatmentInputs.speed(tier)) - node) <= TreatmentInputs.tolerance(tier)) {
                ++hits;
            } else {
                ++misses;
            }
            if (hits != 5 && misses != 2) continue;
            return i + 2 == inputs.length && success == (hits == 5);
        }
        return false;
    }
}
