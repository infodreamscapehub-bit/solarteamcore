# FLOWCITY AUTO: dealership premium + Custom Garage (tuning)

Partea de dealership e etapa 1. Tuning-ul (etapa 2) e descris mai jos, cand e livrat.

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
