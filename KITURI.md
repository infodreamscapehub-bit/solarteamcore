# FlowCity Kituri

Meniu de kituri (`/kituri`) cu revendicare sigură, administrat din **FAdmin → Kituri**. Totul se decide pe server; clientul doar afișează și trimite „claim kit X”.

## Ce face
- **Categorii:** GENERAL, DEPARTAMENT, SPECIAL (+ fila DEPOZIT când ai kituri așteptând).
- **Revendicare:** client → server verifică UUID (din conexiune), permisiune, job/nivel, grad MDT, UUID autorizat, ID FlowCity, cooldown, kit deja revendicat, itemele în registre, loc în inventar → acordă atomic (toate stivele sau nimic) → salvează → notificare FlowCity.
- **Inventar plin:** implicit kitul merge în **depozitul de revendicare** (îl ridici din meniu când ai loc; banii se plătesc o singură dată, la revendicare). Setare globală `full-inventory: store|deny` în `kits.yml`, suprascrisă per kit din FAdmin. Cu `deny` revendicarea e refuzată și cooldown-ul NU se consumă.
- **Anti-duplicare:** ID de operațiune unic pe cerere (replay ignorat), pauză între click-uri (`min-gap-ms`), un singur claim în lucru per jucător, revendicarea se scrie pe disc ca `PENDING` ÎNAINTE de livrare (scriere atomică: fișier temporar + mutare). După o cădere de server, un `PENDING` rămâne consumat (cooldown activ, avertisment în log) până îl resetează un admin — mai bine un kit pierdut decât unul dublat.
- **Cooldown:** o singură dată / la N ore / zilnic la ora X / săptămânal în ziua Y la ora X (fusul `timezone` din `kits.yml`). Ceasul e al serverului; se păstrează după restart.
- **Previzualizare** cu iconițele reale ale itemelor; animație la revendicare (CLAIM ENABLED → iconiță cu aură → itemele apar pe rând → CONFIRMED); efect special la kiturile rare/epice/legendare.

## FAdmin → Kituri (permisiunea `flowcity.kit.admin`)
Creare / editare / ștergere, descriere, iconiță, categorie, raritate, cooldown, permisiune, joburi, nivel job, grade MDT, UUID-uri autorizate, bani, activare/dezactivare, politica de inventar plin, itemele (căutare în **registrul real**: item, armă / muniție / atașament TaCZ, rucsac), cantități, previzualizare live, resetare cooldown a unui jucător (**motiv obligatoriu**), istoric (revendicări, depozit, resetări). La salvare serverul verifică fiecare id în registre: un id inexistent nu se poate salva.

## Permisiuni (LuckPerms)
| Permisiune | Ce deschide |
|---|---|
| `flowcity.kit.use` | meniul (implicit toți) |
| `flowcity.kit.admin` | FAdmin → Kituri |
| `flowcity.kit.community` / `discord` / `event` / `premium` | kiturile GENERAL cu același nume |
| `flowcity.kit.ems` / `ems.advanced` / `ems.command` | kiturile EMS |
| `flowcity.kit.fire` / `fire.firefighter` / `fire.senior` / `fire.chief` | kiturile Pompieri |
| `flowcity.kit.mechanic`, `flowcity.kit.cnn` | Mecanic, CNN |
| `flowcity.kit.veteran` / `eventreward` / `season` / `founder` | kiturile SPECIAL |

Poliția se decide după **gradul MDT** (Recrut = 1, Ofițer = 2–3, Supervizor = 4–5, Comandă = 6); jucătorul trebuie să fie ofițer înregistrat în MDT. Electrician / Fermier / Taxi după **jobul FlowCity Jobs** curent. „Cetățean Nou” cere ID FlowCity. „Fondator” vine **dezactivat**: adaugă UUID-urile autorizate în FAdmin și activează-l.

## Iteme
Toate id-urile din kiturile implicite sunt reale: vanilla, `flowcity:*` din registrul modului și TaCZ din gunpack-ul jar-ului 1.1.8 (`tacz:glock_17`, `tacz:hk_mp5a5`, `tacz:m4a1`, muniția `tacz:9mm` / `tacz:556x45`, atașamentul `tacz:laser_peq15`). Armele se construiesc cu API-ul TaCZ (încărcător plin după datele armei).
- **Rucsac:** `Pachet Rucsac` folosește `@backpack.small`, rezolvat la rulare din registru (un item dintr-un mod cu „backpack” în namespace). **Useful Backpacks nu e pe serverul tău**, așa că acel kit apare „indisponibil” și nu se poate revendica — nu se inventează id-uri.
- Itemele FlowCity cu serial unic (cătușe, radio, bodycam, defibrilator…) NU sunt în kituri: au nevoie de framework-ul de iteme; kiturile folosesc uneltele simple `el_*`, `me_*`, `fe_*`, `tx_*`, `vesta_reflect`, `lanterna`. Dacă FJobs le recunoaște ca unelte valide fără serial e netestat.

## Fișiere
`plugins/FlowCityBridge/kits.yml` (setări), `kits/kits-defs.json` (kiturile, create la prima pornire și apoi editate din FAdmin), `kits/kits-data.json` (revendicări, cooldown-uri, depozit, istoric, ID-uri de operațiune).

## Netestat în joc
CI a verificat doar compilarea și testele unitare (cooldown, acces, depozit, duplicate, restart, reset admin, kituri implicite). **Nu sunt testate în joc:** interfața și animațiile, livrarea armelor/muniției TaCZ, kiturile de poliție/EMS/pompieri/meserii, depozitul cu inventar plin, reconectare/restart, mai mulți jucători simultan. Testează întâi `starter`, `daily`, `police_officer` cu un cont de test.
