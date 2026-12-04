# Vestele FlowCity (integrate în FlowCityCore, Forge 1.20.1)

Nu există mod separat: vestele sunt iteme `flowcitycore:vest_*` în același registru și același tab de creativ ca restul echipamentului FlowCity, plus pluginul FlowCityBridge pe server care decide accesul. Jar-uri: `FlowCityCore-1.20.1-1.0.0.jar` (server + clienți) și `FlowCityBridge-1.0.0.jar` (server).

## Ce conține
20 de veste. Poliție (Patrol, Officer, Tactical, SWAT, Traffic, Command), EMS (Basic, Paramedic, Advanced, Command), Pompieri (Firefighter, Rescue, Command), Security (Security, Private, Supervisor), civile (Tactical Black, Urban, Utility, Outdoor).
Id-uri: `flowcitycore:vest_police_patrol`, `vest_ems_paramedic`, `vest_fire_command`, `vest_civil_utility` etc.

Fiecare vestă are model 3D propriu (cuburi pe piept/spate/brate): carcasă, curele, plăci de protecție (mici/mari), cummerbund, buzunare modulare (1-4), buzunare cargo, cataramă, insignă metalică pe stânga, stație radio, guler, protecție inghinală, umăruri (pad) la SWAT/Rescue Unit, patch cu emblema pe mâneci, benzi reflectorizante.
Emblemele (PNG cu transparență, desenate de la zero) sunt în `assets/flowcitycore/textures/logos|patches|badges/` pe variante: piept, spate, mânecă, insignă.
Textura fiecărei veste e 1024x1024 (UV-urile modelului sunt normalizate), ca să iasă clară emblema și textul.

## Protecție (categorii de gameplay: LIGHT / STANDARD / HEAVY / SPECIAL)
`config/flowcity-vests.toml` (în folderul serverului și al clientului): defense, toughness, knockbackResistance, durability pe categorie. Implicit 2 / 4 / 6 / 5 semi-armuri (pieptarul de diamant = 8). Nu modifică mecanicile de damage ale TaCZ și nu citește nimic din el; vesta e un `ArmorItem` normal. Durabilitatea se aplică la pornirea jocului, restul la fiecare lovitură.

## Acces (pluginul)
`plugins/FlowCityBridge/vests.yml`: pe vestă `enabled`, `min-rank` (grad MDT minim: Patrol/Traffic 1, Officer 2, Tactical 4, Command 6), `permissions` (oricare), `jobs` (job FlowCity Jobs, în tură); liste goale = liberă. Implicit: poliția cere `flowcity.politie.officer` sau jobul `police`; EMS `flowcity.ems.officer` / `doctor`; pompieri `flowcity.fire.officer` / `fire`; security `flowcity.security`; mecanic `flowcity.mechanic` / `mechanic`; SWAT/Command/Supervisor cer în plus `flowcity.tactical.swat|command|supervisor|paramedic`; civilele sunt libere. `flowcity.tactical.bypass` ocolește totul.
Un neautorizat nu o poate echipa (click în inventar, shift-click, click-dreapta) și, ca plasă de siguranță, o vestă purtată de un neautorizat e scoasă periodic (`tactical-gear.yml`).
Comenzi: `/tgear` (ce poți purta), `/tgear give <jucător> <vestă>`, `/tgear reload`; jurnal de distribuire în `plugins/FlowCityBridge/tactical/log.tsv`.
Kituri: itemele sunt iteme reale de registru, deci se adaugă în FAdmin → Kituri → căutare în registru (`flowcitycore:vest_...`).

## Ce NU e încă făcut (din specificația completă)
Personalizare modulară (patch cu nume/grad/număr validat de server), modul „TACTICAL GEAR” în FAdmin cu preview, editor de logo-uri/patch-uri, fișierele separate `vest-permissions/protection/customization.yml` (acum: `vests.yml` + `tactical-gear.yml` + toml-ul), uzură/stare pe vestă (acum doar durabilitatea vanilla), mesaje Common dedicate (echipare/scoatere/sincronizare), adaptor de damage pentru TaCZ, greutate virtuală.

## Netestat în joc
CI verifică doar compilarea. Neverificat: aspectul modelelor pe personaj (proporții, suprapuneri între buzunare/plăci/insignă), emblemele pe mâneci, prima persoană, skin-uri cu mâneci late (slim), blocarea echipării în inventar pe Arclight, `/tgear give`. Numele materialului itemului pe Arclight/Mohist se presupune `FLOWCITYCORE_VEST_<ID>`; dacă `/tgear give` zice „itemul nu există”, vezi numele din consolă și spune-mi.
