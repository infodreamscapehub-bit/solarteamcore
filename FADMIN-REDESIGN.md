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
