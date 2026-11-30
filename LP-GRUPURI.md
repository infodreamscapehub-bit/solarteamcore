# Grupuri LuckPerms FlowCity (refacute de la zero)

Sursa: `tools/gen_lp_setup.py` (genereaza `plugin/src/main/resources/lp-setup.txt` + `lp-groups.txt`). Netestat in joc.

## Comenzi (consola sau `flowcity.lpsetup`)
- `/lpsetup` aplica setup-ul (idempotent; grupurile existente doar primesc proprietatile din setup).
- `/lpsetup reset confirm` sterge toate grupurile cunoscute (vechi + noi; `default` se goleste) si reface totul. **Jucatorii isi pierd gradele**: dupa reset da `/lp sync` si `/lp user <nume> parent set <grup>`; pune-ti intai tie `owner`.
- `plugins/FlowCityBridge/lp-setup.custom.txt` (daca exista) inlocuieste setup-ul din jar.

## Structura (50 de grupuri, fiecare cu prefix small caps + gradient)
- **Cetatean** (`default`): nodurile de baza (telefon, GPS, ATM, joburi, kituri) sunt deja implicite pentru toti.
- **Donatori**: vip < vipplus < premium < elite < legend (kit premium, joburi premium, kit veteran la legend).
- **Politie**: politist (MDT, ofiter) > agentrutier / detectiv / ofiter > comisar > sefpolitie (admin MDT/politie); jandarm.
- **EMS**: medic > paramedic > doctor > sefspital. **Pompieri**: pompier > pompiersenior > sefpompieri. **Primarie**: functionar > viceprimar > primar.
- **Justitie**: avocat > procuror > judecator. **Meserii**: jurnalist, mecanic, taximetrist, bodyguard, curier, sofer, fermier, miner, pescar, vanzator, barman. **Mafie**: asociat > soldat > capo > consigliere > don.
- **Staff** (leaga nivelurile FAdmin): trialhelper/helper = `fadmin.helper`; moderator = `fadmin.moderator`; admin = `fadmin.administrator`; headadmin; manager = `fadmin.manager` (+ gestiune permisiuni, dealer, porti, MDT...); coowner = `fadmin.developer`; owner = `fadmin.owner` + `*`.
- Salariile PayDay: fiecare grup din `payday.yml` primeste automat `flowcity.payday.<grup>`.
