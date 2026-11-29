package ro.solarstudios.flowcity.bridge.gates;

import java.util.LinkedHashSet;
import java.util.Set;

/** Evidenta unei telecomenzi / unui card, pe SERVER: tipul, proprietarul, bateria si portile asociate. Cheia e serialul emis de server. */
public final class RemoteRec {
    public final String serial;
    public final RemoteKind kind;
    public String owner;
    public String ownerName = "";
    public int battery = 100;
    public long createdAt;
    public long lastUse;
    public int uses;
    public boolean revoked;
    public final Set<Integer> gates = new LinkedHashSet<Integer>();

    public RemoteRec(String serial, RemoteKind kind, String owner) {
        this.serial = serial;
        this.kind = kind;
        this.owner = owner == null ? "" : owner;
    }
}
