package ro.solarstudios.flowcity.egk.ecase.core;

import java.util.ArrayList;
import java.util.List;
import ro.solarstudios.flowcity.egk.ecase.core.CrateReward;

public class Crate {
    private final String id;
    private String displayName;
    private String keyItem;
    private String particles;
    private String animationType = "CHEST_3D";
    private boolean enabled = true;
    private final List<CrateReward> rewards = new ArrayList<CrateReward>();

    public Crate(String id, String displayName, String keyItem, String particles) {
        this(id, displayName, keyItem, particles, true);
    }

    public Crate(String id, String displayName, String keyItem, String particles, boolean enabled) {
        this.id = id;
        this.displayName = displayName;
        this.keyItem = keyItem;
        this.particles = particles == null ? "NONE" : particles.toUpperCase();
        this.enabled = enabled;
    }

    public String getId() {
        return this.id;
    }

    public String getDisplayName() {
        return this.displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getKeyItem() {
        return this.keyItem;
    }

    public void setKeyItem(String keyItem) {
        this.keyItem = keyItem;
    }

    public String getParticles() {
        return this.particles;
    }

    public void setParticles(String particles) {
        this.particles = particles;
    }

    public String getAnimationType() {
        return this.animationType;
    }

    public void setAnimationType(String animationType) {
        this.animationType = animationType == null ? "CHEST_3D" : animationType.toUpperCase();
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public List<CrateReward> getRewards() {
        return this.rewards;
    }

    public void addReward(CrateReward reward) {
        this.rewards.add(reward);
    }
}
