# Magazine premium (FlowCity)

Config: `plugins/FlowCityBridge/stores.yml`. Date: `stores-data.yml` (stoc, prețuri, casă, personal, facturi, jurnal). Comandă: `/magazin open <jucător> <id>` (pentru NPC/comand block) | `/magazin reload`.
Punct fizic: `points:` (world,x,y,z) per magazin – click dreapta pe bloc deschide magazinul. Deschiderea cere să rămâi la mai puțin de `settings.radius` blocuri.

## Tipuri
market (grilă), haine (lookbook + previzualizare 2D pe manechin, nu probă 3D), electronice, bricolaj, agro, piese auto (livrare prin `fcitem give`), sport, armurărie legală (cere `port_arma` valabil, verificat pe server la deschidere ȘI la plată).

## Cumpărare
Catalog, categorii, căutare, coș, total, chitanță numerotată. Plata trece prin `PayModule` (economia existentă; cash/card).

## Stoc (concurent-safe)
Rezervare totul-sau-nimic înainte de plată → confirmare o singură dată după plată → eliberare o singură dată la eșec/expirare (`hold-seconds`). Nu există stoc negativ sau duplicare. Istoric cu prețuri de achiziție/vânzare. Stoc `-1` = nelimitat.

## Afacere
Roluri OWNER / MANAGER / EMPLOYEE, salarii (plătite periodic doar din ce există în casă, restul rămâne „restant”), încasări retrase de proprietar, facturi `STORE-00001`. Reaprovizionarea se plătește din casă.

## FAdmin > Magazine
Store / Product / Stock / Business / Employees / Transactions + jurnal. Permisiune: op sau `flowcity.stores.admin`.

## Limite cunoscute
Fără spawn de NPC (doar comandă sau bloc); previzualizarea hainelor e 2D; nimic nu e testat în joc.
