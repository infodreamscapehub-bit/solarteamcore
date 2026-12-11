package ro.solarstudios.flowcity.egk.ecase.core;

import java.util.Locale;
import net.minecraft.world.item.ItemStack;

public class CrateReward {
    private final int id;
    private final ItemStack itemStack;
    private final double weight;
    private final String formattedWeight;
    private final String rarity;
    private final double heightOffset;
    private final double scale;
    private final String winCommand;
    private final int stock;

    public CrateReward(int id, ItemStack itemStack, double weight, String rarity) {
        this(id, itemStack, weight, rarity, 0.0, 1.0, "", -1);
    }

    public CrateReward(int id, ItemStack itemStack, double weight, String rarity, double heightOffset, double scale, String winCommand) {
        this(id, itemStack, weight, rarity, heightOffset, scale, winCommand, -1);
    }

    public CrateReward(int id, ItemStack itemStack, double weight, String rarity, double heightOffset, double scale, String winCommand, int stock) {
        this.id = id;
        this.itemStack = itemStack;
        this.weight = weight;
        this.formattedWeight = String.format(Locale.US, "%.1f%%", weight);
        this.rarity = rarity == null ? "COMMON" : rarity.toUpperCase();
        this.heightOffset = heightOffset;
        this.scale = scale;
        this.winCommand = winCommand == null ? "" : winCommand;
        this.stock = stock;
    }

    public int getId() {
        return this.id;
    }

    public ItemStack getItemStack() {
        return this.itemStack;
    }

    public double getWeight() {
        return this.weight;
    }

    public String getFormattedWeight() {
        return this.formattedWeight;
    }

    public String getRarity() {
        return this.rarity;
    }

    public double getHeightOffset() {
        return this.heightOffset;
    }

    public double getScale() {
        return this.scale;
    }

    public String getWinCommand() {
        return this.winCommand;
    }

    public int getStock() {
        return this.stock;
    }
}
