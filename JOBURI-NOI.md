# Joburi: Electrician (texturi), Taxi (offroader), Vacar

Netestat in joc. Build prin CI.

## Electrician
- Texturile tale sunt in `assets/flowcitycore/textures/gui/elec/` (`panel.png` = varianta intunecata a panel.png ca rama a casetelor din panou, `cabluri.png` = iconita din antet, `cable.png` = salvat, nefolosit inca).
- Culorile cablurilor din mini-jocuri vin din cabluri.png (rosu, albastru, verde, galben).

## Taxi
- `fjobs.yml` > taxi: `job-car: true`, `job-car-entity: vehicle:off_roader`, `job-car-color`.
- La start tura apare un offroader galben langa tine (comanda `td.spawn` cu `noreturn`), dispare la final/iesire; cursele se accepta doar din el.
- `job-car: false` revine la comportamentul vechi (conduci orice vehicul Vehicle Mod).

## Vacar (`dairy`)
- Setezi din GUI: puncte `buyer` (NPC cumparator, obligatoriu) si `pasture` (optional).
- Click dreapta pe vaca (galeata goala in inventar) -> interfata de muls -> galeata cu lapte (item cu eticheta) -> click dreapta pe NPC pentru vanzare (primesti galetile goale inapoi).
- Validare pe server: token, timp minim per apasare, distanta fata de vaca, cooldown per vaca. Parametri in `fjobs.yml` > dairy.
