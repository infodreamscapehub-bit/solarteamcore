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

## Uzură (stare)
Vesta se uzează din durabilitate (vanilla, la damage normal). Sub `WEAR.startRatio` (implicit 75%) din durabilitate protecția scade liniar până la `minFactor` (40%) la 0%; tooltip-ul arată starea (Nouă / Bună / Uzată / Deteriorată / Critică), protecția efectivă și reducerea la gloanțe.

## TaCZ (adaptor, fără să atingă codul lui)
Citit din sursa TaCZ 1.20.1: TaCZ are atributul `tacz:tacz.bullet_resistance` (0..1) pe care îl aplică singur la `LivingHurtEvent` pentru damage din tag-ul `tacz:bullets`. Vesta pune acest atribut (valoarea `bulletResistance` a categoriei, scalată cu uzura), deci protejează de gloanțele TaCZ fără cod TaCZ în mod. În plus, gloanțele `bullet_ignore_armor` nu uzează armura vanilla, așa că adaptorul `TacDamage` uzează vesta (1 durabilitate la fiecare `bypassDivisor` damage). Nu face nimic pentru alte tipuri de damage și nu verifică zona lovită (cap/trunchi): reducerea se aplică oricărui glonț. Dacă TaCZ nu e instalat, partea de gloanțe se omite singură.

## FAdmin > Tactical Gear (grupul „Roleplay systems”, permisiunea `flowcity.tactical.admin` / OP)
Trei file: **VESTE** (listă cu previzualizare, activare, grad MDT minim, permisiuni, joburi, distribuire către un jucător online), **PROTECȚIE** (defense / toughness / knockback / durabilitate / gloanțe TaCZ pe categorie, uzură, TaCZ; scrie `config/flowcity-vests.toml`, Forge îl reciteste singur, durabilitatea cere repornire) și **ISTORIC** (ultimele distribuiri). Salvarea unei vești rescrie `vests.yml` (comentariile din fișier se pierd).

## Ce NU e încă făcut
Personalizare modulară (patch cu nume/grad/număr validat de server), editor de logo-uri/patch-uri din joc, mesajele Common dedicate (echipare/scoatere/sincronizare), fișierele separate `vest-permissions/protection/customization.yml`, greutate virtuală.

## Netestat în joc
CI verifică doar compilarea. Neverificat: ecranul FAdmin (aranjarea câmpurilor), scrierea/recitirea toml-ului, atributul TaCZ pe vesta purtată (`/attribute` pe tine ca să vezi `tacz:tacz.bullet_resistance`), scăderea protecției cu uzura, aspectul modelelor pe personaj (proporții, suprapuneri între buzunare/plăci/insignă), emblemele pe mâneci, prima persoană, skin-uri cu mâneci late (slim), blocarea echipării în inventar pe Arclight, `/tgear give`. Numele materialului itemului pe Arclight/Mohist se presupune `FLOWCITYCORE_VEST_<ID>`; dacă `/tgear give` zice „itemul nu există”, vezi numele din consolă și spune-mi.
