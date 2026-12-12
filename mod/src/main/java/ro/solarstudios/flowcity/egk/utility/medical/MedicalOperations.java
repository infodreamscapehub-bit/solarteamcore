package ro.solarstudios.flowcity.egk.utility.medical;

import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import ro.solarstudios.flowcity.maps.util.PermissionHelper;
import ro.solarstudios.flowcity.maps.network.ModNetwork;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SetGPSRoutePacket;
import ro.solarstudios.flowcity.egk.utility.commands.MedicalAdminCommand;
import ro.solarstudios.flowcity.egk.utility.logic.DownedManager;
import ro.solarstudios.flowcity.egk.utility.logic.HospitalManager;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalCare;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalGarage;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalPackets;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalRoster;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalService;

final class MedicalOperations {
    MedicalOperations() {
    }

    static boolean operator(ServerPlayer p) {
        return p.hasPermissions(2) || !DownedManager.isDowned((Player)p) && PermissionHelper.hasRawPermission(p, "eutility.medical.admin");
    }

    static boolean isPage(MedicalPackets.Page page) {
        return page == MedicalPackets.Page.CONTROL || page == MedicalPackets.Page.HOSPITALS || page == MedicalPackets.Page.FLEET;
    }

    static void tabs(ServerPlayer p, MedicalPackets.View v, boolean member) {
        MedicalOperations.tabs(v, MedicalOperations.operator(p), p.hasPermissions(2), DownedManager.isDowned((Player)p), member && MedicalService.working(p, MedicalRoster.Right.TRANSPORT), member && MedicalService.working(p, MedicalRoster.Right.TREAT));
    }

    static void tabs(MedicalPackets.View v, boolean operator, boolean admin, boolean downed, boolean transport, boolean treat) {
        if (operator) {
            MedicalService.tab(v, MedicalPackets.Page.CONTROL, "Control medical");
        }
        if (downed) {
            return;
        }
        if (admin || transport) {
            MedicalService.tab(v, MedicalPackets.Page.FLEET, "Flota");
        }
        if (admin || transport || treat) {
            MedicalService.tab(v, MedicalPackets.Page.HOSPITALS, "Spitale");
        }
    }

    static <T> void page(MedicalService.Session s, MedicalPackets.View v, List<T> entries, Consumer<T> row) {
        int size = 15;
        s.offset = Math.min(s.offset, Math.max(0, (entries.size() - 1) / size * size));
        entries.stream().skip(s.offset).limit(size).forEach(row);
        if (s.offset > 0) {
            v.row("previousPage", "< Pagina");
        }
        if (s.offset + size < entries.size()) {
            v.row("nextPage", "Pagina >");
        }
    }

    static void removeButton(MedicalService.Session s, MedicalPackets.View v, String key, String label) {
        if (key.equals(s.pendingRemoval)) {
            v.button(key, "Confirma: " + label);
            v.button("cancelRemoval", "Anuleaza");
        } else {
            v.button("ask/" + key, label);
        }
    }

    static boolean confirm(MedicalService.Session s, String key) {
        if (!key.equals(s.pendingRemoval)) {
            return false;
        }
        s.pendingRemoval = "";
        return true;
    }

    static void view(ServerPlayer p, MedicalService.Session s, MedicalPackets.View v) {
        ServerPlayer target;
        if (s.page == MedicalPackets.Page.FLEET) {
            MedicalGarage.view(p, s, v);
            return;
        }
        if (s.page == MedicalPackets.Page.HOSPITALS) {
            MedicalOperations.hospitals(p, s, v);
            return;
        }
        v.title = "Control medical";
        if (DownedManager.isDowned((Player)p)) {
            if (p.hasPermissions(2)) {
                v.button("recoverSelf", "Recuperare administrativa proprie");
            }
            return;
        }
        v.button("supplies", "Configurare consumabile");
        if (!p.hasPermissions(2)) {
            return;
        }
        List<ServerPlayer> online = p.server.getPlayerList().getPlayers().stream().sorted(Comparator.comparing(Player::getScoreboardName)).toList();
        MedicalOperations.page(s, v, online, player -> v.row("target/" + String.valueOf(player.getUUID()), player.getScoreboardName()));
        v.hint = "Nume jucator sau doua praguri de dauna";
        v.button("findTarget", "Selecteaza jucator");
        ServerPlayer serverPlayer = target = s.operatorTarget == null ? null : p.server.getPlayerList().getPlayer(s.operatorTarget);
        if (target != null) {
            v.lines.add("Selectat: " + target.getScoreboardName());
            v.selected = "target/" + String.valueOf(target.getUUID());
            MedicalRoster.Member member = MedicalService.roster((ServerPlayer)p).members.get(target.getUUID());
            if (member != null && member.rank > 0) {
                v.lines.add("Grad: " + MedicalService.roster((ServerPlayer)p).ranks.get(Integer.valueOf((int)member.rank)).name);
                if (!MedicalService.tablet(target)) {
                    v.button("issue/" + String.valueOf(target.getUUID()), "Reemite tableta");
                }
            }
            if (p.hasPermissions(3) && (member == null || member.rank != 4)) {
                v.button("director/" + String.valueOf(target.getUUID()), "Numeste director");
            }
            if (member == null || member.rank == 0) {
                v.button("recruit/" + String.valueOf(target.getUUID()), "Recruteaza");
            }
            if (DownedManager.isDowned((Player)target)) {
                v.button("recover/" + String.valueOf(target.getUUID()), "Recuperare administrativa");
            }
        }
        v.thresholds = MedicalCare.thresholds();
        v.lines.add("Praguri pentru stare critica: " + v.thresholds + " (lovitura, surplus)");
        v.button("thresholds", "Salveaza pragurile");
    }

    private static void hospitals(ServerPlayer p, MedicalService.Session s, MedicalPackets.View v) {
        HospitalManager.HospitalSpawn selected;
        List<HospitalManager.HospitalSpawn> places = HospitalManager.getHospitals();
        v.title = "Spitale";
        MedicalOperations.page(s, v, places, h -> v.row("hospital/" + String.valueOf(h.id()), MedicalOperations.position(h).toShortString()));
        if (p.hasPermissions(2)) {
            if (places.stream().noneMatch(h -> MedicalOperations.here(p, h) && MedicalOperations.position(h).equals(p.blockPosition()))) {
                v.button("hospitalHere", "Adauga la pozitia mea");
            }
            if (places.size() > 1) {
                MedicalOperations.removeButton(s, v, "clearHospitals/" + String.valueOf(MedicalOperations.listId(places)), "Sterge toate punctele");
            }
        }
        if ((selected = (HospitalManager.HospitalSpawn)places.stream().filter(h -> h.id().equals(s.hospital)).findFirst().orElse(null)) == null) {
            v.lines.add(places.isEmpty() ? "Niciun spital inregistrat." : "Selecteaza un punct de spital.");
            return;
        }
        v.selected = "hospital/" + String.valueOf(selected.id());
        BlockPos pos = MedicalOperations.position(selected);
        v.hospital = new MedicalPackets.MapPoint(selected.dimension, pos.getX(), pos.getY(), pos.getZ());
        v.lines.add(selected.dimension + " / " + MedicalOperations.position(selected).toShortString());
        if (selected.ward == null) {
            v.lines.add("Punct GPS si respawn. Selecteaza Pos1 si Pos2 pentru zona de internare.");
        } else {
            HospitalManager.Ward w = selected.ward;
            v.lines.add("Zona: " + w.minX() + ", " + w.minY() + ", " + w.minZ() + " / " + w.maxX() + ", " + w.maxY() + ", " + w.maxZ());
            v.lines.add("Apropie targa de un pat liber. Click dreapta pe pacient cu mana libera.");
        }
        if (MedicalOperations.here(p, selected)) {
            v.button("hospitalGps/" + String.valueOf(selected.id()), "Traseu GPS");
        }
        if (p.hasPermissions(2)) {
            MedicalOperations.removeButton(s, v, "removeHospital/" + String.valueOf(selected.id()), "Sterge acest punct");
        }
    }

    private static boolean here(ServerPlayer p, HospitalManager.HospitalSpawn h) {
        return p.level().dimension().location().toString().equals(h.dimension);
    }

    private static BlockPos position(HospitalManager.HospitalSpawn h) {
        return BlockPos.containing((double)h.x, (double)h.y, (double)h.z);
    }

    static UUID listId(List<HospitalManager.HospitalSpawn> places) {
        StringBuilder ids = new StringBuilder();
        places.forEach(h -> ids.append(h.id()).append('/'));
        return UUID.nameUUIDFromBytes(ids.toString().getBytes(StandardCharsets.US_ASCII));
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    static void action(ServerPlayer p, MedicalService.Session s, String key, String input) {
        if (key.startsWith("ask/")) {
            s.pendingRemoval = key.substring(4);
            return;
        } else if (key.equals("cancelRemoval")) {
            s.pendingRemoval = "";
            return;
        } else if (key.equals("nextPage") || key.equals("previousPage")) {
            s.offset = Math.max(0, s.offset + (key.equals("nextPage") ? 15 : -15));
            s.pendingRemoval = "";
            return;
        } else if (s.page == MedicalPackets.Page.FLEET) {
            MedicalGarage.action(p, s, key);
            return;
        } else if (s.page == MedicalPackets.Page.HOSPITALS) {
            MedicalOperations.hospitalAction(p, s, key);
            return;
        } else if (key.equals("supplies") && MedicalOperations.operator(p)) {
            MedicalAdminCommand.openEditor(p);
            return;
        } else {
            if (!p.hasPermissions(2)) throw new IllegalArgumentException();
            if (key.equals("findTarget") || key.startsWith("target/")) {
                ServerPlayer target;
                ServerPlayer serverPlayer = target = key.startsWith("target/") ? p.server.getPlayerList().getPlayer(UUID.fromString(key.substring(7))) : p.server.getPlayerList().getPlayerByName(input);
                if (target == null) {
                    throw new IllegalArgumentException("Jucatorul trebuie sa fie conectat.");
                }
                s.operatorTarget = target.getUUID();
                return;
            } else if (key.equals("thresholds")) {
                MedicalCare.setThresholds(input);
                return;
            } else if (key.equals("recoverSelf") && DownedManager.isDowned((Player)p)) {
                DownedManager.revive(p, p.getMaxHealth(), false);
                return;
            } else {
                ServerPlayer target;
                ServerPlayer serverPlayer = target = s.operatorTarget == null ? null : p.server.getPlayerList().getPlayer(s.operatorTarget);
                if (target == null) {
                    throw new IllegalArgumentException();
                }
                if (key.equals("director/" + String.valueOf(target.getUUID())) && p.hasPermissions(3)) {
                    MedicalService.appointDirector(target, p.getScoreboardName());
                    return;
                } else if (key.equals("recruit/" + String.valueOf(target.getUUID()))) {
                    MedicalService.recruitPlayer(p, target, s);
                    return;
                } else if (key.equals("issue/" + String.valueOf(target.getUUID()))) {
                    MedicalService.replaceTablet(p, target);
                    return;
                } else {
                    if (!key.equals("recover/" + String.valueOf(target.getUUID())) || !DownedManager.isDowned((Player)target)) throw new IllegalArgumentException();
                    DownedManager.revive(target, target.getMaxHealth(), false);
                }
            }
        }
    }

    private static void hospitalAction(ServerPlayer p, MedicalService.Session s, String key) {
        List<HospitalManager.HospitalSpawn> places = HospitalManager.getHospitals();
        if (key.startsWith("hospital/")) {
            s.hospital = UUID.fromString(key.substring(9));
            s.pendingRemoval = "";
        } else if (key.equals("hospitalHere") && p.hasPermissions(2)) {
            HospitalManager.addHospital(p.getX(), p.getY(), p.getZ(), p.getYRot(), p.level().dimension().location().toString());
            s.hospital = places.get(places.size() - 1).id();
        } else if (key.startsWith("clearHospitals/") && p.hasPermissions(2) && key.equals("clearHospitals/" + String.valueOf(MedicalOperations.listId(places))) && MedicalOperations.confirm(s, key)) {
            HospitalManager.clearHospitals();
            s.hospital = null;
        } else {
            HospitalManager.HospitalSpawn h = places.stream().filter(place -> place.id().equals(s.hospital)).findFirst().orElseThrow(IllegalArgumentException::new);
            if (key.equals("hospitalGps/" + String.valueOf(h.id())) && MedicalOperations.here(p, h)) {
                BlockPos at = MedicalOperations.position(h);
                ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("Spital", at.getX(), at.getY(), at.getZ(), true), p);
            } else if (key.equals("removeHospital/" + String.valueOf(h.id())) && p.hasPermissions(2) && MedicalOperations.confirm(s, key)) {
                HospitalManager.removeHospital(places.indexOf(h));
                s.hospital = null;
            } else {
                throw new IllegalArgumentException();
            }
        }
    }
}
