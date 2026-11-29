package ro.solarstudios.flowcity.bridge.gates;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Geometria unei porti din blocurile ei: caseta, axa de latime (X sau Z), latime/inaltime/grosime. Fara Bukkit.
 * Limitele reale (documentate in GATES.md): poarta e un dreptunghi plin, gros de un bloc, aliniat pe X sau Z.
 */
public final class GateGeometry {
    public final int x0, y0, z0, x1, y1, z1;
    /** 'X' sau 'Z': directia in care se intinde latimea portii. */
    public final char axis;
    public final int width;
    public final int height;
    public final int thickness;
    public final int count;
    /** Dreptunghi plin (numarul de celule = latime*inaltime*grosime). */
    public final boolean solid;

    private GateGeometry(int x0, int y0, int z0, int x1, int y1, int z1, int count) {
        this.x0 = x0;
        this.y0 = y0;
        this.z0 = z0;
        this.x1 = x1;
        this.y1 = y1;
        this.z1 = z1;
        this.count = count;
        int dx = x1 - x0 + 1;
        int dy = y1 - y0 + 1;
        int dz = z1 - z0 + 1;
        this.height = dy;
        if (dx >= dz) {
            axis = 'X';
            width = dx;
            thickness = dz;
        } else {
            axis = 'Z';
            width = dz;
            thickness = dx;
        }
        this.solid = count == dx * dy * dz;
    }

    public static GateGeometry of(List<int[]> blocks) {
        if (blocks == null || blocks.isEmpty()) return null;
        int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE;
        int x1 = Integer.MIN_VALUE, y1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE;
        Set<Long> seen = new HashSet<Long>();
        for (int[] b : blocks) {
            seen.add(key(b[0], b[1], b[2]));
            x0 = Math.min(x0, b[0]);
            y0 = Math.min(y0, b[1]);
            z0 = Math.min(z0, b[2]);
            x1 = Math.max(x1, b[0]);
            y1 = Math.max(y1, b[1]);
            z1 = Math.max(z1, b[2]);
        }
        return new GateGeometry(x0, y0, z0, x1, y1, z1, seen.size());
    }

    static long key(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF);
    }

    /** Motivul pentru care geometria nu e acceptata pentru tipul dat, sau null daca e valida. */
    public String problem(GateType t) {
        if (!solid) return "Blocurile portii trebuie sa formeze un dreptunghi plin.";
        if (thickness != 1) return "Poarta trebuie sa fie groasa de un singur bloc.";
        if (width < t.minW) return "Prea ingusta pentru " + t.label + " (minim " + t.minW + " blocuri).";
        if (width > t.maxW) return "Prea lata pentru " + t.label + " (maxim " + t.maxW + " blocuri).";
        if (height > t.maxH) return "Prea inalta pentru " + t.label + " (maxim " + t.maxH + " blocuri).";
        return null;
    }

    /**
     * Strange blocurile conectate (vecini pe fete) pornind de la {@code start}, pana la {@code max}. {@code isBlock} spune daca o celula e bloc de poarta.
     * Intoarce null daca se depaseste limita (zona prea mare / conectata cu altceva).
     */
    public static List<int[]> floodFill(int[] start, Predicate<int[]> isBlock, int max) {
        List<int[]> out = new ArrayList<int[]>();
        Set<Long> seen = new HashSet<Long>();
        ArrayList<int[]> queue = new ArrayList<int[]>();
        queue.add(start);
        seen.add(key(start[0], start[1], start[2]));
        int[][] d = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        for (int i = 0; i < queue.size(); i++) {
            int[] c = queue.get(i);
            if (!isBlock.test(c)) continue;
            out.add(c);
            if (out.size() > max) return null;
            for (int[] o : d) {
                int[] n = {c[0] + o[0], c[1] + o[1], c[2] + o[2]};
                if (seen.add(key(n[0], n[1], n[2]))) queue.add(n);
            }
        }
        return out;
    }

    /** Distanta (blocuri) de la un punct la caseta portii (0 daca e inauntru). */
    public double distanceTo(double x, double y, double z) {
        double dx = x < x0 ? x0 - x : (x > x1 + 1 ? x - (x1 + 1) : 0);
        double dy = y < y0 ? y0 - y : (y > y1 + 1 ? y - (y1 + 1) : 0);
        double dz = z < z0 ? z0 - z : (z > z1 + 1 ? z - (z1 + 1) : 0);
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
