# FlowCity - Porți inteligente și telecomenzi

Document de arhitectură. **Nimic din acest sistem nu a fost rulat în joc**: s-a compilat în CI, iar logica pură (registru, asocieri, program, defecte) are teste unitare. Multiplayer, randarea 3D și interacțiunea cu blocurile modate sub Arclight sunt **neverificate**.

## 1. Arhitectura aleasă

Autoritatea este **pluginul Bridge** (`plugin/.../gates/`). Modul-ul (`mod116/` pentru 1.16.5 și `mod/` pentru 1.20.1, același cod portat) face doar trei lucruri:

| Parte | Rol |
|---|---|
| Blocul `poarta_bloc` | Invizibil. Proprietatea `open` decide coliziunea: plin când e închis, gol când e deschis. Se schimbă de plugin prin comanda `fcgatemod`, **fără teleportare de blocuri**. |
| Blocul `poarta_panou` | Panou de control (cititor card + interfon). Logica e în plugin. |
| `GatesClient` | Primește de la server starea porților din apropiere și le **desenează animat** (interpolare din starea + momentul primirii), plus LED-ul de stare și feedback-ul telecomenzii. |

Fluxul unui click: telecomandă / card / panou → plugin verifică **serial + poartă în registrul de pe server** → `Gate.toggle(...)` → plugin trimite `fcgatemod set` (coliziune) și JSON-ul `gates`/`gate` către clienți. Clientul nu trimite niciodată un ID de poartă pe care serverul să-l creadă.

Stocare: `plugins/FlowCityBridge/gates-data.json` (scriere atomică). Configurare: `gates.yml`, `items.yml`.

## 2. Telecomenzi și asocieri

6 tipuri (serie unică, protejată de framework-ul `Serials`; duplicatele se șterg și se revocă): `telecomanda_casa`, `_garaj`, `_industriala`, `_bariera`, `_comerciala`, `_universala` (doar staff). Plus `card_acces` (nu cardul bancar).

- Click dreapta: animație scurtă + LED + sunet; serverul caută porțile asociate într-o rază configurabilă.
- Asociere **many-to-many** telecomandă↔poartă, verificată pe server după serie + poartă.
- Revocare, schimbare proprietar, duplicare autorizată (doar proprietarul, cu taxă, serie nouă, copiază doar porțile proprii de același tip), ștergere asociere.
- Baterie descărcată = defect (bateria e ținută în registru, nu pe item).
- Rate-limit și anti-dup pe serie.

## 3. Porți

7 tipuri, fiecare cu animație proprie: casă (2 canaturi), culisantă, batantă, barieră de parcare, industrială (rulou), securizată (iese și culisează), facțiune.
Stări afișate: `CLOSED, OPENING, OPEN, CLOSING, LOCKED, FAULTY` (în model, mișcarea fizică e separată de `locked`/`emergency`/defecte).

Funcții: auto-închidere, deschidere din interior, vehicule autorizate (după **plăcuță / id permanent al mașinii**, nu UUID de entitate), interfon, mod manual de urgență, program de acces (inclusiv ferestre peste miezul nopții), istoric (60 intrări/poartă, audit 500).

Defecte: motor, curent, siguranță, comandă, telecomandă descărcată. Apar aleator (rar, configurabil) sau le declanșează un admin. Integrare **FJobs electrician**: tichet, unelte `el_*` (siguranța și cablul se consumă), plată și XP doar în tură.

## 4. Interfață, drepturi, integrări

- GUI în stil FUi (panou generic `itemfx`): listă, poartă, telecomenzi, permisiuni, program, istoric, interfon, tichete, admin.
- Permisiuni LuckPerms: `flowcity.gates.use|manage|build|repair|emergency|universal|universal.any|admin`; FAdmin: `flowcity.fadmin.gates` (secțiunea „Porți (GATES)”, `Cap.GATES`).
- Case: proprietarul casei devine proprietarul porții; la schimbare se revocă accesele vechi (verificare la 60 s).
- Comenzi: `/fcgate` (listă), `/fcgate admin`, `/fcgate tichete`. `/fcgate veh ...` este doar pentru consolă (raportul vehiculelor din mod).
- Constructor „Panou poartă” (`panou_poarta`): meniu tip/dimensiune, construiește celulele + 2 panouri, sau înregistrează blocuri existente prin flood-fill, sau atașează un panou cu Shift+click.

## 5. Limite reale

- Porțile sunt dreptunghiuri pline, **groase de un bloc**, pe axa X sau Z. Limite pe tip în `GateType` (ex. securizată lățime ≤3, barieră înălțime 1, industrială lățime ≤9 și înălțime ≤5). Flood-fill limitat la 80 de blocuri.
- Doar dimensiuni vanilla (overworld/nether/end).
- Coliziunea urmărește animația aproximativ: se deschide la 50% din deschidere, revine la 30% din închidere. Închiderea e refuzată dacă în poartă e un jucător, o entitate sau un vehicul.
- Detecția vehiculelor acoperă doar mașinile din garajul FlowCity scoase în lume (cu `fcVehId`).
- Sunetele sunt cele vanilla. Texturile sunt generate procedural (`tools/gen_gate_textures.py`), originale.
- GUI-ul este panoul generic itemfx (limite de rânduri/butoane).
- Dacă pluginul lipsește, mod-ul nu face nimic: nu există logică de acces pe client.

## 6. Neverificat în joc

Animațiile 3D (aspect, sincronizare cu coliziunea), comportamentul multiplayer, click-ul pe blocuri modate prin Arclight, încărcarea chunk-urilor (resync la `ChunkLoadEvent`), consumul de unelte electrician într-o tură reală, performanța cu multe porți (clientul desenează cel mult 40).

## 7. Teste

`plugin/src/test/.../gates/GatesCoreTest.java` (23 teste: asocieri, many-to-many, revocare, schimbare proprietar, duplicare, program, blocare/urgență, defecte, mișcare/auto-închidere, vehicule, persistență, geometrie, rate-limit). Rulează în CI (`Build FlowCity`).
