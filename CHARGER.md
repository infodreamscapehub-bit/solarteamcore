# Incarcator EV (FlowCity) - doar 1.20.1

Statie de incarcare pentru vehiculele electrice din modul `vehicle` (MrCrayfish, port 1.20.1). Original: model 3D, textura generata procedural (`tools/gen_charger_textures.py`), cablu desenat pe client.

## Pentru admin
- Blocul **Incarcator EV** (`flowcitycore:incarcator_ev`) e in tab-ul creativ FlowCity. Il pui ca pe orice bloc; se orienteaza spre tine.
- Tariful si puterea unei statii se schimba **din interfata**: click dreapta pe statie, butonul **ADM** din coltul terminalului (apare doar daca ai permisiunea `flowcity.charger.admin` sau esti op). Limitele (pret min/max, putere min/max) sunt in `plugins/FlowCityBridge/charger.yml`.
- Valorile implicite (`charger.yml`): 2.5 lei/kWh, 22 kW, `time-scale: 60` (o secunda reala = 60 s de incarcare, altfel 22 kW ar dura ore), maxim 100 kWh/sesiune, plata cash si/sau card.
- Tarifele per statie se tin in `charger-data.yml`; fiecare schimbare si fiecare incarcare apar in `charger-audit.log` (cine, cand, vechi -> nou) si in jurnalul tranzactiilor (`EV_CARD` / `EV_CASH`).
- Nu exista comisioane de proprietar: benzinariile nu au proprietar in acest sistem, deci nici statiile.

## Pentru jucator
1. Opreste vehiculul electric langa statie (cel mult ~6 blocuri).
2. Click dreapta pe statie: se deschide terminalul. Alegi cash sau card, cati kWh vrei (+5, +10, +20, PLIN, -1, +1) si confirmi.
3. Banii se iau pe loc; cablul se conecteaza la vehicul si bateria se umple treptat. HUD-ul de sus arata procentul bateriei, kWh si costul.
4. **OPRESTE INCARCAREA** din terminal (click dreapta pe statie) opreste manual. Se plateste doar energia livrata; restul se returneaza.
5. Cablul se deconecteaza singur daca vehiculul porneste (viteza > 0.12), se indeparteaza peste 7 blocuri, dispare, statia e distrusa, te indepartezi peste 32 de blocuri sau iesi din joc. Tot ce nu s-a livrat se returneaza. La final primesti o notificare cu suma.

## Cum e facut
- `cars/Chargers.java` (mod, server): oferta, sesiunea, tick-ul care adauga energie in vehicul, deconectarea. `cars/ChargeRules.java`: reguli pure (testate).
- `charger/ChargerModule.java` (plugin): tarif, plata (`PayModule`), returnarea diferentei, jurnal, notificare, cablurile trimise clientilor. `ChargeTariff.java`: calcule pure (testate).
- Client: `cars/client/ChargerClient.java` (cablu + HUD), `ChargerScreen.java` (terminal).
- Conventii: 1 kWh = 1000 de unitati de energie ale modului (ca la benzina: 1 L = 1000). Vehicul electric = familia de motor `ELECTRIC*` (`getEngineType`).

## Teste automate (rulate de CI)
`ChargeRulesTest` (mod): viteza, incrementul, simularea incarcarii, conectare, deconectare, distanta. `ChargeTariffTest` (plugin): cost, limite tarif, cat se poate cumpara, returnare la deconectare, tarif din momentul platii.

## Limite cunoscute
- **Netestat in joc**: aspectul modelului, desenul cablului, ecranul si interactiunea cu vehiculele reale au trecut doar de compilare si de testele unitare.
- Doar 1.20.1. Daca vehiculul nu expune energie prin API-ul modului, incarcarea e refuzata cu mesaj.
- Un jucator incarca un singur vehicul odata; o statie, un jucator odata.
