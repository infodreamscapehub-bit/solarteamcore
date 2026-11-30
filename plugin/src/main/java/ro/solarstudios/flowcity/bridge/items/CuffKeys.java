package ro.solarstudios.flowcity.bridge.items;

import org.bukkit.entity.Player;

/** Cheia catuselor (emisa la incatusare, deschide DOAR acele catuse) si cheia de rezerva (politie, deschide orice catuse). */
public final class CuffKeys implements FlowCityItemActions.Handler {
    private final String id;
    private final boolean spare;
    private FlowCityItemActions fx;

    public CuffKeys(boolean spare) {
        this.spare = spare;
        this.id = spare ? "catuse_rezerva" : "cheie_catuse";
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public void enable(FlowCityItemActions fx) {
        this.fx = fx;
    }

    @Override
    public boolean onUsePlayer(FlowCityItemActions.Ctx c, Player target) {
        CuffsHandler h = (CuffsHandler) fx.handler("catuse");
        return h != null && h.releaseWithKey(c, target, spare);
    }
}
