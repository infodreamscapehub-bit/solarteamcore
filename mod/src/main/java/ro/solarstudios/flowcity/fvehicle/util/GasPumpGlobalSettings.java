package ro.solarstudios.flowcity.fvehicle.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.Reader;
import java.util.concurrent.CompletableFuture;
import net.minecraftforge.fml.loading.FMLPaths;

public class GasPumpGlobalSettings {
    private static final File CONFIG_FILE = new File(FMLPaths.CONFIGDIR.get().toFile(), "evehicle_gaspump.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static double globalFuelPrice = 5.0;
    public static double globalMaxDeposit = 500.0;

    public static void load() {
        if (!CONFIG_FILE.exists()) {
            GasPumpGlobalSettings.save();
            return;
        }
        try (FileReader reader = new FileReader(CONFIG_FILE);){
            Data data = (Data)GSON.fromJson((Reader)reader, Data.class);
            if (data != null) {
                globalFuelPrice = data.globalFuelPrice;
                globalMaxDeposit = data.globalMaxDeposit;
            }
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void save() {
        double price = globalFuelPrice;
        double maxDeposit = globalMaxDeposit;
        CompletableFuture.runAsync(() -> {
            File file = CONFIG_FILE;
            synchronized (file) {
                try (FileWriter writer = new FileWriter(CONFIG_FILE);){
                    Data data = new Data();
                    data.globalFuelPrice = price;
                    data.globalMaxDeposit = maxDeposit;
                    GSON.toJson(data, (Appendable)writer);
                }
                catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });
    }

    private static class Data {
        double globalFuelPrice = 5.0;
        double globalMaxDeposit = 500.0;

        private Data() {
        }
    }
}
