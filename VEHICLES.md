# Vehicule FlowCity (1.20.1) — arhitectură

Vehiculele sunt într-un **addon separat** (`addon-vehicles/`, jar `FlowCityVehicles-1.20.1`, mod id `flowcityvehicles`), construit peste modul `vehicle` (MrCrayfish Vehicle, port neoficial ItsUniqueGamer, GPL-3.0), care e dependență obligatorie a addonului (`mods.toml`); FlowCityCore rămâne neschimbat și funcționează și fără el. **Nu copiem cod sau asset-uri din el**: ne înregistrăm entitățile prin API-ul lui public.

## API folosit (verificat pe jar-ul `26w46a-1.20.1-theKeyUpdate`)
- `VehicleRegistry.registerVehicle(new VehicleRegistry.Entry<>(ResourceLocation, Supplier<EntityType>))`
- Entitate: `extends LandVehicleEntity` (ctor `(EntityType, Level)`); tip înregistrat în registrul NOSTRU (`flowcityvehicles:<nume>`), `sized`, tracking 256, interval 1, velocity updates.
- Proprietăți (fizică, roți, locuri, motor, sunet): `data/flowcityvehicles/vehicles/properties/<nume>.json`, cheia = id-ul entității.
- Client: `VehicleUtil.registerVehicleRenderer(event, type, Function)` cu un renderer care extinde `AbstractLandVehicleRenderer`; modelele = `ComponentModel(ResourceLocation)` înregistrate prin `ModelEvent.RegisterAdditional`; modele JSON standard (cuburi).
- Compilare: stub-uri de semnături în `addon-vehicles/src/main/java/com/mrcrayfish` (excluse din jar, fără cod din modul); la rulare clasele vin din jar-ul `vehicle`.

## Structură
`vehicles/` : `FlowCityVehicles` (@Mod), `FcVehicles` (registru), `FcVehiclesClient` (modele+randare), `<Nume>Entity`, `<Nume>Renderer`.
Modele: generate de `tools/gen_<nume>.py` (cuburi originale + textură de paletă, fără logo-uri de mărci).

## Integrare RP
Garaj/dealer/pound folosesc `EntityType.byString(c.type)`, deci `flowcityvehicles:loganpd` merge direct în `GarageData`/`CarsServer` (cheie, placă, facțiune, combustibil). Test rapid: `/summon flowcityvehicles:loganpd`.

## Faza 1–4: Logan PD
Caroserie + habitaclu + geamuri, dungă și text POLIȚIA (textură generată), faruri/stopuri, bare, girofar cu două stări alternante (albastru/roșu) comandat de **claxon** (starea HORN sincronizată de modul), farurile se aprind când e condus. 4 locuri, 4 roți, fizică de la `LandVehicleEntity` (putere 17, ~sport mediu).

## Limite (oneste)
- Nimic testat în joc; compilarea o face CI.
- Fără uși care se deschid / animații de capotă (necesită `cosmetics` + modele de piesă), fără sunet de sirenă propriu (se folosește claxonul modulului), fără volan randat.
- Modele din cuburi: aspect „blocky”, nu realist. Orientarea textului POLIȚIA pe uși poate fi oglindită (se corectează din UV în `gen_loganpd.py`).
- Modul `vehicle` e GPL-3.0: jar-ul lui nu se comite; addonul îl cere separat pe server și client. Addonul e marcat GPL-3.0-or-later în `mods.toml` (nu conține cod din el, dar îl apelează).
- Depinde de versiunea portului neoficial; o actualizare a lui poate schimba semnături.

## Estimare pentru celelalte 35
Fiecare vehicul = un `.json` de proprietăți + un model generat + (opțional) renderer/entitate proprie; cu Logan PD ca șablon, ~1 sesiune per 4–6 vehicule similare (civile/SUV/sport), mai mult pentru camioane (remorci), motociclete (`MotorcycleEntity`) și urgență (sirene proprii, uși).

## Duba S.A.S. (`flowcityvehicles:sasvan`)
Furgon de intervenție după planșa de referință (6 vederi): caroserie întunecată, geamuri laterale, dungă albastră, text **S.A.S** pe uși/capotă/spate, stemă mică (originală), girofar pe plafon + lumini albastre în grilă (alternante la claxon), faruri când e condus, 6 locuri, 4 roți. Model generat de `tools/gen_sasvan.py` (grilă generică, **fără emblema de marcă** din poză). Test: `/summon flowcityvehicles:sasvan`. Nimic testat în joc: pozițiile locurilor/roților sunt estimate după Logan PD și pot cere ajustări.

## Pachetul "flowcity-vehicles" (5 vehicule terestre)
Modele Blockbench primite de la proprietar (`addon-vehicles/blockbench/*.bbmodel`), importate cu `python3 tools/import_flowcity_pack.py <pachet>`:
`flowcityvehicles:ambulance`, `police_car`, `taxi`, `city_sedan` (vopsibil, tintindex 0), `fire_truck`. Entitate generica `CityVehicleEntity` + `CityVehicleRenderer` (caroserie dintr-un singur model).
- Proprietatile din pachet erau in schema veche (`general/axles/position`) si au fost rescrise in schema portului (`seats/wheels/extended`); pozitiile rotilor si locurilor vin din elementele modelului (`front_axle`/`rear_axle`, scaunele, bancheta).
- Rotatii invalide corectate (vanilla accepta doar 0/±22.5/±45): ambulanta `hood_top` -10 -> 0, politie `a_pillar_*` -28 -> -22.5.
- Scara corpului (`position.body.scale` 1.3 din schema veche) NU se aplica: modelele se randeaza la marimea din fisier.
- Elicopterul (`addon-vehicles/pending-helicopter/`) nu e inregistrat: cere `HelicopterEntity` / `AbstractHelicopterRenderer`, care nu sunt in stub-urile de compilare si nu pot fi verificate.
- Neverificat in joc: valorile de putere/rezervor, inaltimea rotilor (y=3.5/4.5), pozitia locurilor si a mufei de combustibil/contact sunt estimari.
