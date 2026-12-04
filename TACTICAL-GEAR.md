# FlowCity Tactical Gear (addon `flowcitytactical`, Forge 1.20.1)

23 de veste 3D originale, cu logo-uri originale pe facțiune. Jar separat: `FlowCityTactical-1.20.1-1.0.0.jar` (în `mods/`, pe server și pe clienți) + pluginul FlowCityBridge pe server.

## Ce conține
Poliție (Patrol, Officer, SWAT, Traffic, Command), EMS (Basic, Paramedic, Command), Pompieri (Rescue, Department, Command, Rescue Unit), Security (FlowCity, Private, Supervisor, Event), Mecanici (FlowCity, Workshop, Service Technician), civile (Tactical Black, Urban, Utility, Outdoor).
Id-uri: `flowcitytactical:police_patrol`, `ems_paramedic`, `fire_command`, `civil_utility` etc. (tab de creativ „FlowCity Tactical Gear”).

Fiecare vestă are model 3D propriu (cuburi pe piept/spate/brate): carcasă, curele, plăci de protecție (mici/mari), cummerbund, buzunare modulare (1-4), buzunare cargo, cataramă, insignă metalică pe stânga, stație radio, guler, protecție inghinală, umăruri (pad) la SWAT/Rescue Unit, patch cu emblema pe mâneci, benzi reflectorizante.
Emblemele (PNG cu transparență, desenate de la zero) sunt în `assets/flowcitytactical/textures/logos|patches|badges/` pe variante: piept, spate, mânecă, insignă.
Textura fiecărei veste e 1024x1024 (UV-urile modelului sunt normalizate), ca să iasă clară emblema și textul.

## Protecție (categorii de gameplay: LIGHT / STANDARD / HEAVY / SPECIAL)
`config/flowcity-tactical.toml` (în folderul serverului și al clientului): defense, toughness, knockbackResistance, durability pe categorie. Implicit 2 / 4 / 6 / 5 semi-armuri (pieptarul de diamant = 8). Nu modifică mecanicile de damage ale TaCZ și nu citește nimic din el; vesta e un `ArmorItem` normal. Durabilitatea se aplică la pornirea jocului, restul la fiecare lovitură.

## Acces (pluginul)
`plugins/FlowCityBridge/vests.yml`: pe vestă `enabled`, `permissions` (oricare), `jobs` (job FlowCity Jobs, în tură); liste goale = liberă. Implicit: poliția cere `flowcity.politie.officer` sau jobul `police`; EMS `flowcity.ems.officer` / `doctor`; pompieri `flowcity.fire.officer` / `fire`; security `flowcity.security`; mecanic `flowcity.mechanic` / `mechanic`; SWAT/Command/Supervisor cer în plus `flowcity.tactical.swat|command|supervisor`; civilele sunt libere. `flowcity.tactical.bypass` ocolește totul.
Un neautorizat nu o poate echipa (click în inventar, shift-click, click-dreapta) și, ca plasă de siguranță, o vestă purtată de un neautorizat e scoasă periodic (`tactical-gear.yml`).
Comenzi: `/tgear` (ce poți purta), `/tgear give <jucător> <vestă>`, `/tgear reload`; jurnal de distribuire în `plugins/FlowCityBridge/tactical/log.tsv`.
Kituri: itemele sunt iteme reale de registru, deci se adaugă în FAdmin → Kituri → căutare în registru (`flowcitytactical:...`).

## Ce NU e încă făcut (din specificația completă)
Grade (restricții pe grad MDT), personalizare modulară (patch cu nume/grad/număr validat de server), modul „TACTICAL GEAR” în FAdmin cu preview, editor de logo-uri/patch-uri, fișierele separate `vest-permissions/protection/customization.yml` (acum: `vests.yml` + `tactical-gear.yml` + toml-ul modului), greutate virtuală.

## Netestat în joc
CI verifică doar compilarea. Neverificat: aspectul modelelor pe personaj (proporții, suprapuneri între buzunare/plăci/insignă), emblemele pe mâneci, prima persoană, skin-uri cu mâneci late (slim), blocarea echipării în inventar pe Arclight, `/tgear give`. Numele materialului itemului pe Arclight/Mohist se presupune `FLOWCITYTACTICAL_<ID>`; dacă `/tgear give` zice „itemul nu există”, vezi numele din consolă și spune-mi.
