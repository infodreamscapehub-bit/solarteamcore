# Battle Pass FlowCity (sezoane, Premium, misiuni)

Server: `plugin/.../battlepass/`, config in `battlepass.yml`, `battlepass-seasons.yml`, `battlepass-rewards.yml`, `battlepass-missions.yml`.
Client: `mod116/.../battlepass/` (portat in `mod/` cu `tools/port116to120.py`). Protocol JSON identic pe 1.16.5 si 1.20.1.
Progresul e salvat pe **UUID** si sezon in `battlepass-data.yml`; tot ce acorda recompense ruleaza **pe server**.

## Ce vede jucatorul (tasta B sau steaua din stanga)
- **Steaua** din stanga: pozitie/marime din editorul de HUD (id `battlepass`), insigna cu numarul de recompense de luat.
- **Antet**: arta procedurala a sezonului (6 teme desenate in cod: aurora, ember, ocean, neon, forest, royal), nume, zile ramase, nivel, XP.
- **Recompense**: doua trasee orizontale (FREE / PREMIUM), derulare lina (mouse, sageti, butoane), 5 stari vizuale
  (blocat, in curs, completat, de colectat, colectat) + "premium blocat"; nivelurile speciale sunt marcate. Click pe o celula = previzualizare
  (raritate, descriere, stare, buton de colectare). **Colecteaza tot** ia doar ce e deblocat, o singura data.
- **Colectie**: toate recompensele, cautare + filtre (Free/Premium/de colectat/colectate/blocate) + filtru de raritate.
- **Misiuni**: zilnice / saptamanale / roleplay (job-uri). Progresul vine doar din activitati reale de pe server
  (joburi, condus, combustibil, cumparaturi, telefon, ore online, evenimente), cu anti-farming (pauza + plafon zilnic).
- **Premium**: avantaje, pret, cumparare cu confirmare. Plata se face **pe server** din numerarul jucatorului (economia FlowCity),
  se logheaza tranzactia (`BP_PREMIUM`) si achizitia ramane salvata; cumpararea a doua oara e refuzata.
- **Sezoane**: sezonul curent + arhiva (nivelul atins, Premium, recompense colectate in fiecare sezon vechi).
- **Level Up**: cinematica (raze, unda, medalion) si la nivelurile **speciale** (implicit 10/25/50, configurabile) una mai lunga.
  Se vede si cand meniul nu e deschis.
- **Notificari** (sistemul `NotifyApi`, categorii `BP_*`): XP, nivel nou, recompensa disponibila (o singura data pe nivel atins, persistent),
  recompensa colectata, premium activat, sezon nou publicat.

## Raritati
`COMMON, UNCOMMON, RARE, EPIC, LEGENDARY, MYTHIC, EXCLUSIVE`. Se seteaza per recompensa (`rarity:` in `battlepass-rewards.yml` sau din editor).
Daca lipseste, se deduce: `rare: true` = RARE; item FlowCity / comanda / badge = EPIC; suma mare = RARE/UNCOMMON.
RARE si peste dau animatia speciala la colectare. Pictograma: modelul real al itemului vanilla (`type: item`), altfel desen procedural.

## Sezoane (FAdmin > Battle Pass)
- Stare: `DRAFT` (invizibil jucatorilor, nimic de colectat; staff il previzualizeaza), `PUBLISHED`, `ARCHIVED`.
- **Sezon nou**: cel vechi intra in arhiva (`history.*`), progresul lui ramane sub id-ul lui, cel nou porneste ca DRAFT.
  La publicare toti jucatorii online primesc notificare.
- Tema artei, niveluri speciale, lista de avantaje Premium: tab **PUBLICARE**.
- **Previzualizare**: staff-ul vede interfata la un nivel simulat (Free/Premium); nu se salveaza si nu se poate colecta nimic.
- **Jurnal de audit**: ultimele 200 de actiuni (sezon, recompense, XP, Premium) cu admin, valoare veche/noua; merg si in jurnalul FAdmin.
- Editorul gestioneaza si: niveluri/XP, recompense Free/Premium (tip, raritate, eticheta), misiuni, progresul jucatorilor (XP, Premium, corectii cu motiv).

## Reguli (testate in `BattlepassRulesTest`)
Nivel din XP, starile unui nivel, "colecteaza tot" fara dubluri, resetari zilnice/saptamanale, anti-farming, raritati, status de sezon,
nivele speciale, notificare fara repetare. Recompensa se marcheaza ca luata **inainte** de acordare (click dublu / pachet repetat nu dubleaza).

## Limitari
- Fara blur real al fundalului (1.16.5 nu are shader de blur in GUI fara risc); sticla e facuta din straturi translucide si gradiente.
- Nu s-a testat in joc: CI dovedeste doar compilarea + testele de reguli + smoke test de server.
