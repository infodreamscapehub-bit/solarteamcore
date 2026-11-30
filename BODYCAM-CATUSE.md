# Bodycam avansata (video real pe client) — stare reala

## Implementat
- **Captura video reala (client, 1.20.1)**: `PoliceFxClient` captureaza cadre din jocul ofiterului (5 fps implicit, 320x180, JPEG calitate 0.6), le comprima pe thread separat si le scrie intr-un AVI MJPEG (`AviMjpeg`, Java pur, fara librarii) in `flowcity/bodycam/bc_<sesiune>.avi`. Fara microfon, fara audio.
- Recuperare dupa crash: fisierele `.part` raman redeschise si se repara la urmatoarea pornire a clientului (cadrele complete se pastreaza).
- La oprire clientul raporteaza: fisier, bytes, cadre, durata, **SHA-256** → tabela `fc_bodycam_file` (status COMPLETE / EMPTY / FAILED, raport validat de `PoliceRules.validateReport`; doar sesiunea proprie, pornita de server, e acceptata).
- HUD pe client: REC clipitor, cronometru, baterie.
- **Baterie**: scade in inregistrare (`items.bodycam.battery-minutes`, implicit 180 min), se reincarca cand e oprita (`charge-minutes`, 120 min), per serial, persistata (`fc_bodycam_dev`). Avertizari 15% / 5%, oprire automata la 0%, nu porneste sub 5%.
- Oprire automata la: durata maxima, bodycam pierduta, drept pierdut, deconectare, oprire server.
- Retentie (`bodycam.retention-days` in config.yml, implicit 30; 0 = nelimitat): fisierele expirate se marcheaza si clientul le sterge local la urmatoarea conectare (`purge`). Coloana `locked` exista pentru dovezi atasate la dosar (nu expira) — **nu e conectata inca la atasarea in dosar**.
- Panoul bodycam arata baterie, stare video, fisier + hash in detaliul sesiunii. Jurnalul/marcajele/raport coleg/atasare dosar existente raman.
- Teste: `AviMjpegTest` (mod), `PoliceRulesTest` (plugin).

## NU e implementat (onest)
- **Vizionare LIVE** — necesita streaming; nu exista in limita de 30 KB/mesaj.
- **Upload video catre server** — nu incape in canalul mod↔plugin; videoclipul ramane pe PC-ul ofiterului, serverul tine metadate + hash.
- Pagina MDT „Dovezi”, tile FAdmin pentru bodycam/catuse, audit administrativ, stergere/blocare manuala, permisiunile `flowcity.police.*` (se folosesc cele existente `flowcity.politie.officer`).
- Catuse: neschimbate fata de implementarea existenta (nu s-au adaugat cheie dedicata, transport in vehicul extins, limite/istoric).
- Audio de joc, tasta dedicata, stocare cu limita pe ofiter (`PoliceRules.storageFull` exista, nefolosit).

## Netestat in joc
Nimic din captura/HUD/raport nu a fost rulat in Minecraft/Arclight. Verificat doar: AVI-ul produs se decodeaza cu ffmpeg; testele unitare; compilare in CI.

## Cătușe funcționale + dovezi în MDT + FAdmin (etapa 2)

### Cătușe (server decide totul)
- Încătușare: la distanță mică, activitate cu durată (se anulează dacă te miști), dreptul `flowcity.police.handcuffs` (sau jobul police în tură). La încătușare ofițerul primește **cheia** (`cheie_catuse`, serial unic legat de acele cătușe).
- Escortare: Shift + click dreapta pe suspect (`flowcity.police.handcuffs.escort`), un singur suspect odată (`items.catuse.max-escort`). Se oprește la deconectarea ofițerului sau a suspectului, la eliberare, la urcarea în vehicul. Nu se păstrează peste restart (ofițerul o reia); cătușele DA se păstrează (fișier `items/cuffs.tsv`).
- Eliberare: cu dreptul `flowcity.police.handcuffs.release`, cu cheia potrivită, cu `catuse_rezerva` (cheie de rezervă, deschide orice) sau de admin (FAdmin / `/fcitem release`). Eliberarea automată după `auto-release-minutes`.
- Cel încătușat nu poate: folosi iteme, lovi, sparge/pune blocuri, arunca, deschide inventarul, intra singur în vehicule, coborî singur dintr-un vehicul în care a fost urcat, sprinta, da comenzi (în afara `allowed-commands`).
- Transport: cu cătușele în mână, click dreapta pe un vehicul real (mod `vehicle`) = suspectul urcă pe primul loc de **pasager** liber (niciodată șofer). Shift + click dreapta pe vehicul = îi coboară pe cei încătușați. Se face din mod (`cuff.seat` / `cuff.unseat`, reflexie pe `SeatTracker`); dacă API-ul modului lipsește, ofițerul primește motivul exact.
- Istoric: tabelele `fc_cuff_hist` (CUFF, RELEASE, ESCORT_*, SEAT, UNSEAT, LOGOUT, *_DENIED) și `fc_escort`.
- Config: `items.yml` → `items.catuse.{give-key,max-escort,staff-override,vehicle-types,vehicle-range}`.

### Permisiuni `flowcity.police.*`
Echivalente cu nodurile vechi (cine avea `flowcity.politie.officer` / `flowcity.mdt.admin` le are automat): `bodycam`, `bodycam.view`, `bodycam.manage`, `handcuffs`, `handcuffs.escort`, `handcuffs.release`, `evidence.view`, `admin` (FAdmin), `*`.

### MDT > Dovezi
Tab nou. Lista înregistrărilor (toate pentru `evidence.view`/`bodycam.view`, doar ale tale altfel), detalii (fișier, cadre, mărime, SHA-256), **Atașează la caz** (blochează înregistrarea: nu mai expiră, `locked=1`, `case_ref`). Fiecare vizualizare / atașare se scrie în `fc_evid_access`.

### FAdmin > Poliție
- BODYCAM: toate înregistrările, stocare pe ofițer, limită `bodycam.max-mb-per-officer` (implicit 200; cele mai vechi înregistrări NEblocate se marchează pentru ștergere), deblocare și ștergere manuală cu motiv obligatoriu.
- CĂTUȘE: cine e încătușat acum, eliberare administrativă cu motiv, istoric.
- Fiecare acțiune intră în jurnalul FAdmin (`BODYCAM_DELETE`, `BODYCAM_UNLOCK`, `CUFF_RELEASE`).

### Ce NU e făcut / netestat în joc
- Nimic nu a fost rulat pe Arclight: CI dovedește doar compilarea și testele unitare (reguli, permisiuni, persistență cătușe).
- Urcarea în vehicul depinde de API-ul real `SeatTracker` al modului `vehicle` 1.20.1 (prin reflexie, netestat); eventul `VehicleExitEvent` poate să nu fie emis de Arclight pentru toate entitățile Forge.
- Animația de deschis/închis ușa vehiculului: neacceptată de modul de vehicule.
- Video LIVE: neimplementat. Videoclipul rămâne pe calculatorul ofițerului (limita mesajelor client→server); serverul ține metadate + SHA-256, deci MDT nu poate reda video.
- UI cătușe: doar mesaje + bară de acțiune (fără ecran dedicat).
