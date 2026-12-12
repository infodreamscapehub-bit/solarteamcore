package ro.solarstudios.flowcity.egk.jobs.farmer.logic;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class FarmerTeam {
    private final UUID leader;
    private final List<UUID> members = new ArrayList<UUID>();
    private String claimedLand = null;

    public FarmerTeam(UUID leader) {
        this.leader = leader;
        this.members.add(leader);
    }

    public UUID getLeader() {
        return this.leader;
    }

    public List<UUID> getMembers() {
        return this.members;
    }

    public String getClaimedLand() {
        return this.claimedLand;
    }

    public void setClaimedLand(String claimedLand) {
        this.claimedLand = claimedLand;
    }

    public void addMember(UUID uuid) {
        if (this.members.size() < 3 && !this.members.contains(uuid)) {
            this.members.add(uuid);
        }
    }

    public void removeMember(UUID uuid) {
        this.members.remove(uuid);
    }
}
