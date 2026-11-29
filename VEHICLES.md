# Vehicule FlowCity (1.20.1) — arhitectură

Vehiculele sunt **în FlowCityCore** (nu un addon separat), construite peste modul `vehicle` (MrCrayfish Vehicle, port neoficial ItsUniqueGamer, GPL-3.0), care rămâne dependență opțională (`mods.toml`, `mandatory=false`). **Nu copiem cod sau asset-uri din el**: ne înregistrăm entitățile prin API-ul lui public.

## API folosit (verificat pe jar-ul `26w46a-1.20.1-theKeyUpdate`)
- `VehicleRegistry.registerVehicle(new VehicleRegistry.Entry<>(ResourceLocation, Supplier<EntityType>))`
- Entitate: `extends LandVehicleEntity` (ctor `(EntityType, Level)`); tip înregistrat în registrul NOSTRU (`flowcitycore:<nume>`), `sized`, tracking 256, interval 1, velocity updates.
- Proprietăți (fizică, roți, locuri, motor, sunet): `data/flowcitycore/vehicles/properties/<nume>.json`, cheia = id-ul entității.
- Client: `VehicleUtil.registerVehicleRenderer(event, type, Function)` cu un renderer care extinde `AbstractLandVehicleRenderer`; modelele = `ComponentModel(ResourceLocation)` înregistrate prin `ModelEvent.RegisterAdditional`; modele JSON standard (cuburi).
- Compilare: `compileOnly fg.deobf(curse.maven:mrcrayfishs-vehicle-unofficial)` (deja în `build.gradle`); la rulare, tot codul de vehicule pornește doar dacă `ModList.isLoaded("vehicle")` (`VehiclesBoot`).

## Structură
`vehicles/` : `VehiclesBoot` (poarta), `FcVehicles` (registru), `FcVehiclesClient` (modele+randare), `<Nume>Entity`, `<Nume>Renderer`.
Modele: generate de `tools/gen_<nume>.py` (cuburi originale + textură de paletă, fără logo-uri de mărci).

## Integrare RP
Garaj/dealer/pound folosesc `EntityType.byString(c.type)`, deci `flowcitycore:loganpd` merge direct în `GarageData`/`CarsServer` (cheie, placă, facțiune, combustibil). Test rapid: `/summon flowcitycore:loganpd`.

## Faza 1–4: Logan PD
Caroserie + habitaclu + geamuri, dungă și text POLIȚIA (textură generată), faruri/stopuri, bare, girofar cu două stări alternante (albastru/roșu) comandat de **claxon** (starea HORN sincronizată de modul), farurile se aprind când e condus. 4 locuri, 4 roți, fizică de la `LandVehicleEntity` (putere 17, ~sport mediu).

## Limite (oneste)
- Nimic testat în joc; compilarea o face CI.
- Fără uși care se deschid / animații de capotă (necesită `cosmetics` + modele de piesă), fără sunet de sirenă propriu (se folosește claxonul modulului), fără volan randat.
- Modele din cuburi: aspect „blocky”, nu realist. Orientarea textului POLIȚIA pe uși poate fi oglindită (se corectează din UV în `gen_loganpd.py`).
- Modul `vehicle` e GPL-3.0: jar-ul lui nu se comite; FlowCityCore îl cere separat pe server și client.
- Depinde de versiunea portului neoficial; o actualizare a lui poate schimba semnături.

## Estimare pentru celelalte 35
Fiecare vehicul = un `.json` de proprietăți + un model generat + (opțional) renderer/entitate proprie; cu Logan PD ca șablon, ~1 sesiune per 4–6 vehicule similare (civile/SUV/sport), mai mult pentru camioane (remorci), motociclete (`MotorcycleEntity`) și urgență (sirene proprii, uși).
