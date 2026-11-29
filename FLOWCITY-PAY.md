# FLOWCITY PAY

Aplicatia bancara din smartphone (app id `pay`, in App Store > Finante, instalata implicit). Inspirata ca *functionalitate* de aplicatiile bancare mobile; identitatea vizuala este FlowCity. **ATM-ul, aplicatia Banca (ePhone) si MDT raman neschimbate.**

## Arhitectura
- Aceleasi solduri ca ATM-ul: `plugin.bank()` (`core_bank`). Nu exista economie paralela; `FlowPayModule` nu tine solduri.
- Clientul nu modifica niciodata bani: trimite cereri (JSON, canal `fpay`), serverul valideaza (suma, limite, PIN, fonduri) si muta banii atomic pe thread-ul principal (`Bank.transfer/withdraw/deposit`).
- Persistenta: SQLite, tabela `fpay_doc(kind, id, json)`, cheie (kind, id), id = UUID. Se incarca in memorie la pornire si se scrie la fiecare schimbare. Tipuri: `acct` (PIN hash+salt, limite), `card`, `tx`, `req`, `bill`, `rec`, `goal`, `fav`, `audit`, `qr`.
- Fiecare tranzactie are UUID unic, `kind`, `cat`, expeditor/destinatar, suma, mesaj, ora, stare; se scrie si in jurnalul eadmin (`logTransaction`).
- Idempotenta: cheia `idem` trimisa de client e memorata pe (expeditor, cheie); a doua cerere cu aceeasi cheie intoarce chitanta originala fara a debita din nou. Facturile folosesc `bill:<id>`, cererile `req:<id>`, recurentele `rec:<id>:<ciclu>`.
- Reguli pure si testate: `PayRules` (`PayRulesTest`).

## Functii
| Zona | Ce face | Unde se decide |
|---|---|---|
| PIN | PIN 4-6 cifre, SHA-256 cu sare (`PinLogic`), blocare 5 min dupa 5 esecuri; fara biometrie | server |
| Carduri | PRINCIPAL/SECUNDAR/PREMIUM/VIRTUAL, numar Luhn generat pe server, **clientul primeste doar `**** 1234`**; activare, blocare temporara/definitiva, deblocare, PIN card, limita card, raportare pierdut, comanda card nou (inlocuieste), expirare | server |
| Trimite | cautare dupa nume/ID, verificare destinatar, previzualizare, PIN, chitanta, favorite, recente, confirmare suplimentara peste pragul `big-transfer-confirm` | server |
| Cere bani | creare, accepta/refuza/amana, **fara debitare automata**, expira dupa `requests.expire-days`, notificare | server |
| Cod de plata | cod opac `FCP-XXXXXXXXXX` (fara UUID), expira in `qr.code-minutes`, suma fixa sau libera, partajare (clipboard), chitanta. Modelul grafic de langa cod e **decorativ** (nu e QR scanabil in joc); se foloseste codul text | server |
| Facturi | categorii, numar unic, UNPAID/PAID/OVERDUE/CANCELLED (OVERDUE calculat la scadenta), plata mai multor facturi, fara dubla plata; emise din FAdmin | server |
| Recurente | transparente (lista, urmatoarea data), pornit/oprit/sters, respecta limitele, esec cu notificare, idempotent pe ciclu | server (task la 60 s) |
| Tranzactii | cautare, filtre tip/directie/perioada, sortare data/suma, paginare, detalii + chitanta | server |
| Cheltuieli | agregate din tranzactiile reale: 24h/7z/30z/sezon (sezon = 30 z pana la integrarea cu Battle Pass) | server |
| Economii | obiective cu tinta; pui/scoti bani (se muta din/in cont); dobanda compusa configurabila (`savings.*`), inregistrata ca tranzactie `INTEREST` | server (task) |
| Securitate | schimba PIN, limite proprii, istoric acces, carduri active, iesire, confirmare suplimentara | server |
| Documentele mele | deschide Portofelul Serviciilor Oras daca exista in build, altfel pagina "in curand" fara functii false | client (reflexie) |
| Notificari | transfer primit/trimis, cerere, factura scadenta/platita, card blocat/activat, recurenta, fonduri insuficiente (`NotifyApi`) | server |

## FAdmin > FLOWCITY BANK (permisiune `flowcity.fpay.admin` sau OP)
Cauta cont, vezi sold/carduri/facturi/tranzactii, blocheaza/deblocheaza card, emite/anuleaza factura, seteaza limite, raport 24 h cu tranzactii suspecte (`suspicious.*`), istoric operatiuni. **Fiecare interventie cere motiv (min. 5 caractere)** si scrie in `audit`. Nu exista modificare de sold in acest panou.

## Configurare
`plugins/FlowCityBridge/fpay.yml` (limite, PIN, carduri, QR, cereri, facturi, economii, recurente, suspicious).

## Limite cunoscute / neverificat in joc
Vezi raportul final: nimic din aceasta aplicatie nu a fost rulat in Minecraft; CI compileaza si ruleaza doar testele unitare. Cautarea pe perioada la tranzactii foloseste presetari (24h/7z/30z), nu calendar vizual. Calculul limitei zilnice scaneaza tranzactiile in memorie (suficient pentru zeci de mii de randuri).
