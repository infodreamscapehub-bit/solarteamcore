# FlowCity - Sistem avansat de notificari

Un singur sistem pentru toate modulele. Nu exista notificari "in plus" facute de client: tot ce apare vine de pe server
(sau e generat local de mod pentru lucruri locale: telefon, ATM, update).

## Pozitii (5)

| Pozitie | Unde | Folosire tipica |
|---|---|---|
| TOP | sus, centru | anunturi, urgente, sistem |
| RIGHT | marginea dreapta, la mijlocul inaltimii | banca, joburi, vehicule |
| LEFT | marginea stanga | Battle Pass, comunitate |
| CENTER | centru (cu voal usor) | alerte care cer atentie |
| COMPACT | jos, deasupra hotbar-ului, o linie | informatii mici (HUD) |

Fiecare pozitie se poate muta/scala din editorul de HUD (F8) separat. Jucatorul poate muta un grup RIGHT <-> LEFT din setari.

## Categorii

~60 de categorii in 15 grupuri (`NotifyCategory`): generale (SUCCESS/ERROR/WARNING/INFO/CONFIRM/ALERT_CENTER), banca, job,
vehicule/garaj, HUD, Battle Pass, anunturi (Founder/stiri/comunitate/eveniment/urgenta), LIVE (YouTube/TikTok/Twitch/Kick/eveniment),
servicii (dispecerat, apeluri de urgenta, raport...), sistem (mentenanta, update, restart, sincronizare, deconectare).
Fiecare are pictograma proprie (desenata in cod, `NotifyIcons`), culoare, pozitie, prioritate, durata, animatie, sunet si volum.

Animatii: SLIDE, POP, SNAP (cu tremur), FLASH, RISE, STAR (scantei), DROP (cu revenire), LIVE (puls), SIREN (rosu/albastru).
Sunetele sunt cele 6 din proiect (notify, message, money, alert, payday, ring); tonul difera pe categorie prin `pitch`.

## Manager inteligent

`NotifyQueue` (client) si `NotifyRules` (server):
- prioritati LOW < NORMAL < IMPORTANT < HIGH < CRITICAL: cele mari trec inaintea celorlalte, HIGH+ pot lua locul uneia mai putin importante;
- grupare: aceeasi notificare repetata in fereastra de grupare devine una singura cu contor (x3), si pe server (un rand in istoric) si pe ecran;
- aceeasi `key` inlocuieste notificarea veche (ex. progres); coada are plafon, cele ne-importante care asteapta prea mult sunt aruncate;
- TOP si CENTER nu se suprapun niciodata; limita anti-spam pe jucator (implicit 4/s, rafala 8; CRITICAL nu e limitat);
- jucatorii fara mod primesc notificarea in chat; ce nu e afisat (setari) ramane in istoric.

## Centrul de notificari (tasta N)

Istoric pe categorii, necitite, marcare citite, stergere, butoane de actiune, buton SETARI. Salvat pe server, 60 de zile pentru cele importante.

## Actiuni (anti-spoof)

Butonul unei notificari (tasta H cat e pe ecran, sau din Centru) NU contine cod: serverul tine actiunea pe randul notificarii si o executeaza
dupa id, cu verificari:
- `OPEN`: doar tinte din lista alba (`app:bank|jobs|news|sms|ads`, `battlepass`, `fjobs`, `gps`, `phone`);
- `SERVER`: handler inregistrat cu `registerAction(id, permisiune, handler)`, valabil 15 minute, doar proprietarul notificarii;
- `URL`: doar http(s), fara spatii/caractere de control, max 300 caractere; clientul doar copiaza linkul (nu il deschide singur).

## Setari jucator (per UUID)

Sunete on/off, volum general si pe grup, animatii, marime (80-140%), durata (0.5x-2x), mod compact, grupuri dezactivate, parte stanga/dreapta.
Alertele CRITICAL si categoriile obligatorii nu pot fi dezactivate nici din setari, nici printr-un mesaj fals.

## FAdmin > Notificari (Notification Manager)

Permisiune `flowcity.notify.admin` (sau OP; capabilitatea `notify_view`). Taburi: CATEGORII (activare, pozitie, prioritate, durata, sunet,
volum, TEST, RESETARE pe fiecare), LIMITE (anti-spam, fereastra de grupare, contoare), JURNAL, ERORI. Totul se aplica pe server si se
trimite imediat jucatorilor. Configurarea se salveaza in `notify-config.json`.

## API pentru module

```java
NotifyApi.send(player, NotifyCategory.BANK_IN, NotifyCategory.Prio.IMPORTANT, "Transfer primit", "+500 lei de la Ion",
    NotifyAction.open("app:bank", "Vezi tranzactia"));
NotifyApi.to(uuid).category(NotifyCategory.FOUNDER).title("Mesaj").text("...").send();   // si offline
```
Apelurile vechi (`notifications().send(p, Type.MONEY, ...)`) merg in continuare si sunt mapate pe categorii (`fromLegacy`).
Migrate acum la categorii proprii: transfer ATM, Battle Pass (XP/misiune/nivel), joburi (nivel/tura/livrare), apel 112, dispecerat politie.

Comenzi: `/notificari` (istoric), `/notify <jucator|*> <categorie> <titlu> [| text]` (staff).

## Taste

N = Centrul de notificari, H = actiunea notificarii de pe ecran, G = inchide (centrul / tot). **Minimap-ul comuta acum cu `.`** (era N).

## Teste

`NotifyQueueTest` (client, mod116 + mod) si `NotifyRulesTest` (plugin): prioritati, promovare, grupare, plafon, expirare, anti-spam, restrictii.
