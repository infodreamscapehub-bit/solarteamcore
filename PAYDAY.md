# PayDay FlowCity — Primăria FlowCity

PayDay-ul e emis de **Primăria FlowCity** și are două sisteme. Banii intră mereu **direct în contul bancar** (tip `PAYDAY` în istoricul bancar, vizibil la ATM și în aplicația bancară), cu o notificare laterală (NotifyApi, categoria PAYDAY) și un mesaj stilizat în chat.

> Nimic din acest sistem nu a fost testat în joc: CI-ul compilează și rulează testele pentru reguli (praguri, trepte, țintă, limite, mesaj).

## 1. PayDay AUTOMAT (jucători pe server)
Interpretarea cerinței „jucătorii să fie pe server: 5, 10, etc.”: plata se face doar dacă sunt destui jucători **activi** și crește odată cu numărul lor.

- La fiecare `interval-minutes` (60) se verifică numărul de jucători **activi** (cei nemișcați `afk-minutes` minute sunt AFK și nu se numără).
- Sub `automatic.min-players` (5) runda se **sare**: mesaj în consolă (`Payday sarit: sunt 3/5 jucatori activi`) și în jurnalul FAdmin, **nimic în chat**. După `retry-minutes` se reverifică.
- Peste prag, se alege **treapta** cea mai mare atinsă din `automatic.tiers`:

| Jucători activi | Multiplicator | Sumă fixă |
|---|---|---|
| 5 | x1.00 | 0 |
| 10 | x1.15 | 0 |
| 20 | x1.30 | +50 |
| 30 | x1.50 | +100 |

  Salariul = `salariul de bază × multiplicator + sumă fixă`. Salariul de bază rămâne cel de până acum (grup `flowcity.payday.<grup>`, grad MDT, spor de nivel la job). Impozitul `tax-percent` se scade din brut.
- Un jucător primește doar dacă a fost activ cel puțin `require-active-minutes` (10) de la ultima plată (nu plătim pe cineva abia conectat).
- Se poate opri/porni, reglează și rula manual din FAdmin.

## 2. PayDay MANUAL (din FAdmin, nu din chat)
FAdmin → **ECONOMY → PayDay** → fila **MANUAL**:
1. **Țintă**: toți cei online / un grup de salarizare / un jucător (online).
2. **Sumă**: fixă (pentru fiecare) sau „salariul normal” al fiecăruia (fără treaptă).
3. **Motiv** opțional (apare în mesaj, curățat de coduri de culoare).
4. **PREVIZUALIZEAZĂ** → câți primesc și totalul net. **TRIMITE** se activează doar pentru exact aceeași previzualizare, apoi cere confirmare.

Pe server se validează din nou tot: permisiunea `flowcity.payday.admin` (sau OP), ținta, suma, **limitele** (`manual.max-per-player`, `manual.max-total`), totalul previzualizat (dacă s-a schimbat ceva, refuză) și o pauză între plăți (`manual.cooldown-seconds`). Limitele se reglează din fila **LIMITE**. Fila **JURNAL** arată cine/cât/când pentru plăți automate, manuale, runde sărite și schimbări de setare (se păstrează și în `plugins/FlowCityBridge/payday-log.json`).

## Notificarea
- **Laterală**: suma, emitentul, soldul nou și buton „Vezi tranzacția” (deschide banca).
- **Chat** (`chat:` în `payday.yml`, se poate opri): antet „Primăria FlowCity”, tipul (AUTOMAT/MANUAL), suma, treapta sau motivul, brut/impozit/sold nou. Liniile cu un placeholder gol (ex. `{reason}`) sunt omise. Mesajul vine o singură dată pe plată.

## Configurare (`plugins/FlowCityBridge/payday.yml`)
`interval-minutes`, `afk-minutes`, `base-salary`, `automatic.*` (`enabled`, `min-players`, `retry-minutes`, `require-active-minutes`, `tiers`), `manual.*` (limite, impozit, pauză, `show-admin`), `chat.*`, `groups`, `bonuses`. Majoritatea reglajelor (prag, interval, trepte, limite) se schimbă din GUI.

## Comenzi (rezervă)
`/payday` (info pentru jucător: următoarea rundă, jucători activi, treapta), `/payday auto`, `/payday reload`, `/payday now <jucător>`, `/payday test <jucător>` (notificare fără bani). Cele de admin cer `flowcity.payday.admin`.

## Cod
Plugin: `bridge/payday/PaydayModule.java` (flux, plată, handler-e FAdmin), `PaydayRules.java` (reguli pure, testate în `PaydayRulesTest`). Mod: `payday/PaydayAdminScreen.java`, `PaydayState.java`, `PaydayClient.java` (modul JSON `payday`, mesaje `adm.get`, `adm.auto`, `adm.cfg`, `adm.preview`, `adm.send` / `adm`). Capabilitatea FAdmin: `payday_view`.
