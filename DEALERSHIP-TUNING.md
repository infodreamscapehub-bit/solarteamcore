# FLOWCITY AUTO: dealership premium + Custom Garage (tuning)

Etapa 1 = dealership, etapa 2 = Custom Garage (tuning).

## Ce e (etapa 1: dealership)

- Plugin: `bridge/auto/*` (AutoModule, PurchaseFlow, Financing, TestDriveBook, UpgradeRules, AutoAdmin, AutoStore), config `auto.yml`.
- Mod (doar 1.20.1 vorbeste cu vehiculele): `cars/AutoServer`, `cars/VehicleApi` (reflexie pe modul `vehicle`, fara cod copiat), `auto/VehiclePreview` (randare 3D in GUI).
- Client: `auto/AutoClient`, `DealershipScreen`, `AutoAdminScreen` (1.16.5 + port 1.20.1; pe 1.16.5 nu exista vehicule reale, deci fara preview 3D).
- Deschidere: NPC-ul de dealer (`dealer open <jucator>`) foloseste automat dealerul premium daca modul de vehicule raspunde; altfel cade pe dealerul clasic.
- FAdmin > Dealership (permisiune `flowcity.auto.admin` sau OP): catalog (pret, stoc, activ/oprit, scoate), showroom-uri (activ, stoc, punct start/retur test drive din pozitia ta), contracte (stergere datorie), achizitii, test drive-uri, audit.

## Cum functioneaza

- Catalogul vine din vehiculele REALE raportate de mod (nu se afiseaza un vehicul care nu exista pe server) + preturile din `hype.yml`/`auto.yml`/FAdmin.
- Configurator: vopsea, motor (treptele reale ale modului), tipuri de roti. Apare doar ce suporta vehiculul respectiv. Pretul optiunilor e in `auto.yml`.
- Oferta (pret, optiuni, taxa, inmatriculare) e recalculata de SERVER la fiecare cerere; clientul nu trimite niciodata un pret.
- Achizitie atomica (`PurchaseFlow`): cheie de idempotenta, stoc rezervat, plata prin economia existenta (cash / card), livrare in garaj; daca livrarea esueaza, banii si stocul revin. UUID permanent al vehiculului, numar de inmatriculare unic (cu optiune de numar personalizat contra cost), istoric de proprietate, inscriere in MDT.
- Test drive: timp limitat, bossbar, cooldown, permis optional, vehiculul NU devine proprietate si e returnat automat (la expirare, la iesire din joc, la `td.end`).
- Finantare prin FLOWCITY PAY: avans minim, 3..24 rate, dobanda pe rata, penalitate de intarziere, default dupa N rate ratate, notificari. Contractul apare in dealer > Contracte, cu achitare anticipata.

## Ce NU e testat in joc

CI-ul dovedeste doar compilarea si testele unitare (achizitie atomica, test drive, rate, reguli de upgrade). Nu am rulat in joc: preview-ul 3D, rotirea/zoom-ul, aplicarea culorii/motorului pe instanta de previzualizare, livrarea in garaj, test drive-ul si returnarea, ratele programate.

## Ce din spec nu e posibil cu API-ul real

- Preview 3D: e instanta temporara a entitatii desenata in GUI. Daca randarea unui tip esueaza, ecranul cade automat pe o ilustratie desenata din forme (fara crash).
- Statistici: se afiseaza doar ce raporteaza modul (putere, locuri, rezervor, rezistenta, trepte de motor). Nu exista cifre inventate (acceleratie, 0-100 etc.).
- 1.16.5: fara vehicule reale, deci dealerul premium nu se deschide acolo (ramane dealerul clasic).

## Etapa 2: FLOWCITY CUSTOM GARAGE (tuning)

- Plugin: `bridge/auto/TuneModule` (canal `tune`), reguli in `UpgradeRules`, preturi in `auto.yml > options/tuning` (suprascriere din FAdmin).
- Mod (1.20.1): `cars/TuneServer` (lista masinilor cu starea reala, aplicare, reparatie, inspectie). Starea se salveaza in NBT-ul din `GarageData`, deci supravietuieste despawn-ului si restartului.
- Client: `auto/TuneClient`, `CustomGarageScreen` (UI diferit de dealer: masinile tale in stanga, masina in centru cu preview 3D si stare reala, categorii in dreapta, bara de actiuni jos).
- Deschidere: NPC cu actiunea `cgarage open %player%` (ZNPCs CONSOLE) sau `/cgarage open <jucator>` (permisiune `flowcity.tuning.admin`).

### Ce se poate modifica (doar ce suporta REAL fiecare vehicul)

| Categorie | Optiune | Sursa reala |
|---|---|---|
| VISUAL | vopsea, culoarea jantelor, accesorii cosmetice | `setColorRGB`, tag-ul `color` al rotii, `CosmeticTracker` |
| PERFORMANCE | motor (IRON, GOLD, DIAMOND, NETHERITE) | `setEngineStack`; efect afisat = multiplicator de putere + viteza maxima adaugata din modul |
| PERFORMANCE | roti / anvelope (standard, sports, off_road) | `setWheelStack`; efect afisat = aderenta pe sosea/pamant/zapada din modul |
| SERVICES | reparatie caroserie, inspectie tehnica (raport digital), istoric | `setHealth`, starea reala + istoric din plugin |
| EXTRAS | preseturi (salvare/incarcare/stergere, pe model) | plugin |

APPLY / CANCEL / RESET / COMPARE / SAVE (preset) sunt in interfata. Optiunea care nu exista pe un vehicul nu apare, iar serverul o respinge oricum.

### Reguli server

- Oferta se recalculeaza pe server: piese (diferenta fata de starea reala) + manopera (per linie + % din piese) + taxa.
- Dupa aplicare, modul verifica starea REALA (motor/roti/culoare) si abia apoi salveaza; daca nu se potriveste, nu se salveaza nimic si banii se returneaza.
- Motorul cere mecanic (`tuning.advanced-needs-mechanic`): clientul trimite o comanda; un mecanic in tura FJobs (`tuning.mechanic-job`) o preia, o finalizeaza (se emite factura cu piese, manopera, taxe), clientul o confirma si plateste in atelier. Nimic nu se incaseaza inainte de confirmare; factura expira (`invoice-expire-minutes`). Mecanicul primeste `mechanic-labour-share-percent` din manopera.
- Piesele simple (vopsea, jante, roti, accesorii) le monteaza clientul singur (`players-self-service`).
- Vehiculul trebuie sa fie in garaj (nu in lume), ca sa nu existe doua versiuni ale lui.
- Istoric de modificari si comenzi in `auto-data.json` (`tuning`, `orders`), vizibil in FAdmin > Dealership > TUNING / AUDIT.

### FAdmin > Dealership > TUNING

Preturile optiunilor (vopsea, jante, accesorii, 4 trepte de motor, 3 tipuri de roti) se editeaza din interfata, cu audit; comenzile de mecanic se pot anula.

## Ce din spec NU e posibil cu API-ul real

Modulul `vehicle` 1.20.1 nu are componente pentru transmisie, suspensie, frane, turbo sau aerodinamica, si nu exista nici o proprietate de handling modificabila per vehicul. De aceea ele NU exista in interfata si nu sunt promise. "Anvelopele" sunt tipurile de roti ale modului (standard/sports/off_road), cu aderenta reala. Pretul si numele pieselor sunt ale FlowCity, efectul numeric e doar ce raporteaza modul. Nu exista acceleratie 0-100, greutate, centru de greutate sau consum, deci nu se afiseaza. Montarea pe un vehicul aflat in lume nu e permisa (se parcheaza in garaj).

## Ce NU e testat in joc (etapa 2)

Interfata Custom Garage, preview-ul cu culoarea/motorul/rotile aplicate live, aplicarea efectiva a motorului/rotilor pe un vehicul real si persistenta lor dupa restart, fluxul comanda-mecanic-factura-confirmare cu doi jucatori, reparatia si raportul de inspectie. CI dovedeste compilarea si testele unitare ale regulilor (cost, upgrade, factura).
