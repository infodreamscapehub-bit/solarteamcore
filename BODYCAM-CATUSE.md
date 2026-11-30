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
