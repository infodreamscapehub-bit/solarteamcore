# Vehicule FlowCity (1.20.1) — arhitectură

Vehiculele sunt **în FlowCityCore** (pachetul `ro.solarstudios.flowcity.vehicles`, resurse sub namespace-ul `flowcityvehicles`, ca id-urile `flowcityvehicles:<nume>` să rămână cele din fostul addon). Sunt construite peste modul `vehicle` (MrCrayfish Vehicle, port neoficial, GPL-3.0), care e dependență **opțională** (`mods.toml`, `mandatory=false`, `ordering=AFTER`): `FlowCity` apelează `VehiclesInit.init` doar dacă `ModList.isLoaded("vehicle")`; fără el nicio clasă de vehicul nu se încarcă. Varianta `FlowCityCore-...-JIJ` include deja Vehicle + Framework.
**Fostul jar `FlowCityVehicles` trebuie scos din `mods/`** (aceleași id-uri înregistrate de două ori = crash). **Nu copiem cod sau asset-uri din el**: ne înregistrăm entitățile prin API-ul lui public.

## API folosit (verificat pe jar-ul `26w46a-1.20.1-theKeyUpdate`)
- `VehicleRegistry.registerVehicle(new VehicleRegistry.Entry<>(ResourceLocation, Supplier<EntityType>))`
- Entitate: `extends LandVehicleEntity` (ctor `(EntityType, Level)`); tip înregistrat în registrul NOSTRU (`flowcityvehicles:<nume>`), `sized`, tracking 256, interval 1, velocity updates.
- Proprietăți (fizică, roți, locuri, motor, sunet): `data/flowcityvehicles/vehicles/properties/<nume>.json`, cheia = id-ul entității.
- Client: `VehicleUtil.registerVehicleRenderer(event, type, Function)` cu un renderer care extinde `AbstractLandVehicleRenderer`; modelele = `ComponentModel(ResourceLocation)` înregistrate prin `ModelEvent.RegisterAdditional`; modele JSON standard (cuburi).
- Compilare: set de surse separat `mod/src/vehicles/java` (vezi `mod/build.gradle`), compilat contra stub-urilor de semnături ale portului `26w46a-1.20.1-theKeyUpdate` din `mod/src/vehicles/java/com/mrcrayfish` (excluse din jar). Jar-ul CurseForge din `compileOnly`/JIJ e altă versiune a portului, cu alt API.

## Structură
`vehicles/` : `VehiclesInit` (pornire condiționată), `FcVehicles` (registru), `FcVehiclesClient` (modele+randare), `<Nume>Entity`, `<Nume>Renderer`.
Modele: generate de `tools/gen_<nume>.py` (cuburi originale + textură de paletă, fără logo-uri de mărci).

## Integrare RP
Garaj/dealer/pound folosesc `EntityType.byString(c.type)`, deci `flowcityvehicles:loganpd` merge direct în `GarageData`/`CarsServer` (cheie, placă, facțiune, combustibil). Test rapid: `/summon flowcityvehicles:loganpd`.

## Faza 1–4: Logan PD
Caroserie + habitaclu + geamuri, dungă și text POLIȚIA (textură generată), faruri/stopuri, bare, girofar cu două stări alternante (albastru/roșu) comandat de **claxon** (starea HORN sincronizată de modul), farurile se aprind când e condus. 4 locuri, 4 roți, fizică de la `LandVehicleEntity` (putere 17, ~sport mediu).

## Limite (oneste)
- Nimic testat în joc; compilarea o face CI.
- Fără uși care se deschid / animații de capotă (necesită `cosmetics` + modele de piesă), fără sunet de sirenă propriu (se folosește claxonul modulului), fără volan randat.
- Modele din cuburi: aspect „blocky”, nu realist. Orientarea textului POLIȚIA pe uși poate fi oglindită (se corectează din UV în `gen_loganpd.py`).
- Modul `vehicle` e GPL-3.0: jar-ul lui nu se comite în repo; se instalează separat (sau se folosește varianta JIJ). FlowCityCore nu conține cod din el, dar îl apelează când e prezent.
- Depinde de versiunea portului neoficial; o actualizare a lui poate schimba semnături.

## Estimare pentru celelalte 35
Fiecare vehicul = un `.json` de proprietăți + un model generat + (opțional) renderer/entitate proprie; cu Logan PD ca șablon, ~1 sesiune per 4–6 vehicule similare (civile/SUV/sport), mai mult pentru camioane (remorci), motociclete (`MotorcycleEntity`) și urgență (sirene proprii, uși).

## Duba S.A.S. (`flowcityvehicles:sasvan`)
Furgon de intervenție după planșa de referință (6 vederi): caroserie întunecată, geamuri laterale, dungă albastră, text **S.A.S** pe uși/capotă/spate, stemă mică (originală), girofar pe plafon + lumini albastre în grilă (alternante la claxon), faruri când e condus, 6 locuri, 4 roți. Model generat de `tools/gen_sasvan.py` (grilă generică, **fără emblema de marcă** din poză). Test: `/summon flowcityvehicles:sasvan`. Nimic testat în joc: pozițiile locurilor/roților sunt estimate după Logan PD și pot cere ajustări.

## Pachetul "flowcity-vehicles" (5 vehicule terestre)
Modele Blockbench primite de la proprietar (`tools/vehicles-blockbench/*.bbmodel`), importate cu `python3 tools/import_flowcity_pack.py <pachet>`:
`flowcityvehicles:ambulance`, `police_car`, `taxi`, `city_sedan` (vopsibil, tintindex 0), `fire_truck`. Entitate generica `CityVehicleEntity` + `CityVehicleRenderer` (caroserie dintr-un singur model).
- Proprietatile din pachet erau in schema veche (`general/axles/position`) si au fost rescrise in schema portului (`seats/wheels/extended`); pozitiile rotilor si locurilor vin din elementele modelului (`front_axle`/`rear_axle`, scaunele, bancheta).
- Rotatii invalide corectate (vanilla accepta doar 0/±22.5/±45): ambulanta `hood_top` -10 -> 0, politie `a_pillar_*` -28 -> -22.5.
- Scara corpului (`position.body.scale` 1.3 din schema veche) NU se aplica: modelele se randeaza la marimea din fisier.
- Elicopterul din pachet a fost scos din repo (cere clase de elicopter ale modului `vehicle`, neverificabile); ramane doar in arhiva originala a proprietarului.
- Neverificat in joc: valorile de putere/rezervor, inaltimea rotilor (y=3.5/4.5), pozitia locurilor si a mufei de combustibil/contact sunt estimari.

## Mașinile RYL (25 de modele)
Modele Blockbench + texturi primite de la proprietar (co-fondator RYL), importate cu
`python3 tools/import_ryl.py <folder-modele> <folder-texturi>` (sursele nu sunt în repo, doar rezultatul).
Id-uri (`/summon flowcityvehicles:<id>`): `supramk4`, `rs7`, `w140`, `sclass`, `bmwe36`, `bmwm2`, `bmwm2pd`, `challenger`,
`dacia1310`, `golf`, `gtrr34`, `nissan_gtr`, `silvia`, `lexuspd`, `loganpd_r`, `taxi_r`, `mrbean`, `trawk`, `riot`, `police`,
`sport`, `mysterymachine`, `roaderd`, `roaderp`, `roaders`.
- Caroseria se unește cu ușile, capota și portbagajul într-un singur model (`models/vehicle/ryl/<id>.json`); varianta `_2_body`
  (capotă și uși deschise) nu se folosește. Ușile nu se deschid.
- Texturile sunt redenumite în căi valide (fără spații/majuscule) în `textures/vehicle/ryl/...`; fețele `#missing` din Blockbench
  primesc textura vecină din același cub.
- `bodyTransform.scale` = 1.4 (≈1.6 blocuri lățime, ≈3.8 lungime). Vopsibile (spray) unde modelul are `tintindex`.
- Roțile sunt roțile modului `vehicle`, puse în arcadele citite de pe vederea laterală (`WHEELS` în script); la bmwe36, challenger,
  lexuspd, loganpd_r, taxi_r, mrbean arcadele nu se văd în model și pozițiile sunt estimate.
- Neimportate: motocicletele (zx6r, surron, kukirin), barca, hovercraft-ul și căruța (alte tipuri de vehicul, nu sunt în stub-uri).

## Convenția de coordonate (verificată în sursa portului)
Caroseria se randează cu centrul modelului (8,8,8) în originea vehiculului, iar roțile/locurile sunt în același cadru:
**offset x/z = coordonata din model − 8**, **y roată = y-ul centrului roții în model**. Importul vechi al pachetului „flowcity-vehicles”
folosea z din model direct (roți și locuri cu 8 px prea în față); corectat.
`assets/minecraft/atlases/blocks.json` adaugă `textures/vehicle/` în atlasul de blocuri (altfel texturile Logan PD / S.A.S. / RYL lipsesc).

## Mașinile din pachetul EGK (24)
Assets dintr-un mod MrCrayfish modificat (EGK), importate cu `python3 tools/import_egk.py <folder vehicle>`; au proprietățile
ORIGINALE (schema veche 1.16), rescrise în schema portului: roțile, locurile, scara caroseriei și mufele sunt cele din pachet.
Id-uri: `duster`, `duster_police`, `duster_jandarmerie`, `dacia_logan`, `dacia_logan_pd`, `golf3`, `golf3_police`, `gclass`,
`gclass_offroad`, `jeep`, `mecanic`, `mini_cooper`, `police_classic`, `ravex`, `salvora`, `amazon`, `beti`, `bmw_m8`, `bmwm3`,
`brabus`, `duba_police`, `duba_primarie`, `fiat`, `formula1`. Texturile mutate din namespace-ul `vehicle` în `flowcityvehicles:vehicle/egk/`.
Neimportabile din pachet: Audi, Mercedes AMG, Porsche, Bugatti, VW Polo, camioanele, van-urile (au doar textură + proprietăți, fără model),
plus vehiculele de bază MrCrayfish (ATV, karturi etc., există deja în modul `vehicle`). Formula 1 avea roți proprii: cu roțile modului ies foarte mici.
