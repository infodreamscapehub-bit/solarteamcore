# Statii radio personale FlowCity

**Server (FlowCityBridge, modul `radio`)** — logica in `radio/Stations.java` (fara Bukkit, 23 teste in `StationsTest`), reteaua/persistenta in `RadioStationsModule`, config in `radio.yml`, date in `radio-stations.json`.
**Client (mod116 + mod, pachet `radio`)** — `RadioScreen` (tasta `;` sau click dreapta pe radio), `RadioHud` (element mutabil "radio" in editorul de HUD).

## Cum merge
- Doar jucatorii cu un radio valid (item `radio` cu serial) creeaza/se conecteaza. Radio OFF = nu transmite si nu aude.
- Tipuri: PUBLIC, PRIVATE (doar pe invitatie), PASSWORD, GROUP (ca PRIVATE, pentru grupuri), DEPARTMENT (doar oficiale, din `radio.yml`).
- Roluri: OWNER, CO-OWNER, MEMBER. Owner: transfer, inchidere, promovare. Owner offline > grace → ownership trece automat la un CO-OWNER/membru, altfel statia se inchide.
- Parole: PBKDF2-HMAC-SHA256 + sare; blocare dupa 5 greseli / 5 min. Limite: statii/jucator, cooldown creare, cooldown/TTL invitatii (toate in `radio.yml`).
- Frecventele oficiale (Politie, EMS, Mecanici, Taxi, Public, Staff) sunt rezervate; acces din permisiunile/joburile canalului din `items.yml` sau `flowcity.radio.official.<cheie>` / `flowcity.radio.official.*`.
- Comanda `/statie` (aliasuri `/statii`, `/station`) deschide ecranul interactiv de stații (liste, CREEAZĂ RADIO, invitații, stația curentă). Serverul verifică să ai un radio valid la tine; fără radio primești un mesaj. Fără modul pe client rămâne radioul text (`/radio <mesaj>`). Nu există subcomenzi: totul se face din ecran.
- Admin: permisiunea `flowcity.radio.admin` → tab "Admin" (lista statii, inchidere fortata, limita statii/jucator); `/radiostatii reload`.

## Voce (Plasmo Voice) si ce NU e voce
- Addon propriu `FlowRadioAddon` (Plasmo Voice 2.1.9): linie `flowcity_radio` + activare push-to-talk "FlowCity Radio" (tasta se leaga in setarile Plasmo Voice). Audio primit de server e retransmis printr-o sursa broadcast doar catre cei acordati pe aceeasi statie.
- Fara Plasmo Voice pe server: totul merge cu **radio text** (`/radio <mesaj>` pe statia activa). Statusul apare in ecran si in `/radiostatii`.
- **Neverificat in joc:** incarcarea addonului pe Arclight/Mohist (Plasmo Voice ca mod Forge vs plugin), ecoul vorbitorului (primeste propria voce?), indicatorul "cine vorbeste".

## Statia purtata pe corp (vizibila pentru ceilalti)
- Cine are un radio valid (item `radio` cu serial) il poarta prins la piept (stanga). Il vad toti jucatorii care au modul, la persoana a 3-a; in prima persoana nu se deseneaza (item-ul din mana ramane cel normal). Modelul e original, desenat din cuburi in `radio/StationBody` (nu exista fisier de model; doar `textures/radio/white.png`, 4x4 alb, tintit prin culoarea varfurilor).
- Ecran albastru aprins doar cu radioul PORNIT; LED verde = pornit, LED rosu intermitent = transmite; antena si butonul portocaliu laterale sunt doar decor.
- **Vorbeste pe statie** (Plasmo Voice activeaza `talking` pe server): radioul se ridica langa gura (animatie ~0,2 s, cap + corp usor rotite spre privire), ecranul devine mai luminos, iar deasupra capului apar 3 bare animate "vorbeste". Cand tace, revine la piept. Nu se animeaza bratul jucatorului, doar obiectul. Nu se deseneaza cand jucatorul e spectator/invizibil/doarme/inoata/zboara cu elytra/e in vehicul.
- **Sursa adevarului = serverul.** `RadioStationsModule` trimite actiunea `carry` (lista `{u, f}`, bit 1 = poarta radio valid, 2 = pornit, 4 = vorbeste) la toti cei cu modul, DOAR cand se schimba ceva (verificare la 2 s + la fiecare schimbare de vorbire) si la `ready`. Clientul nu poate afirma ca poarta un radio; fara intrare in lista nu se deseneaza nimic.
- Config in `radio.yml`, sectiunea `carry`: `enabled` (oprire completa), `render-on-body`, `talk-indicator`, `render-distance` (8..128, implicit 48).

## Interactiune
- **Click dreapta cu radioul** (item `radio`): deschide panoul de statii din dreapta (comportament existent, neschimbat); `SHIFT + click dreapta`: schimba canalul. Tasta `;` deschide acelasi ecran.
- **Schimbare rapida de statie:** `]` = urmatoarea, `[` = anterioara (taste in categoria FlowCity), sau `SHIFT + rotita`. Merge doar cu radioul pornit si fara ecran deschis; fara SHIFT rotita muta hotbar-ul normal. Ciclul parcurge statiile unde esti membru + cele oficiale la care ai acces (ordonat dupa id, circular) — `Stations.cycleTarget` (testat in `StationsTest`). Serverul valideaza (radio valid + pornit, statia exista, ai drept) si limiteaza la o schimbare / 250 ms; clientul doar cere, nu alege statia singur. Click scurt la schimbare.
- **PTT:** ramane tasta de activare Plasmo Voice "FlowCity Radio" (setari Plasmo). Nu exista o tasta PTT FlowCity separata, fiindca vocea o controleaza Plasmo, nu modul nostru.
- **HUD:** cat timp transmiti apare deasupra panoului radio o pastila rosie pulsanta "TRANSMIȚI" (se muta odata cu elementul "radio" din editorul de HUD).

## Aparatul (interfata walkie-talkie)
- `;`, click dreapta cu radioul si `/statie` deschid **aparatul** (`radio/RadioDeviceScreen`, desenat procedural cu `Gfx`, fara PNG), lipit in dreapta; editorul de HUD si scalarea raman cele normale. Vechiul panou (creare/administrare, invitatii, istoric, Admin) ramane si se deschide din butonul **STAȚII**.
- **Ecran LCD:** ON/OFF, TX/RX, bare de semnal, frecventa mare (sau ce tastezi), numele statiei, `CH 03/12` (aceeasi ordine ca la ciclu), cine vorbeste, nr. in canal, mesajul serverului ("CANAL 12 — Poliție", "ACCES INTERZIS").
- **Tastatura cu click** 0-9, `*` = punct zecimal, `#` = conecteaza pe frecventa tastata (`joinfreq`); merge si de la tastatura fizica (cifre, `.`, Backspace, Enter, ESC). ȘTERGE = backspace.
- **Butoane:** PORNIT/OPRIT (`power`), CH-/CH+ (`cycle`), VOL-/VOL+ (si rotita / click pe buton), LISTĂ (tab-uri FAV / ALE MELE / OFICIALE / PUBLICE, rotita pentru derulare, lacat la statii cu parola/private, ★ favorite), SCAN, MSG, ÎNCHIDE.
- **Parola:** daca statia cere parola, serverul raspunde "Parolă necesară." (actiunea `needsPassword`, nu consuma incercari) si LCD-ul cere PAROLĂ mascata; `#`/Enter trimite `join`/`joinfreq` cu parola. Private fara invitatie: "ACCES INTERZIS".
- **MSG:** trimite text pe statia activa prin actiunea server `say` (aceeasi cale ca `/radio <mesaj>`, validata: radio valid, pornit, statie activa).
- Toate actiunile sunt cereri catre server (serie, drept, statie existenta se valideaza acolo); LCD-ul arata doar starea primita.
- **Limite oneste:** PTT ramane tasta Plasmo Voice (modul nu o poate apasa); LED-ul/TX arata ce zice serverul. Volumul din aparat (0..10) regleaza doar sunetele UI/beep-urile, nu vocea (volumul vocii e al Plasmo). Barele de semnal = starea legaturii (voce activa 4, doar text 2, fara statie 0), nu distanta. SCAN parcurge statiile tale (ciclul serverului, ~1,5 s) si se opreste la activitate sau la orice click. Favoritele si volumul se salveaza local in `config/flowcity_radio.properties`.

## Neverificat in joc
Pozitia/orientarea radioului pe corp si pe cap, animatia la gura (viteza, intersectia cu modelul jucatorului, sneak), vizibilitatea pentru alti jucatori, bara animata deasupra capului, scroll-ul cu SHIFT pe 1.20.1 (`MouseScrollingEvent`), PTT cu Plasmo Voice pe Arclight, performanta cu multi jucatori (limita 40 desenati). Aparatul: aspectul si pozitionarea elementelor, click-urile pe butoane/taste, scan, fluxul de parola, lista/favorite, focusul de tastatura pe 1.20.1, rotita pe volum.
