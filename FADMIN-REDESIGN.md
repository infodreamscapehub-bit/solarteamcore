# FAdmin — redesign (etapa 1: cadru + navigație)

Nimic din acest document nu a fost testat în joc; CI dovedește doar compilarea și testele unitare de layout.

## Ce e nou (etapa 1)
- Header complet: logo, „FADMIN CONTROL CENTER”, status server (online/max · TPS, din date reale), căutare globală, clopoțel cu contor de necitite, avatar + nume + rang, închide.
- Sidebar cu cele 9 categorii din spec (OVERVIEW, PLAYER MANAGEMENT, MODERATION, STAFF, ECONOMY, ROLEPLAY SYSTEMS, VEHICLE MANAGEMENT, COMMUNITY, SYSTEM), restrângere animată la iconițe cu tooltip. Se afișează doar modulele permise nivelului de staff.
- Bară de status jos (versiune plugin, uptime, RAM).
- Centru de notificări: alertele reale din dashboard (TPS, RAM, rapoarte, flag-uri), „Citite”.
- Tranziții de pagină (fade), dashboard reîmprospătat în fundal la 20 s.
- Fereastră mai mare (720×450).

## Mapare pagini existente → categorii
| Categorie | Pagini |
|---|---|
| OVERVIEW | Dashboard, Căutare globală |
| PLAYER MANAGEMENT | Jucători |
| MODERATION | Moderare, Rapoarte |
| STAFF | Staff, Permisiuni |
| ECONOMY | Economie, PayDay, FLOWCITY BANK, Joburi |
| ROLEPLAY SYSTEMS | Sisteme RP, Permise, Magazine, Poliție (1.20.1) |
| VEHICLE MANAGEMENT | Vehicule, Dealership |
| COMMUNITY | Live Announcements, Battle Pass, Notificări, Kituri |
| SYSTEM | Server, Loguri, Editor |

Securitatea rămâne pe server: fiecare acțiune e re-verificată și logată (neschimbat).

## Etapa 2–3 (ce s-a adăugat)

- Tabel jucători: coloană „VĂZUT” (last_seen real din DB), sortare pe server (NUME / JUCAT / VĂZUT, listă albă în SQL), paginare existentă.
- Căutare globală: pe lângă jucător/ID/UUID/placă/ID vehicul/tranzacție, acum și **caz** (ID sancțiune) și **raport** (ID), doar cu permisiunea PLAYERS.
- Centrul de notificări: stare „citit” persistentă pe client (`config/flowcity-fadmin-notif.txt`), filtru Toate/Importante (prioritate HIGH/CRITICAL).
- Moderare: ID de caz (#id) afișat pe tab-urile ban/mute/warn.

## Indisponibil / parțial (și de ce)

- Avatar/skin pentru jucători offline: nu există sursă de skin pe server → nu se afișează.
- Stare API/Discord pe dashboard: nu există semnal real în plugin → omise.
- Grafice (online în timp etc.): nu există serii istorice stocate → neimplementate.
- Panou „sancțiuni recente” pe dashboard: neadăugat (există doar contoare ban/mute și lista de acțiuni staff).
- Notificări: istoric doar pe ultimele 24 h (din flag-uri + alerte calculate); nu există tabel de istoric persistent pe server.
- Tab-uri profil jucător: doar cele deja existente; nu s-au adăugat altele fără date.
- Transfer / impound vehicul: doar confiscare / eliberare / ștergere existente; transfer propriu-zis nu există ca mecanism.
- Căutare după ID FLOWCITY în economie: folosește ID RP existent; nu există un „ID FLOWCITY” separat.
- Restilizarea ecranelor vechi: parțială, doar cadrul din etapa 1.
- Nimic din etapele 2–3 nu a fost testat în joc.
