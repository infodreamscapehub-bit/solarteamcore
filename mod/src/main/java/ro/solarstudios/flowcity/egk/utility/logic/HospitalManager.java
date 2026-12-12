package ro.solarstudios.flowcity.egk.utility.logic;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.loading.FMLPaths;

public class HospitalManager {
    private static List<HospitalSpawn> hospitals = new ArrayList<HospitalSpawn>();

    public static void load() {
        File file = new File(FMLPaths.CONFIGDIR.get().toFile(), "eutility_hospitals.json");
        if (file.exists()) {
            try (FileReader reader = new FileReader(file);){
                hospitals = (List)new Gson().fromJson((Reader)reader, new TypeToken<List<HospitalSpawn>>(){}.getType());
                if (hospitals == null) {
                    hospitals = new ArrayList<HospitalSpawn>();
                }
            }
            catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public static void save() {
        HospitalManager.write(hospitals);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void write(List<HospitalSpawn> points) {
        Path file = FMLPaths.CONFIGDIR.get().resolve("eutility_hospitals.json");
        try {
            Path tmp = Files.createTempFile(file.getParent(), "eutility_hospitals", ".tmp", new FileAttribute[0]);
            try {
                try (BufferedWriter writer = Files.newBufferedWriter(tmp, new OpenOption[0]);){
                    new GsonBuilder().setPrettyPrinting().create().toJson(points, (Appendable)writer);
                }
                try {
                    Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                }
                catch (AtomicMoveNotSupportedException ex) {
                    Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
                }
            }
            finally {
                Files.deleteIfExists(tmp);
            }
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    public static void addHospital(double x, double y, double z, float yaw, String dimension) {
        HospitalSpawn point = new HospitalSpawn(x, y, z, yaw, dimension);
        ArrayList<HospitalSpawn> next = new ArrayList<HospitalSpawn>(hospitals);
        next.add(point);
        HospitalManager.write(next);
        hospitals.add(point);
    }

    public static void defineWard(ServerPlayer admin, Ward ward) {
        HospitalSpawn point = null;
        String dim = admin.level().dimension().location().toString();
        if (hospitals.stream().anyMatch(h -> dim.equals(h.dimension) && ward.equals(h.ward))) {
            return;
        }
        ArrayList<HospitalSpawn> next = new ArrayList<HospitalSpawn>(hospitals);
        HospitalSpawn previous = hospitals.stream().filter(h -> dim.equals(h.dimension) && h.ward == null && ward.contains(BlockPos.containing((double)h.x, (double)h.y, (double)h.z))).min(Comparator.comparingDouble(h -> admin.distanceToSqr(h.x, h.y, h.z))).orElse(null);
        if (previous == null) {
            point = new HospitalSpawn(admin.getX(), admin.getY(), admin.getZ(), admin.getYRot(), dim);
            next.add(point);
        } else {
            point = new HospitalSpawn(previous.x, previous.y, previous.z, previous.yaw, dim);
            point.id = previous.id();
            next.set(next.indexOf(previous), point);
        }
        point.ward = ward;
        HospitalManager.write(next);
        hospitals = next;
    }

    public static boolean admitsBed(String dim, BlockPos head, BlockPos foot) {
        return hospitals.stream().anyMatch(h -> h.admitsBed(dim, head, foot));
    }

    public static boolean removeHospital(int index) {
        if (index < 0 || index >= hospitals.size()) {
            return false;
        }
        ArrayList<HospitalSpawn> next = new ArrayList<HospitalSpawn>(hospitals);
        next.remove(index);
        HospitalManager.write(next);
        hospitals.remove(index);
        return true;
    }

    public static void clearHospitals() {
        HospitalManager.write(List.of());
        hospitals.clear();
    }

    public static List<HospitalSpawn> getHospitals() {
        return hospitals;
    }

    public static HospitalSpawn getNearestHospital(ServerPlayer player) {
        double dz;
        double dy;
        double dx;
        double distSq;
        if (hospitals.isEmpty()) {
            return null;
        }
        HospitalSpawn nearest = null;
        double nearestDistSq = Double.MAX_VALUE;
        String currentDim = player.level().dimension().location().toString();
        for (HospitalSpawn h : hospitals) {
            if (!h.dimension.equals(currentDim) || !((distSq = (dx = h.x - player.getX()) * dx + (dy = h.y - player.getY()) * dy + (dz = h.z - player.getZ()) * dz) < nearestDistSq)) continue;
            nearestDistSq = distSq;
            nearest = h;
        }
        if (nearest == null) {
            for (HospitalSpawn h : hospitals) {
                dx = h.x - player.getX();
                distSq = dx * dx + (dy = h.y - player.getY()) * dy + (dz = h.z - player.getZ()) * dz;
                if (!(distSq < nearestDistSq)) continue;
                nearestDistSq = distSq;
                nearest = h;
            }
        }
        return nearest;
    }

    static {
        HospitalManager.load();
    }

    public static class HospitalSpawn {
        public double x;
        public double y;
        public double z;
        public float yaw;
        public String dimension;
        private UUID id;
        public Ward ward;

        public boolean admitsBed(String dim, BlockPos head, BlockPos foot) {
            return dim.equals(this.dimension) && this.ward != null && this.ward.contains(head) && this.ward.contains(foot);
        }

        public UUID id() {
            if (this.id == null) {
                this.id = UUID.randomUUID();
            }
            return this.id;
        }

        public HospitalSpawn(double x, double y, double z, float yaw, String dimension) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.dimension = dimension;
            this.id = UUID.randomUUID();
        }
    }

    public record Ward(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        public static Ward between(BlockPos a, BlockPos b) {
            return new Ward(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()), Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()));
        }

        public boolean contains(BlockPos pos) {
            return pos.getX() >= this.minX && pos.getX() <= this.maxX && pos.getY() >= this.minY && pos.getY() <= this.maxY && pos.getZ() >= this.minZ && pos.getZ() <= this.maxZ;
        }
    }
}
