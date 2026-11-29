package ro.solarstudios.flowcity.bridge.gates;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import ro.solarstudios.flowcity.bridge.items.FlowCityItemActions;
import ro.solarstudios.flowcity.bridge.items.ItemKit;
import ro.solarstudios.flowcity.bridge.items.Panel;

/** Handler-ele de iteme ale portilor: cele 6 telecomenzi + cardul de acces (clasa {@link Remote}) si unealta "Panou poarta" ({@link BuilderTool}). */
final class GateItems {
    private GateItems() {}

    private static GatesModule gm() {
        return GatesModule.instance;
    }

    // ================================================================== telecomenzi / card

    static final class Remote implements FlowCityItemActions.Handler {
        private final RemoteKind kind;

        Remote(RemoteKind kind) {
            this.kind = kind;
        }

        @Override
        public String id() {
            return kind.item;
        }

        @Override
        public boolean onUse(FlowCityItemActions.Ctx c, Block block) {
            GatesModule m = gm();
            if (m == null) {
                c.err("Sistemul de porți nu e activ.");
                return true;
            }
            if (c.sneaking()) {
                panel(c, m);
                return true;
            }
            if (kind.isCard()) {
                c.info("Apropie cardul de panoul porții (click dreapta pe panou). Shift+click: configurare.");
                return true;
            }
            m.useRemote(c.player, kind, c.serial);
            return true;
        }

        private void panel(FlowCityItemActions.Ctx c, GatesModule m) {
            Player p = c.player;
            RemoteRec r = m.remoteFor(c.serial, kind, p);
            Panel pn = new Panel("gates:remote", kind.label).sub("…" + GateRegistry.shortSerial(c.serial));
            pn.row("Proprietar", r.ownerName.isEmpty() ? "—" : r.ownerName, Panel.INFO);
            if (!kind.isCard()) pn.bar("Baterie", r.battery + "%", r.battery, r.battery <= 15 ? Panel.BAD : (r.battery <= 40 ? Panel.WARN : Panel.OK));
            pn.row("Utilizări", Integer.toString(r.uses), Panel.INFO);
            pn.row("Ultima utilizare", GatesUi.when(r.lastUse), Panel.INFO);
            List<Gate> gs = m.reg.gatesOf(c.serial);
            pn.row("Porți asociate", Integer.toString(gs.size()), Panel.INFO);
            int n = 0;
            for (Gate g : gs) {
                if (n++ >= 6) break;
                pn.row("• " + g.name, "#" + g.id + " · " + g.type.label, Panel.INFO);
            }
            pn.button("as", "Asociază poarta de lângă mine", Panel.OK);
            n = 0;
            for (Gate g : gs) {
                if (n++ >= 6) break;
                pn.button("rm:" + g.id, "Anulează: " + g.name, Panel.BAD);
            }
            pn.button("du", "Duplică (" + (int) m.cfg.getDouble("remotes.duplicate-fee", 150) + " lei)", Panel.WARN);
            if (!kind.isCard()) pn.button("ch", "Reîncarcă (" + (int) m.cfg.getDouble("remotes.recharge-fee", 25) + " lei)", Panel.WARN);
            c.fx().openPanel(p, kind.item, pn, c.serial);
        }

        @Override
        public void onPanel(FlowCityItemActions.Ctx c, String panelId, String button) {
            GatesModule m = gm();
            if (m == null || !m.guiOk(c.player)) return;
            Player p = c.player;
            long now = m.now();
            String uuid = p.getUniqueId().toString();
            RemoteRec r = m.remoteFor(c.serial, kind, p);
            if (r.revoked) {
                c.err("Telecomandă revocată.");
                return;
            }
            if ("as".equals(button)) {
                Gate g = m.nearestManaged(p, 12);
                if (g == null) {
                    c.err("Nicio poartă a ta în apropiere (12 blocuri).");
                    return;
                }
                GateRegistry.Assoc a = m.reg.associate(c.serial, g.id, uuid, p.getName(), m.staff(p), now);
                if (a == GateRegistry.Assoc.OK) c.ok("Asociat cu " + g.name + ".");
                else if (a == GateRegistry.Assoc.ALREADY) c.info("Deja asociat cu " + g.name + ".");
                else if (a == GateRegistry.Assoc.INCOMPATIBLE) c.err(kind.label + " nu poate comanda " + g.type.label.toLowerCase(Locale.ROOT) + ".");
                else if (a == GateRegistry.Assoc.LIMIT) c.err("Număr maxim de porți atins.");
                else c.err("Nu poți asocia (" + a + ").");
            } else if (button.startsWith("rm:")) {
                int gid;
                try {
                    gid = Integer.parseInt(button.substring(3));
                } catch (NumberFormatException e) {
                    return;
                }
                GateRegistry.Assoc a = m.reg.dissociate(c.serial, gid, uuid, p.getName(), m.staff(p), now);
                if (a == GateRegistry.Assoc.OK) c.ok("Asociere ștearsă.");
                else c.err("Nu ai dreptul să ștergi această asociere.");
            } else if ("ch".equals(button) && !kind.isCard()) {
                double fee = m.cfg.getDouble("remotes.recharge-fee", 25);
                if (r.battery >= 100) {
                    c.info("Bateria e deja plină.");
                } else if (fee > 0 && !m.pl().bank().withdraw(p.getUniqueId(), fee)) {
                    c.err("Nu ai " + (int) fee + " lei în cont pentru reîncărcare.");
                } else {
                    m.reg.recharge(c.serial);
                    c.ok("Telecomandă reîncărcată (100%).");
                }
            } else if ("du".equals(button)) {
                duplicate(c, m, r);
            }
            panel(c, m);
        }

        /** Duplicare autorizata: doar cine detine cel putin o poarta asociata; copiaza DOAR portile lui; costa o taxa; noul item are serial nou. */
        private void duplicate(FlowCityItemActions.Ctx c, GatesModule m, RemoteRec r) {
            Player p = c.player;
            String uuid = p.getUniqueId().toString();
            long now = m.now();
            int mine = 0;
            for (Gate g : m.reg.gatesOf(c.serial)) if (m.reg.isOwner(g, uuid) || m.staff(p)) mine++;
            if (mine == 0) {
                c.err("Doar proprietarul unei porți asociate poate face duplicate.");
                m.reg.audit(now, p.getName(), "DUP_DENIED", 0, "serial " + GateRegistry.shortSerial(c.serial));
                return;
            }
            double fee = m.cfg.getDouble("remotes.duplicate-fee", 150);
            if (fee > 0 && !m.pl().bank().withdraw(p.getUniqueId(), fee)) {
                c.err("Duplicatul costă " + (int) fee + " lei (din cont).");
                return;
            }
            ItemStack it = c.fx().create(kind.item, p.getUniqueId());
            String serial = it == null ? null : ItemKit.serialOf(it);
            if (serial == null) {
                if (fee > 0) m.pl().bank().deposit(p.getUniqueId(), fee);
                c.err("Nu s-a putut emite duplicatul.");
                return;
            }
            m.reg.registerRemote(serial, kind, uuid, p.getName(), now);
            int n = m.reg.duplicateAssociations(c.serial, serial, uuid, p.getName(), m.staff(p), now);
            Map<Integer, ItemStack> left = p.getInventory().addItem(it);
            for (ItemStack rest : left.values()) p.getWorld().dropItemNaturally(p.getLocation(), rest);
            c.fx().log(p, kind.item, "DUPLICATE", null, null, "serial nou " + serial + ", " + n + " asocieri copiate");
            c.ok("Duplicat emis (" + n + " porți copiate).");
        }
    }

    // ================================================================== unealta de constructie

    static final class State {
        GateType type = GateType.CULISANTA;
        int w = 4;
        int h = 2;
    }

    static final class BuilderTool implements FlowCityItemActions.Handler {
        private final Map<UUID, State> states = new HashMap<UUID, State>();

        @Override
        public String id() {
            return "panou_poarta";
        }

        private State st(Player p) {
            State s = states.get(p.getUniqueId());
            if (s == null) {
                s = new State();
                states.put(p.getUniqueId(), s);
            }
            return s;
        }

        @Override
        public void onQuit(Player p) {
            states.remove(p.getUniqueId());
        }

        private static int[] defaults(GateType t) {
            int w = Math.max(t.minW, Math.min(t.maxW, (t.minW + t.maxW) / 2));
            int h = t.maxH <= 1 ? 1 : 2;
            return new int[] {w, h};
        }

        @Override
        public boolean onUse(FlowCityItemActions.Ctx c, Block block) {
            GatesModule m = gm();
            Player p = c.player;
            if (m == null) {
                c.err("Sistemul de porți nu e activ.");
                return true;
            }
            if (block == null || block.getType() == Material.AIR) {
                menu(c, m);
                return true;
            }
            if (Material.matchMaterial(GatesModule.MAT_BLOC) == null) {
                c.err("Pe server lipsesc blocurile de poartă (modul FlowCityCore).");
                return true;
            }
            if (!c.ready("click", 700)) return true;
            String mat = block.getType().name();
            Gate existing = m.gateAt(block, false);
            boolean panelBlock = GatesModule.MAT_PANOU.equals(mat);
            if (existing != null && !panelBlock) {
                if (m.manages(p, existing)) m.ui.openGate(p, existing.id);
                else c.err("Poarta nu e a ta.");
                return true;
            }
            if (panelBlock) {
                attachPanel(c, m, block, existing);
                return true;
            }
            if (GatesModule.MAT_BLOC.equals(mat)) {
                registerExisting(c, m, block);
                return true;
            }
            build(c, m, block);
            return true;
        }

        // ------------------------------------------------------------ meniu

        private void menu(FlowCityItemActions.Ctx c, GatesModule m) {
            State s = st(c.player);
            Panel pn = new Panel("gates:build", "Panou poartă").sub("unealtă de construit și înregistrat porți");
            pn.row("Tip ales", s.type.label, Panel.OK);
            pn.row("Dimensiune", s.w + " × " + s.h + " blocuri (lățime × înălțime)", Panel.INFO);
            pn.row("Limite tip", "lățime " + s.type.minW + "-" + s.type.maxW + ", înălțime max " + s.type.maxH + ", grosime 1", Panel.INFO);
            pn.row("Cum", "Click pe sol = construiește; click pe bloc de poartă = înregistrează", Panel.INFO);
            pn.row("Panou control", "Shift+click pe panou = atașează la poarta ta", Panel.INFO);
            for (GateType t : GateType.values()) pn.button("t:" + t.id, t.label, t == s.type ? Panel.OK : Panel.INFO);
            int[] d = defaults(s.type);
            pn.button("s:" + s.type.minW + "x1", s.type.minW + "×1", Panel.INFO);
            pn.button("s:" + d[0] + "x" + d[1], d[0] + "×" + d[1], Panel.INFO);
            pn.button("s:" + s.type.maxW + "x" + s.type.maxH, s.type.maxW + "×" + s.type.maxH, Panel.INFO);
            c.fx().openPanel(c.player, id(), pn, c.serial);
        }

        @Override
        public void onPanel(FlowCityItemActions.Ctx c, String panelId, String button) {
            GatesModule m = gm();
            if (m == null) return;
            State s = st(c.player);
            if (button.startsWith("t:")) {
                GateType t = GateType.parse(button.substring(2));
                if (t != null) {
                    s.type = t;
                    int[] d = defaults(t);
                    s.w = d[0];
                    s.h = d[1];
                }
            } else if (button.startsWith("s:")) {
                String[] wh = button.substring(2).split("x");
                try {
                    int w = Integer.parseInt(wh[0]);
                    int h = Integer.parseInt(wh[1]);
                    s.w = Math.max(s.type.minW, Math.min(s.type.maxW, w));
                    s.h = Math.max(1, Math.min(s.type.maxH, h));
                } catch (RuntimeException ignored) {
                    // buton invalid
                }
            }
            menu(c, m);
        }

        // ------------------------------------------------------------ actiuni

        private boolean free(Block b) {
            Material t = b.getType();
            return t == Material.AIR || t == Material.CAVE_AIR || t == Material.VOID_AIR || b.isPassable() && !b.isLiquid();
        }

        private void build(FlowCityItemActions.Ctx c, GatesModule m, Block clicked) {
            Player p = c.player;
            State s = st(p);
            BlockFace f = p.getFacing();
            boolean alongX = f == BlockFace.NORTH || f == BlockFace.SOUTH;
            int fx = f.getModX();
            int fz = f.getModZ();
            if (fx == 0 && fz == 0) {
                c.err("Privește spre un punct cardinal.");
                return;
            }
            Block base = clicked.getRelative(BlockFace.UP);
            int half = (s.w - 1) / 2;
            List<int[]> cells = new ArrayList<int[]>();
            World w = p.getWorld();
            for (int i = 0; i < s.w; i++) {
                int off = i - half;
                for (int y = 0; y < s.h; y++) {
                    int x = base.getX() + (alongX ? off : 0);
                    int z = base.getZ() + (alongX ? 0 : off);
                    Block b = w.getBlockAt(x, base.getY() + y, z);
                    if (!free(b)) {
                        c.err("Loc ocupat la " + x + " " + b.getY() + " " + z + ". Alege un loc liber.");
                        return;
                    }
                    cells.add(new int[] {x, b.getY(), z});
                }
            }
            double cost = m.cfg.getDouble("build.cost-per-block", 0) * cells.size();
            String prob = GateGeometry.of(cells).problem(s.type);
            if (prob != null) {
                c.err(prob);
                return;
            }
            String[] err = new String[1];
            if (cost > 0 && !m.pl().bank().withdraw(p.getUniqueId(), cost)) {
                c.err("Construcția costă " + (int) cost + " lei (din cont).");
                return;
            }
            Material mat = Material.matchMaterial(GatesModule.MAT_BLOC);
            for (int[] k : cells) w.getBlockAt(k[0], k[1], k[2]).setType(mat, false);
            Gate g = m.register(p, s.type, cells, fx, fz, err);
            if (g == null) {
                for (int[] k : cells) w.getBlockAt(k[0], k[1], k[2]).setType(Material.AIR, false);
                if (cost > 0) m.pl().bank().deposit(p.getUniqueId(), cost);
                c.err(err[0]);
                return;
            }
            placePanels(m, g, w, alongX, half, s.w, base.getY(), base.getX(), base.getZ(), fx, fz);
            c.ok("Poarta „" + g.name + "” (#" + g.id + ") a fost construită. Shift+click pe panou = configurare.");
            c.log("BUILD", null, "poarta " + g.id + " " + s.type.id + " " + s.w + "x" + s.h);
        }

        /** Un panou de control in exterior si unul in interior, langa capatul portii. */
        private void placePanels(GatesModule m, Gate g, World w, boolean alongX, int half, int width, int y, int bx, int bz, int fx, int fz) {
            Material pm = Material.matchMaterial(GatesModule.MAT_PANOU);
            if (pm == null) return;
            int end = width - half; // prima pozitie dupa capatul pozitiv
            int[][] spots = new int[2][];
            if (alongX) {
                spots[0] = new int[] {bx + end, y, bz - fz};
                spots[1] = new int[] {bx + end, y, bz + fz};
            } else {
                spots[0] = new int[] {bx - fx, y, bz + end};
                spots[1] = new int[] {bx + fx, y, bz + end};
            }
            for (int[] s : spots) {
                Block b = w.getBlockAt(s[0], s[1], s[2]);
                if (!free(b)) continue;
                b.setType(pm, false);
                g.panels.add(new int[] {s[0], s[1], s[2]});
            }
        }

        private void registerExisting(FlowCityItemActions.Ctx c, GatesModule m, Block start) {
            final World w = start.getWorld();
            final int max = m.cfg.getInt("build.max-blocks", 80);
            List<int[]> cells = GateGeometry.floodFill(new int[] {start.getX(), start.getY(), start.getZ()},
                k -> GatesModule.MAT_BLOC.equals(w.getBlockAt(k[0], k[1], k[2]).getType().name()), max);
            if (cells == null) {
                c.err("Prea multe blocuri conectate (max " + max + ").");
                return;
            }
            Player p = c.player;
            GateGeometry q = GateGeometry.of(cells);
            int ix = 0;
            int iz = 0;
            double cx = (q.x0 + q.x1 + 1) / 2.0;
            double cz = (q.z0 + q.z1 + 1) / 2.0;
            if (q.axis == 'X') iz = (int) Math.signum(cz - p.getLocation().getZ());
            else ix = (int) Math.signum(cx - p.getLocation().getX());
            String[] err = new String[1];
            Gate g = m.register(p, st(p).type, cells, ix, iz, err);
            if (g == null) {
                c.err(err[0]);
                return;
            }
            c.ok("Poarta „" + g.name + "” (#" + g.id + ") înregistrată. Interiorul = partea opusă ție. Atașează panouri cu Shift+click.");
            c.log("REGISTER", null, "poarta " + g.id);
        }

        private void attachPanel(FlowCityItemActions.Ctx c, GatesModule m, Block panel, Gate existing) {
            Player p = c.player;
            if (existing != null) {
                c.info("Panoul aparține deja porții „" + existing.name + "”.");
                return;
            }
            if (!c.sneaking()) {
                c.info("Shift+click pe panou ca să-l atașezi la poarta ta.");
                return;
            }
            Gate best = null;
            double bd = 12;
            for (Gate g : m.reg.all()) {
                if (!g.world.equals(panel.getWorld().getName()) || !m.manages(p, g)) continue;
                GateGeometry q = m.geo(g);
                if (q == null) continue;
                double d = q.distanceTo(panel.getX() + 0.5, panel.getY() + 0.5, panel.getZ() + 0.5);
                if (d <= bd) {
                    bd = d;
                    best = g;
                }
            }
            if (best == null) {
                c.err("Nicio poartă a ta în 12 blocuri de panou.");
                return;
            }
            best.panels.add(new int[] {panel.getX(), panel.getY(), panel.getZ()});
            best.log(m.now(), p.getName(), "Panou atașat");
            c.ok("Panou atașat la „" + best.name + "”.");
        }
    }
}
