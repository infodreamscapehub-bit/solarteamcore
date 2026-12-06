# FlowCity Winter

Server: `plugin/.../bridge/winter/` (config `winter.yml`, date in `eadmin.db`). Client: `mod/.../winter/`.

- **Ninsoare:** serverul trimite flag-ul (`snow.mode`: auto = dec-feb / on / off); clientul deseneaza particule langa jucator, mai putine daca setarea de particule e redusa.
- **Frig:** "caldura" 0-100 pe jucator. Scade cand e frig (ninsoare pornita sau biom rece), afara, fara foc in apropiere si fara ceai cald; piesele de armura din `cold.warm-armor` (implicit piele si netherite) o incetinesc. Sub 20 esti incetinit (Slowness), la 0 pierzi viata pana la 2 inimi. Indicator in colt.
- **Calendar de advent:** 24 de usi, 1-24 decembrie (fusul din config), deschise o singura data, salvate in DB; recompensa = bani + comenzi din `advent.days`. `/iarna` (alias `/winter`, `/advent`) deschide ecranul.
- **Itemi si decor:** `ceai_cald` (3 min fara frig; foloseste efectul Fire Resistance), `cadou_iarna` (loot table `data/flowcitycore/loot_tables/gifts/winter.json`), `brad_craciun` si `om_de_zapada` (blocuri 3D).
- **Admin:** permisiunea `flowcity.winter.admin`; din ecranul calendarului: mod ninsoare si frig pornit/oprit. `/iarna snow on|off|auto`, `/iarna reload`.

Neverificat in joc. Ceaiul da si imunitate la foc cat dureaza efectul (limitare a folosirii efectului vanilla).
