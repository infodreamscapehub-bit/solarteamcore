# Harta FlowCity (portată din modul EGK „emaps”)

Înlocuiește vechiul GPS FlowCity (pachetul `gps` din mod și modulul `gps` din plugin au fost scoase).
Cod: `mod/src/main/java/ro/solarstudios/flowcity/maps` (decompilat din `emaps.jar`, nume SRG traduse în nume oficiale,
legat de FlowCityCore). Pornire: `EMaps.init` din `FlowCity`.

- **Tasta M**: harta mare (puncte, căutare, GPS, editor de zone pentru admini, teleport pentru admini).
- **Minimapa**: pe HUD, setări salvate în `config/emaps-client.properties`.
- **GPS pe străzi**: blocurile `gps_path / gps_intersection / gps_oneway / gps_twoway` (aceleași id-uri ca înainte) legate
  cu `gps_wrench`. Rețeaua: `config/emaps-streets.json`; la prima pornire se importă automat vechiul `flowcity-gps.json`.
- **Puncte pe hartă**: `world/data/flowcity_maps/waypoints.json` (în EGK erau în baza SQL a egk-core).
- **Zone**: `world/data/emaps/zones/`.
- **Harta (imaginea)**: o încarcă un admin cu `/emaps upload` (clientul lui trimite chunk-urile explorate), apoi se
  sincronizează la toți. Acoperă zona X/Z -1024..1024.
- **Admin**: OP nivel 2 sau permisiunea `flowcity.maps.admin` (se acceptă și vechiul `emaps.admin`), citită prin LuckPerms pe Arclight.
- **Comenzi**: `/emaps add|delete|upload|debug-streets|tp`, `/gps set <jucător> <x> <z> [nume]`, `/gps clear <jucător>`
  (folosită de joburile din plugin).
- Telefonul, tableta, Spitalul și notificările deschid harta nouă (`MapsApi`).

Netestat în joc: tot ce ține de client (desen, minimapă, editor de zone, GPS pe străzi). Serverul pornește (smoke test CI).
