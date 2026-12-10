# Interacțiunea dintre jucători (tasta G)

Integrat în FlowCityCore (client) și FlowCityBridge (server), pe canalul de module existent (`interact`). Nu e un mod separat.

## Cum funcționează
- **Detecție (client):** un raycast din ochii jucătorului găsește cel mai apropiat jucător din cadru. Raza trece prin hitbox-uri, dar se oprește la primul bloc solid, deci nu detectează prin pereți. Țintă ținută ~6 tick-uri după ce o pierzi din cadru (fără palpait). Sub vizor apare discret numele, ID-ul, facțiunea/gradul și indicația `[G] Interacționează`.
- **Meniu (G):** panou glass întunecat, cu profilul țintei (față, nume, ID, job, facțiune, grad, online, stări, insigne de rol) și actiuni pe categorii. Aparițe animată, tranziții între meniu / introducere text / vizualizări, hover, iconițe desenate din forme.
- **Server:** TOT ce contează se decide în `InteractModule`: raza (`range` la deschidere, `act-range` la acțiune), linia de vedere, vizibilitate, starea ambilor (încătușat / la pământ nu pot iniția), rolul, pauzele și cererile cu confirmare. Clientul doar arată și cere.

## Actiuni
| Categorie | Acțiune | Cine o vede / ce cere |
|---|---|---|
| Social | Profil | oricine |
| Social | Vezi buletinul | oricine (ținta trebuie să accepte); polițiștii au „Verifică buletinul” direct |
| Social | Trimite mesaj, Salută, Cere ajutor, Raportează | oricine (pauze configurabile) |
| Social | Propune schimb | cere un obiect în mână; ținta acceptă și pune în mână ce dă la schimb; se face atomic |
| Social | Dă obiect | obiect în mână, cantitate aleasă; fără loc la țintă = nu se face nimic |
| Social | Invită în grup / Părăsește grupul | grup în memorie, mărime maximă configurabilă |
| Social | Urmărește | ținta acceptă; vezi o săgeată + distanța pe ecran (120 s) |
| Poliție | Verifică buletinul / permisul / port-arma | rol poliție (permisiune sau job în tură) |
| Poliție | Percheziționează | rol poliție; dacă ținta e încătușată se vede direct, altfel cere acord |
| Poliție | Încătușează/descătușează, Escortează | rol poliție + cătușele în mână; folosesc exact logica cătușelor existente |
| Medical | Apelează SMURD | oricine |
| Medical | Verifică starea, Începe intervenția, Transportă pacientul | rol EMS; intervenția cere geanta medicală sau defibrilatorul în mână |
| Staff | Date staff, Teleport, Adu jucătorul | orice nivel FAdmin / `flowcity.eadmin.tp` |

Rolurile vin din `plugins/FlowCityBridge/interact.yml` (permisiuni sau job în tură). **Fondator** = nivelul Owner din FAdmin sau `flowcity.interact.founder`. Un jucător cu `flowcity.interact.immune` (inclusiv cei cu `*`) nu poate fi încătușat sau perchezitionat.

## Extensibil
Orice modul de server poate adăuga o acțiune:
```java
InteractModule.register(new InteractModule.Act("id", "categorie", "Etichetă", "icon", "" /*sau text/amount*/, "hint", false,
    c -> c.has("police") ? "" : null,   // null = ascunsă, "" = activă, text = vizibilă dar blocată (motivul)
    c -> { /* c.actor, c.target, c.text, c.amount */ }));
InteractModule.category("categorie", "Etichetă");
```
Iconițele noi se adaugă în `InteractIcons` (client).

## Taste
G = deschide meniul, Y = acceptă cererea primită, U = refuză (se pot schimba din Controale > FlowCity). `/interact accept|deny` merge și fără mod.
**Notă:** G era „închide notificarea”; implicit acum e J (pentru cei cu setările deja salvate rămâne G și se bate cu interacțiunea, de schimbat din Controale).

## Netestat în joc
CI verifică doar compilarea. Neverificat: aspectul panoului (spațieri, scrollul, tooltip-ul), raycast-ul pe diverse hitbox-uri/vehicule, tranziția la schimbarea modului, cererile (accept/refuz/expirare), schimbul și darul (inventar plin, iteme cu serial), perchezitia, escortarea / transportul, săgeata de urmărire, `Verifică starea` pe un jucător la pământ, comportamentul pe Arclight.
Nu există încă: grup partajat vizibil pe HUD, chat de grup, confiscarea obiectelor la percheziție, animații de personaj.
