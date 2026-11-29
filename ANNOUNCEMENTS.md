# FlowCity — Anunțuri (14 tipuri + LIVE social media)

Se administrează din joc: **F9 (FAdmin) → Anunțuri** (sau `/anunt` doar ca scurtătură de deschidere). Nu există comenzi de chat pentru compunere.
Modul: FlowCityCore (1.16.5 și 1.20.1). Plugin: FlowCityBridge (`announcements.yml`).

## Tipuri

| Secțiune | Tipuri |
|---|---|
| Live Stream | YouTube LIVE, TikTok LIVE, Twitch LIVE, Kick LIVE |
| Știri oficiale | Founder, Comunitate, Știre importantă |
| Evenimente | Eveniment în curând, Începe acum, Rezultate |
| Update-uri | Update server |
| Mentenanță | Mentenanță |
| Urgențe | Alertă de urgență |
| Social Media | Social Media |

Fiecare familie are propria pictogramă, culoare, animație și machetă pe banda de sus (nu un șablon recolorat).
Animațiile se opresc cu `animations: false` în `announcements.yml`.

## Formularul LIVE
Platformă (din tip), creator, titlul transmisiunii, descriere, link (https, doar pe domeniul platformei), link thumbnail (https, opțional),
mesaj (gol = mesaj implicit), joc/categorie, durată, sunet, **LIVE confirmat**, publicare în Minecraft / Discord.
Previzualizarea din formular desenează banda exact ca pe ecranul jucătorilor. **Fără bifa „LIVE confirmat”, banda arată „STREAM”, nu „LIVE”.**

Butonul **OPEN STREAM**: banda nu are cursor, deci linkul se deschide cu tasta **K** (se poate schimba în Controls → FlowCity).
Se deschide un ecran de confirmare cu domeniul și linkul complet: *Deschide* (browserul sistemului), *Copiază linkul* (clipboard), *Anulează*.

## Permisiuni (LuckPerms)
`flowcity.announcements.view|create|broadcast|manage`, `flowcity.announcements.category.<categorie>` pentru categoriile restricționate,
`flowcity.announce.founder` pentru tipul Founder și expeditorul „Fondatorii”. Serverul verifică totul; clientul doar afișează.

## Programare, istoric, încheiere
Programare (peste N minute, repetări) din formular; paginile **Programate** (anulare) și **Istoric** (cine, când, status, Discord).
**Încheie** arhivează o transmisiune (eliberează deduplicarea, oprește banda). Același stream nu poate fi anunțat de două ori cât timp nu e încheiat.

## Discord
În `announcements.yml` → `discord.webhooks.*` (default + pe secțiuni). Webhook-ul e secret: nu îl pune în repo. Se trimite un embed
(culoare, titlu cu link, creator, platformă, thumbnail). Webhook-urile obișnuite **nu pot avea butoane reale**: linkul e titlul embed-ului
și câmpul „LINK TO STREAM”. Mențiunile sunt dezactivate.

## Detectare automată (opțională, doar API-uri oficiale)
Din **Anunțuri → Setări** (manager): pornești detectarea și setezi contul per platformă.
- **Twitch**: Helix, `detect.twitch.client-id/client-secret` în yml.
- **YouTube**: Data API v3, `detect.youtube.api-key`; cota `search.list` e mică, intervalul minim e 600 s; contul = ID de canal (`UC…`).
- **Kick, TikTok**: nu există API oficial de status verificat → doar publicare manuală.
Fără scraping. Deduplicare, arhivare când transmisiunea se încheie (după 2 verificări consecutive offline). Cheile nu se afișează în joc.

## Iconițele platformelor
Logo-urile oficiale NU sunt incluse. Pune-le tu (conform regulilor de brand) în `plugins/FlowCityBridge/announce-icons/`:
`youtube.png`, `tiktok.png`, `twitch.png`, `kick.png` (PNG, 8–128 px, max 64 KB). Fără ele banda folosește pictograme originale FlowCity.

## Securitate
Link-urile sunt https și limitate la domeniile platformei / lista `social-domains`; thumbnail-ul e descărcat de server (IP public, https,
redirecturile revalidate), re-codat PNG ≤256×144 și trimis clienților; clientul nu descarcă nimic din internet.

## Ce NU a fost testat în joc
Nimic din acest sistem nu a fost rulat într-un client/server real: CI-ul compilează ambele module și rulează testele plugin-ului
(reguli tipuri/URL/dedup, embed Discord, parsare Twitch/YouTube). Neverificat vizual: machetele pe tipuri, animațiile, thumbnail-ul,
iconițele din fișiere, tasta K, postarea reală pe Discord, apelurile reale către Twitch/YouTube.
