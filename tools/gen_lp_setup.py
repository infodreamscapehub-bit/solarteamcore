#!/usr/bin/env python3
"""Genereaza plugin/src/main/resources/lp-setup.txt (grupuri LuckPerms FlowCity, de la zero).

Rulare: python3 tools/gen_lp_setup.py   (apoi commit). In joc: /lpsetup (aplica) sau /lpsetup reset confirm (sterge tot si reface).
Nodurile cu default TRUE in plugin.yml (telefon, gps, ATM, joburi, kituri...) NU se mai seteaza: le au toti. Aici sunt doar cele care
nu sunt implicite (staff, factiuni, VIP, bonusuri de salariu).
"""
import os

SC = dict(zip("abcdefghijklmnopqrstuvwxyz", "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀsᴛᴜᴠᴡxʏᴢ"))


def hexrgb(h):
    return [int(h[i:i + 2], 16) for i in (0, 2, 4)]


def grad(text, c1, c2):
    letters = [ch for ch in text]
    n = max(1, len(letters) - 1)
    a, b = hexrgb(c1), hexrgb(c2)
    out = ""
    for i, ch in enumerate(letters):
        t = i / n
        col = "".join("%02x" % round(a[k] + (b[k] - a[k]) * t) for k in range(3))
        out += "&#%s&l%s" % (col, SC.get(ch.lower(), ch) if ch.isalpha() else ch)
    return out


G = []  # (id, nume, weight, c1, c2, parents, perms, payday?)


def g(id_, name, w, c1, c2, parents=("default",), perms=(), pay=True):
    G.append(dict(id=id_, name=name, w=w, c1=c1, c2=c2, parents=list(parents), perms=list(perms), pay=pay))


# --- Cetatean (baza). Nu seteaza noduri: cele de baza sunt default TRUE.
g("default", "Cetatean", 1, "8fa3bd", "d6e2f2", parents=(), pay=False)

# --- Donatori (lant): fiecare include gradul de dedesubt
g("vip", "VIP", 20, "fdc830", "f37335", perms=["flowcity.kit.premium"])
g("vipplus", "VIP+", 22, "f7971e", "ffe259", parents=("vip",))
g("premium", "Premium", 24, "11998e", "38ef7d", parents=("vipplus",), perms=["flowcity.fjobs.premium"])
g("elite", "Elite", 26, "8e2de2", "d66dff", parents=("premium",))
g("legend", "Legend", 28, "ff512f", "f09819", parents=("elite",), perms=["flowcity.kit.veteran"])

# --- Poliție
POL = ["flowcity.politie.officer", "flowcity.police.*", "flowcity.mdt.use", "flowcity.faction.politie"]
g("politist", "Politist", 40, "4da3ff", "2f7fd6", perms=POL)
g("agentrutier", "Agent Rutier", 41, "5ab0ff", "2f7fd6", parents=("politist",))
g("detectiv", "Detectiv", 41, "7f8cff", "3b4bb5", parents=("politist",))
g("ofiter", "Ofiter", 42, "4da3ff", "1f5fc2", parents=("politist",))
g("comisar", "Comisar", 44, "3d8bff", "163e91", parents=("ofiter",), perms=["flowcity.police.bodycam.manage"])
g("sefpolitie", "Sef Politie", 46, "2b6fe0", "0d2a6b", parents=("comisar",), perms=["flowcity.politie.admin", "flowcity.mdt.admin", "flowcity.radio.official.*"])
g("jandarm", "Jandarm", 40, "5f8f5f", "2f5f2f", perms=POL)

# --- EMS
EMS = ["flowcity.ems.officer", "flowcity.kit.ems"]
g("medic", "Medic", 38, "ff6b6b", "c92a2a", perms=EMS)
g("paramedic", "Paramedic", 40, "ff6b6b", "e03131", parents=("medic",))
g("doctor", "Doctor", 41, "ff8787", "c92a2a", parents=("paramedic",), perms=["flowcity.kit.ems.advanced"])
g("sefspital", "Sef Spital", 42, "e03131", "7a1010", parents=("doctor",), perms=["flowcity.kit.ems.command"])

# --- Pompieri
g("pompier", "Pompier", 39, "ff922b", "d9480f", perms=["flowcity.kit.fire", "flowcity.kit.fire.firefighter"])
g("pompiersenior", "Pompier Senior", 40, "ff922b", "c2410c", parents=("pompier",), perms=["flowcity.kit.fire.senior"], pay=False)
g("sefpompieri", "Sef Pompieri", 41, "e8590c", "7c2d12", parents=("pompiersenior",), perms=["flowcity.kit.fire.chief"], pay=False)

# --- Primarie
g("functionar", "Functionar", 40, "94d82d", "5c940d", perms=["flowcity.cityservices.clerk"])
g("viceprimar", "Viceprimar", 44, "82c91e", "3b5d0a", parents=("functionar",))
g("primar", "Primar", 46, "69db7c", "2b8a3e", parents=("viceprimar",), perms=["flowcity.cityservices.admin"])

# --- Justitie
g("avocat", "Avocat", 36, "ced4da", "868e96")
g("procuror", "Procuror", 37, "adb5bd", "495057", parents=("avocat",))
g("judecator", "Judecator", 38, "868e96", "212529", parents=("procuror",))

# --- Meserii
g("jurnalist", "Jurnalist", 35, "74c0fc", "1971c2", perms=["flowcity.hype.cnn", "flowcity.kit.cnn", "flowcity.ads.moderate"])
g("mecanic", "Mecanic", 35, "ffa94d", "e67700", perms=["flowcity.tuning.mechanic", "flowcity.kit.mechanic"])
g("taximetrist", "Taximetrist", 35, "ffe066", "f08c00", perms=["flowcity.taxi.driver"])
for gid, nm, c1, c2 in [("bodyguard", "Bodyguard", "868e96", "343a40"), ("curier", "Curier", "ffc078", "e8590c"), ("sofer", "Sofer", "a5d8ff", "1c7ed6"),
                        ("fermier", "Fermier", "b2f2bb", "2f9e44"), ("miner", "Miner", "ced4da", "495057"), ("pescar", "Pescar", "99e9f2", "0c8599"),
                        ("vanzator", "Vanzator", "ffd8a8", "d9480f"), ("barman", "Barman", "eebefa", "9c36b5")]:
    g(gid, nm, 34, c1, c2)

# --- Mafie
g("asociat", "Asociat", 30, "868e96", "495057", pay=False)
g("soldat", "Soldat", 31, "adb5bd", "343a40", parents=("asociat",), pay=False)
g("capo", "Capo", 32, "c92a2a", "5f1010", parents=("soldat",), pay=False)
g("consigliere", "Consigliere", 33, "a61e4d", "4a0d22", parents=("capo",), pay=False)
g("don", "Don", 34, "7a1010", "1a0505", parents=("consigliere",), pay=False)

# --- Staff (nivelurile FAdmin: helper < moderator < administrator < manager < developer < owner)
g("trialhelper", "Trial Helper", 58, "63e6be", "20c997", pay=False, perms=["flowcity.fadmin.helper", "flowcity.hype.cnn"])
g("helper", "Helper", 60, "38d9a9", "0ca678", parents=("trialhelper",), pay=False, perms=["flowcity.fadmin.helper"])
g("moderator", "Moderator", 70, "4dabf7", "1c7ed6", parents=("helper",), pay=False,
  perms=["flowcity.fadmin.moderator", "flowcity.hype.cnn.delete", "flowcity.fines.admin", "flowcity.houses.bypass", "flowcity.ads.moderate", "flowcity.id.list"])
g("admin", "Admin", 80, "ff6b6b", "c92a2a", parents=("moderator",), pay=False,
  perms=["flowcity.fadmin.administrator", "flowcity.houses.admin", "flowcity.payday.admin", "flowcity.hype.admin", "flowcity.fjobs.admin", "flowcity.kit.admin",
         "flowcity.items.admin", "flowcity.announcements.view", "flowcity.announcements.create"])
g("headadmin", "Head Admin", 85, "ff8787", "a61e4d", parents=("admin",), pay=False,
  perms=["flowcity.announcements.broadcast", "flowcity.announcements.manage", "flowcity.garaje.admin", "flowcity.stores.admin", "flowcity.bank.admin", "flowcity.fpay.admin",
         "flowcity.shop.admin", "flowcity.id.admin"])
g("manager", "Manager", 90, "da77f2", "9c36b5", parents=("headadmin",), pay=False,
  perms=["flowcity.fadmin.manager", "flowcity.fadmin.permissions", "flowcity.auto.admin", "flowcity.dealer.admin", "flowcity.tuning.admin", "flowcity.gates.admin",
         "flowcity.permits.admin", "flowcity.cityservices.admin", "flowcity.mdt.admin", "flowcity.radio.admin", "flowcity.help.admin", "flowcity.battlepass.admin",
         "flowcity.notify.admin", "flowcity.beginner.admin", "flowcity.charger.admin", "flowcity.mecanic.admin", "flowcity.ads.admin", "flowcity.gps.admin"])
g("coowner", "Co-Owner", 95, "ffd43b", "f08c00", parents=("manager",), pay=False,
  perms=["flowcity.fadmin.developer", "flowcity.notify.founder", "flowcity.announce.founder", "flowcity.announcements.broadcast", "flowcity.update", "flowcity.lpsetup"])
g("owner", "Owner", 100, "ffd43b", "ff512f", parents=("coowner",), pay=False, perms=["flowcity.fadmin.owner", "*"])


def payday_groups():
    import re
    y = open(os.path.join(os.path.dirname(__file__), "..", "plugin", "src", "main", "resources", "payday.yml"), encoding="utf-8").read()
    m = re.search(r"^groups:\n((?:  \w+: \d+\n)+)", y, re.M)
    return set(re.findall(r"  (\w+): \d+", m.group(1))) if m else set()


PAY = payday_groups()
out = ["# FlowCity - grupuri LuckPerms generate cu tools/gen_lp_setup.py (NU edita de mana: modifica scriptul si regenereaza).",
       "# /lpsetup = aplica. /lpsetup reset confirm = sterge grupurile vechi si noi si reface totul de la zero.",
       "# Dupa: /lp sync, apoi pune-ti grupul: /lp user <nume> parent set owner. Nodurile de baza (telefon, GPS, ATM, joburi, kituri) sunt implicite pentru toti.",
       ""]
for x in G:
    i = x["id"]
    p = grad(x["name"], x["c1"], x["c2"])
    out.append("# --- " + x["name"])
    if i != "default":
        out.append("lp creategroup " + i)
    out.append("lp group %s setweight %d" % (i, x["w"]))
    out.append('lp group %s setdisplayname "%s"' % (i, p))
    out.append('lp group %s meta setprefix %d "%s &r"' % (i, x["w"], p))
    for par in x["parents"]:
        out.append("lp group %s parent add %s" % (i, par))
    perms = list(x["perms"])
    if x["pay"] and i in PAY:
        perms.append("flowcity.payday." + i)
    for n in perms:
        out.append("lp group %s permission set %s true" % (i, n))
    out.append("")
open(os.path.join(os.path.dirname(__file__), "..", "plugin", "src", "main", "resources", "lp-setup.txt"), "w", encoding="utf-8").write("\n".join(out))
open(os.path.join(os.path.dirname(__file__), "..", "plugin", "src", "main", "resources", "lp-groups.txt"), "w", encoding="utf-8").write("\n".join(x["id"] for x in G) + "\n")
print(len(G), "grupuri;", "fara payday:", sorted(PAY - {x["id"] for x in G}))
