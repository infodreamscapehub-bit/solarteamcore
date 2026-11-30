package ro.solarstudios.flowcity.cars;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Plasarea sigura a unui vehicul in lume: cauta un loc liber langa punctul cerut, incarca chunk-ul, prinde orice exceptie si
 * VERIFICA ca entitatea chiar exista dupa addFreshEntity (Arclight/Bukkit poate anula spawn-ul fara exceptie).
 * Motivul esecului e mereu in {@link Result#reason}, pentru mesaj clar si log WARN cu stack trace.
 */
final class CarSpawn {
    private static final Logger LOG = LogManager.getLogger("FlowCity/Spawn");

    private CarSpawn() {}

    static final class Result {
        Entity entity;
        String reason;

        boolean ok() {
            return entity != null;
        }
    }

    /** Pozitii candidate: exact punctul, apoi inele de 1..4 blocuri si 0..2 blocuri mai sus. */
    static double[][] candidates(double x, double y, double z) {
        java.util.List<double[]> l = new java.util.ArrayList<>();
        l.add(new double[] {x, y, z});
        l.add(new double[] {x, y + 0.5, z});
        for (int r = 1; r <= 4; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    l.add(new double[] {x + dx, y, z + dz});
                }
            }
        }
        for (int dy = 1; dy <= 2; dy++) l.add(new double[] {x, y + dy, z});
        return l.toArray(new double[0][]);
    }

    /** Pune entitatea la (x,y,z); cu searchNear cauta un loc liber in apropiere. Entitatea trebuie deja creata si incarcata cu NBT. */
    static Result place(ServerLevel level, Entity e, double x, double y, double z, float yaw, boolean searchNear) {
        Result res = new Result();
        try {
            double[][] spots = searchNear ? candidates(x, y, z) : new double[][] {{x, y, z}};
            boolean blocked = false;
            for (double[] s : spots) {
                e.moveTo(s[0], s[1], s[2], yaw, 0f);
                BlockPos bp = BlockPos.containing(s[0], s[1], s[2]);
                if (!level.isInWorldBounds(bp)) continue;
                level.getChunk(bp.getX() >> 4, bp.getZ() >> 4); // forteaza incarcarea chunk-ului
                if (!level.noCollision(e, e.getBoundingBox())) {
                    blocked = true;
                    continue;
                }
                boolean added = level.addFreshEntity(e);
                if (!added) {
                    res.reason = "addFreshEntity a returnat false (spawn anulat de Arclight/alt plugin sau UUID duplicat)";
                    LOG.warn("Spawn {} la {},{},{}: {}", e.getType(), s[0], s[1], s[2], res.reason);
                    return res;
                }
                if (level.getEntity(e.getUUID()) == null) {
                    res.reason = "entitatea nu apare in lume dupa spawn (anulata de un plugin sau chunk neincarcat)";
                    LOG.warn("Spawn {} la {},{},{}: {}", e.getType(), s[0], s[1], s[2], res.reason);
                    return res;
                }
                res.entity = e;
                return res;
            }
            res.reason = blocked ? "toate locurile din jur sunt blocate (coliziune)" : "pozitie in afara lumii";
        } catch (Throwable t) {
            res.reason = "eroare la spawn: " + t;
            LOG.warn("Spawn {} a esuat", e.getType(), t);
        }
        return res;
    }
}
