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
Creare / editare / ștergere, descriere, iconiță, categorie, raritate, cooldown, permisiune, joburi, nivel job, grade MDT, UUID-uri autorizate, bani, activare/dezactivare, politica de inventar plin, itemele (căutare în **registrul real**: item, armă / muniție / atașament TaCZ, rucsac, echipament FlowCity cu serial), cantități, previzualizare live, resetare cooldown a unui jucător (**motiv obligatoriu**), istoric (revendicări, depozit, resetări). La salvare serverul verifică fiecare id în registre: un id inexistent nu se poate salva.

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
- **Iteme FlowCity cu serial (tip „FLOWCITY” în editor / `FCITEM` în date):** stația radio (`radio`), cătușele (`catuse`), bodycam (`bodycam`) și orice alt echipament din framework-ul de iteme (geantă medicală, defibrilator, scannere…; nu probele și fotografiile). La revendicare itemul se emite **exact ca la `/fcitem give`**: serial unic nou înregistrat în `items/serials.tsv`, eticheta FlowCity pe item, jurnal `ISSUE` (cu numele kitului). Poți adăuga astfel de rânduri din FAdmin → Kituri → „+ ADAUGĂ” → fila **FLOWCITY** (apare doar ce poate emite serverul; iconița e itemul real al modului).
  - **Atomic:** itemele cu serial se emit și se pun în inventar PRIMELE; dacă lipsește loc sau emiterea eșuează, tot ce s-a emis e scos din inventar și serialele sunt șterse (nu rămâne serial consumat/revocat și nici item orfan). Dacă restul kitului (iteme/arme) eșuează după aceea, la fel se anulează și acestea. Cooldown-ul se consumă doar la livrare reușită (la inventar plin merge în depozit: acolo stau doar rândurile, serialele se emit abia la ridicare).
  - **Fără dubluri:** dacă jucătorul poartă deja în inventar un item valid de același fel (serial neinvalidat), rândul se sare („deja ai: …”) — un kit zilnic de poliție nu-i dă o nouă stație la fiecare revendicare. Un item pierdut sau revocat se primește din nou la următorul claim.
  - **Kituri implicite:** Poliție Recrut = stație + bodycam; Ofițer / Supervizor / Comandă = stație + cătușe + bodycam; EMS, Pompieri (toate gradele), Mecanic, Taxi, CNN = stație. Instalările existente primesc aceste rânduri o singură dată, la prima pornire cu această versiune (marcaj `kits/.fc-items-migrated`), doar la kiturile implicite care nu au încă niciun item FlowCity; nu se șterge nimic din ce ai editat.
  - **Ca să funcționeze după primire** (regulile itemelor din `items.yml`, neschimbate): **cătușele** cer permisiunea `flowcity.politie.officer` SAU jobul FJobs `police` activ în tură; **bodycam** cere `flowcity.politie.officer` / `flowcity.ems.officer` SAU jobul `police` / `doctor`; **stația** o poate ține oricine, dar canalele cer: `politie` (`flowcity.politie.officer` sau job `police`), `ems` (`flowcity.ems.officer` sau `doctor`), `mecanici` (job `mechanic`), `taxi` (job `taxi`); canalul `public` e liber. Gradul MDT din kit NU acordă permisiunile de mai sus: un ofițer cu grad MDT dar fără permisiune/job primește cătușele, dar nu le poate folosi.
  - Uneltele simple `el_*`, `me_*`, `fe_*`, `tx_*`, `vesta_reflect`, `lanterna` rămân iteme obișnuite ale modului. Dacă FJobs le recunoaște ca unelte valide fără serial e netestat.

## Fișiere
`plugins/FlowCityBridge/kits.yml` (setări), `kits/kits-defs.json` (kiturile, create la prima pornire și apoi editate din FAdmin), `kits/kits-data.json` (revendicări, cooldown-uri, depozit, istoric, ID-uri de operațiune).

## Netestat în joc
CI a verificat doar compilarea și testele unitare (cooldown, acces, depozit, duplicate, restart, reset admin, kituri implicite, emitere cu serial: unicitate, rollback, inventar plin, fără dubluri, persistență). **Nu sunt testate în joc:** interfața și animațiile, livrarea armelor/muniției TaCZ, kiturile de poliție/EMS/pompieri/meserii, emiterea efectivă a stației/cătușelor/bodycam la claim (funcționarea lor după primire e doar citită din cod: `RadioHandler`, `CuffsHandler`, `BodycamHandler`), tab-ul FLOWCITY din editor, migrarea kiturilor existente, depozitul cu inventar plin, reconectare/restart, mai mulți jucători simultan. Testează întâi `starter`, `daily`, `police_officer` cu un cont de test.
