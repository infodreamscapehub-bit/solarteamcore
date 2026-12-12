package ro.solarstudios.flowcity.fvehicle.tool;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.GZIPOutputStream;
import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;

public class AssetCompressor {
    private static byte[] getSecret() {
        byte[] partA = new byte[]{35, 74, 17, 120, -112};
        byte[] partB = new byte[]{68, 85, 102, 119, -120, -103};
        byte[] partC = new byte[]{101, 18, -119, 51, 1};
        byte[] key = new byte[16];
        System.arraycopy(partA, 0, key, 0, 5);
        System.arraycopy(partB, 0, key, 5, 6);
        System.arraycopy(partC, 0, key, 11, 5);
        return key;
    }

    public static void main(String[] args) {
        System.out.println("Starting eVehicle Asset Compression (Stealth Mode)...");
        File root = new File("src/main/resources");
        File cacheDir = new File(root, "assets/vehicle/cache");
        if (!cacheDir.exists()) {
            cacheDir.mkdirs();
        }
        if (!root.exists()) {
            System.err.println("Resources folder not found!");
            return;
        }
        ArrayList<File> filesToProcess = new ArrayList<File>();
        AssetCompressor.scan(root, filesToProcess);
        System.out.println("Found " + filesToProcess.size() + " models to encrypt.");
        int count = 0;
        int skipped = 0;
        TreeMap<String, Object> mappings = new TreeMap<String, Object>();
        for (File file : filesToProcess) {
            try {
                String obfuscated = AssetCompressor.getObfuscatedName(file, root);
                Object relative = root.toURI().relativize(file.toURI()).getPath().replace('\\', '/');
                if (((String)relative).startsWith("/")) {
                    relative = ((String)relative).substring(1);
                }
                String string = obfuscated.substring(0, obfuscated.lastIndexOf(46));
                mappings.put(string, relative);
                if (AssetCompressor.encrypt(file, root)) {
                    ++count;
                    continue;
                }
                ++skipped;
            }
            catch (Exception e) {
                System.err.println("Failed to encrypt: " + file.getName());
                e.printStackTrace();
            }
        }
        System.out.println("Encrypted " + count + " files. Skipped " + skipped + " up-to-date files.");
        try {
            StringBuilder json = new StringBuilder("{\n");
            int size = mappings.size();
            int i = 0;
            for (Map.Entry entry : mappings.entrySet()) {
                json.append("  \"").append((String)entry.getKey()).append("\": \"").append((String)entry.getValue()).append("\"");
                if (i < size - 1) {
                    json.append(",");
                }
                json.append("\n");
                ++i;
            }
            json.append("}");
            File mappingsFile = new File(cacheDir, "mappings.json");
            Files.write(mappingsFile.toPath(), json.toString().getBytes(StandardCharsets.UTF_8), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            System.out.println("Generated cache mappings file: " + mappingsFile.getName());
            File[] fileArray = cacheDir.listFiles();
            if (fileArray != null) {
                for (File f : fileArray) {
                    String nameWithoutExt;
                    if (!f.getName().endsWith(".dat") || mappings.containsKey(nameWithoutExt = f.getName().substring(0, f.getName().lastIndexOf(46))) || !f.delete()) continue;
                    System.out.println("Deleted orphaned cache file: " + f.getName());
                }
            }
        }
        catch (Exception e) {
            System.err.println("Failed to generate mappings.json!");
            e.printStackTrace();
        }
    }

    private static void scan(File dir, List<File> list) {
        File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        File[] fileArray = files;
        int n = fileArray.length;
        int n2 = 0;
        while (n2 < n) {
            File f = fileArray[n2];
            if (f.isDirectory()) {
                AssetCompressor.scan(f, list);
            } else {
                String path = f.getPath().replace('\\', '/');
                if (f.getName().endsWith(".json") && (path.contains("assets/vehicle/models/vehicle") || path.contains("assets/vehicle/geo"))) {
                    list.add(f);
                }
            }
            ++n2;
        }
        return;
    }

    private static String getObfuscatedName(File file, File root) {
        try {
            String relative = root.toURI().relativize(file.toURI()).getPath();
            relative = relative.replace('\\', '/');
            if (relative.startsWith("/")) {
                relative = relative.substring(1);
            }
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] hash = md.digest(relative.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            byte[] byArray = hash;
            int n = byArray.length;
            int n2 = 0;
            while (true) {
                if (n2 >= n) {
                    return hexString.toString() + ".dat";
                }
                byte b = byArray[n2];
                String hex = Integer.toHexString(0xFF & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
                ++n2;
            }
        }
        catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static boolean encrypt(File jsonFile, File root) throws Exception {
        String obfuscatedName = AssetCompressor.getObfuscatedName(jsonFile, root);
        File datFile = new File(root, "assets/vehicle/cache/" + obfuscatedName);
        if (datFile.exists() && datFile.lastModified() >= jsonFile.lastModified()) {
            return false;
        }
        byte[] data = Files.readAllBytes(jsonFile.toPath());
        ByteArrayOutputStream compressedOut = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(compressedOut);){
            gzip.write(data);
        }
        byte[] compressedData = compressedOut.toByteArray();
        SecretKeySpec key = new SecretKeySpec(AssetCompressor.getSecret(), "AES");
        Cipher cipher = Cipher.getInstance("AES");
        cipher.init(1, key);
        byte[] encrypted = cipher.doFinal(compressedData);
        Files.write(datFile.toPath(), encrypted, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        System.out.println("Converted: " + jsonFile.getName() + " -> cache/" + datFile.getName());
        return true;
    }
}
