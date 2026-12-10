# FlowCity Medical

Server: `plugin/.../bridge/medical/MedicalModule.java` (date in `eadmin.db`), config `medical.yml`. Client: `mod/.../medical/` (ecranul SPITAL).

Deschidere: `/spital` (alias `/medical`, `/donare`), sau FAdmin -> "Spital (medical)". Urgenta fara mod: `/smurd <text>`. `/spital reload` (admin) reincarca medical.yml.

## Permisiuni (LuckPerms)
- `flowcity.medical.use` (implicit toti): donare, programari, farmacie, apel SMURD
- `flowcity.medical.staff` (sau `flowcity.ems.officer`): SMURD, coada programari, stoc, note de interventie
- `flowcity.medical.doctor`: toate tipurile de fisa, internare/externare
- `flowcity.medical.admin`: centre, ajustare stoc, grade, setari

## Functii
- Donare voluntara: inregistrare cu acord + grupa; programare sau walk-in (config); procedura cu progres, se opreste fara consecinte daca te departezi sau o anulezi; pauza intre donari; istoric; stoc pe centru si grupa; recompensa in bani/comenzi.
- Spital: programari (sloturi, capacitate), fise medicale, internare/externare, farmacie (plata prin PayModule).
- SMURD: apel cu locatie, prioritate, flux deschis->alocat->in drum->la fata locului->inchis, unitati cu indicativ; personalul medical e notificat.
- Date persistente, starea e trimisa de server dupa fiecare operatie.

## Neimplementat (etape urmatoare)
Tableta (MDT medical, radio PlasmoVoice), animatie de donare in lume, panou admin pentru recompense per centru in GUI (acum prin medical.yml / camp per centru in DB).

## Teste
`MedicalRulesTest` (reguli pure). Nu a fost testat in joc.

## Obiecte 3D (blocuri cu model JSON)
`donare_scaun` (fila DONARE), `pat_spital` (PROGRAMARI), `dulap_farmacie` (FARMACIE), `punct_smurd` (URGENTA). Click dreapta deschide ecranul Spital pe fila potrivita; se obtin cu `/give` sau din tab-ul creativ. Se aseaza orientate dupa jucator. Donarea in sine ramane conditionata de apropierea de un centru (raza configurata de admin), nu de bloc.

## Obiecte 3D de echipament (props, `tools/gen_props.py`)
Click dreapta deschide ecranul Spital pe fila potrivita (daca jucatorul nu are permisiunea pentru fila, se deschide prima fila disponibila):
`defibrilator_masa` -> URGENTA, `targa_ambulanta` -> SMURD (staff), `monitor_puls` -> PACIENTI (staff), `birou_medic` -> PACIENTI (staff), `raft_analize` -> CENTRU (staff),
`stativ_perfuzie` -> DONARE, `scaun_rotile` -> PROGRAMARI, `cantar_medical` -> PROGRAMARI, `vitrina_medicamente` -> FARMACIE.
`lampa_operatie`: click dreapta o aprinde/stinge (lumina 14, model cu panou luminos / stins), porneste aprinsa.
Nu am facut: pacient asezat pe targa / scaun cu rotile, defibrilare reala (resuscitare), perfuzie care vindeca - necesita logica de server si entitati, neverificabile aici.
