# Conținutul meniului FlowCity (fără recompilare)

`menu-content.json` este citit de client de la
`https://raw.githubusercontent.com/infodreamscapehub-bit/solarteamcore/main/content/menu-content.json`
(adresa se poate schimba din `config/flowcity-menu.json` → `contentUrl`). Editezi fișierul, faci commit, iar jucătorii văd
schimbarea la următoarea deschidere a meniului (sau cu REFRESH din Settings). Ordinea surselor: `config/flowcity/menu/content.json`
(local) → internet (cache local) → copia inclusă în mod.

Câmpuri: `news[]` (id, category = UPDATE/FEATURE/ANNOUNCEMENT/EVENT/MAINTENANCE/IMPORTANT, title, text, date `YYYY-MM-DD`,
image `https://…` opțional, url opțional, pinned), `events[]`, `changelog[]` (version, date, title, added/improved/fixed/removed),
`social[]` (name, url), `serverVersion`, `lastUpdate`. Intrările cu `[EXEMPLU]` sunt exemple de înlocuit.
