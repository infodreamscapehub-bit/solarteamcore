# FlowCity Main Menu (1.20.1)

Meniu principal cu 4 butoane: JOACA PE FLOWCITY, REGULAMENT, FLOWCITY MODPACK, INCHIDE JOCUL + rotita spre Optiuni vanilla.

- **Status server:** ping real la `solarcityplugins.falixsrv.me` (online/offline, jucatori/max, ping, versiune), refresh periodic; UNKNOWN/OFFLINE daca nu raspunde.
- **JOACA:** decide prin JoinGate (update obligatoriu -> Update Center, server offline -> mesaj, versiune diferita), apoi regulament si conectare directa. `forceUpdate` e dezactivat implicit (update-ul e doar oferit).
- **REGULAMENT:** `config/flowcity-regulament.json` (categorii, articole, versiune, data); fallback pe formatul text vechi. Acceptarea foloseste sistemul `Rules` existent; hash-ul include acum versiunea, deci regulamentul se accepta o data din nou.
- **MODPACK:** versiunea si componentele vin din ModList real. VERIFY INSTALLATION (fara `flowcity-modpack.json` verifica doar dependentele declarate), CHECK FOR UPDATES si UPDATE CENTER merg pe sistemul existent. REPAIR/ROLLBACK sunt dezactivate (nu exista updater extern/manifest inca).
- **Fundal:** `config/flowcity/menu/scene*.png` (capturile tale reale), fallback pe imaginea din mod, apoi pe gradient desenat in cod. Miscare lenta, paralaxa dupa mouse, particule discrete.

Netestat in joc: aspect, font si text taiat la scari UI diferite, incarcarea scenelor, ping live, confirmari, scroll, Options, Discord.
