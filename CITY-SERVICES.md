# Servicii Primărie, Permise și Licențe (FlowCity)

Config: `plugins/FlowCityBridge/cityservices.yml` (+ GUI FAdmin > **Permise**). Date: `cityservices-data.yml`. Comandă: `/servicii open <jucător>` | `/servicii reload`.

## Flux
cerere → taxă (atomică) → test teoretic / examen practic → aprobare (automată sau funcționar) → eliberare. Fiecare document are ID unic legat de UUID-ul jucătorului.
Stări: ACTIV / EXPIRĂ CURÂND / EXPIRAT / SUSPENDAT / REVOCAT / ÎN AȘTEPTARE. Reînnoire (în fereastra de reînnoire), duplicat, înlocuire, istoric, notificări înainte de expirare (o dată pe nivel, prin `NotifyApi`).

## Reguli server
- Taxa se retrage prin `PayModule` (economia existentă, cash/card). Cererea se înregistrează ÎNAINTE de taxă; dacă taxa eșuează, cererea e anulată (nu se taxează fără cerere).
- Testul teoretic: răspunsurile corecte stau doar pe server, opțiunile sunt amestecate, limită de timp.
- Examenul practic: trasee cu checkpoint-uri în ordine și termen (`routes:` în yml). Fără traseu, nota o dă un instructor din FAdmin.
- Permisul de port-armă este strict un proces administrativ RP (nu eliberează arme).
- `PermitsModule.has()` ține cont de valabilitate (expirat/suspendat/revocat = fără acces), deci magazinele și restul sistemelor sunt validate pe server.
- Verificare MDT / poliție: server-side, cu rate limit și jurnal; clientul nu poate falsifica un document.
- Suspendare/revocare/respingere cer motiv; totul intră în jurnal (audit).

## Client
Terminal Servicii (SERVICII / CERERILE MELE), examen, **FLOWCITY WALLET** (aplicația „Documente”, design propriu pe tip de document), „Documente” în MDT, FAdmin > Permise (CERERI / DOCUMENTE / TAXE / VERIFICARE / JURNAL). FLOWCITY PAY doar deschide Wallet-ul prin `CityClient.openWallet()`.

## Permisiuni
`flowcity.cityservices.admin` (op) sau lista `approvers` per tip în yml.

## Limite cunoscute
Traseele practice sunt goale implicit; Wallet e preinstalat doar pentru jucători noi; articolele de permis din `shop.yml` ocolesc Servicii; nimic nu e testat în joc (CI dovedește doar compilarea și testele unitare).
