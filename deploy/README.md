# Secret Santa installeren

Deze handleiding geldt voor een eigen Linux-server of Raspberry Pi 5 met een 64-bits besturingssysteem. Gebruik Docker met Compose v2 of nieuwer, Bash en OpenSSL. De toepassing gebruikt één container. Een domein en mailaccount heb je alleen nodig voor de echte uitnodigingen.

## 1. Kies de installatie

### Rechtstreeks uit GitHub

Gebruik voor een proef een eigen map. De eerste build haalt Node, Maven en Java op via Docker en draait de tests.

```bash
git clone https://github.com/Dakoina/SecretSanta.git santa-proef
cd santa-proef
bash init.sh
docker compose config --quiet
docker compose up -d --build
```

### Voorgebouwd pakket voor de Pi

Wil je de build op je Windows-pc uitvoeren, draai dan in de bronmap `.\build.ps1 -Install` met Node 24, npm en JDK 21 of hoger. Stuur alleen het aangemaakte archief naar de Pi. Vervang `mijn-pi` door jouw SSH-host.

```powershell
scp.exe .\output\secret-santa-pi.tar.gz mijn-pi:~/
ssh.exe mijn-pi
```

Pak het archief op de Pi uit in een nieuwe map.

```bash
mkdir -m 700 ~/santa-proef
cd ~/santa-proef
tar -xzf ~/secret-santa-pi.tar.gz
bash init.sh
docker compose config --quiet
docker compose up -d --build
```

Dezelfde Compose-instellingen werken met beide varianten. In het archief zit al een gebouwde Java-app met de frontend. De [broncode](https://github.com/Dakoina/SecretSanta) staat op GitHub.

## 2. Eerst proberen

`init.sh` maakt een persoonlijke `.env` en een map `data/`. Bestaande instellingen en trekkingen blijven staan. Voer het script uit als je normale gebruiker. De app luistert op de server alleen op `127.0.0.1:8381`. Controleer de site met `curl -fsS http://127.0.0.1:8381/`. Wie op een andere computer zit, kan een SSH-tunnel gebruiken.

```bash
ssh -N -L 8381:127.0.0.1:8381 mijn-pi
```

Open [de demo](http://127.0.0.1:8381/) en kies **Trekking beheren**. Kopieer in een privéterminal de waarde van `SANTA_ADMIN_KEY` uit `.env`, zonder de naam en het gelijkteken. Gebruik fictieve adressen. De gele melding **Testmodus · Geen echte mails** staat bovenaan elke pagina in de demo. Je vindt de HTML- en tekstversie van de mails in `data/postvak/`. Deel die bestanden niet.

**Er kan één trekking tegelijk lopen.** Voor de echte trekking kun je de proef definitief afsluiten en dezelfde installatie gebruiken. Stop de app met `docker compose down`, wijzig de instellingen en start opnieuw zoals hieronder beschreven. Eerdere proefmails blijven lokaal staan en worden bij de overstap naar SMTP niet verzonden.

## 3. Je eigen instellingen

Open `.env` in een lokale teksteditor. Houd dit bestand privé. Als je zonder het script werkt, kopieer dan `.env.example` naar `.env`, vul de sleutel en de overige instellingen in en maak `data/` zelf aan. Gebruik op Linux rechten 600 voor het bestand en 700 voor de map. Gebruik geen bestaande voorbeelden als echte sleutel.

| Instelling | Betekenis |
| --- | --- |
| `SANTA_ADMIN_KEY` | Beheersleutel, minstens 32 tekens. Genereer met `openssl rand -hex 32`. Gebruik voor iedere installatie een nieuwe sleutel. |
| `APP_UID`, `APP_GID` | Gebruiker en groep die naar `data/` mogen schrijven. Het script gebruikt `id -u` en `id -g`. |
| `SANTA_PORT` | Lokale hostpoort, standaard 8381. De interne containerpoort blijft 8381. |
| `SANTA_DELIVERY` | `preview` schrijft tekstbestanden naar het lokale postvak. `smtp` stuurt afzonderlijke e-mails. |
| `SANTA_ORIGIN` | Leeg laten voor de lokale proef. Voor SMTP verplicht, bijvoorbeeld `https://santa.example.org`. Gebruik een eigen HTTPS-hostnaam zonder pad, query of fragment. |
| `SANTA_SMTP_HOST`, `SANTA_SMTP_PORT` | SMTP-server met STARTTLS. Standaard `smtp.gmail.com` op poort 587. |
| `SANTA_SMTP_FROM` | E-mailadres dat de provider als afzender aanvaardt. |
| `SANTA_SMTP_USER` | Gebruikersnaam voor de SMTP-server. Bij Gmail is dit het volledige e-mailadres. |
| `SANTA_SMTP_PASSWORD` | SMTP-wachtwoord of appwachtwoord. Gebruik enkele aanhalingstekens rond waarden met speciale tekens voor Compose. |

Voor Gmail kun je een aparte account gebruiken. Activeer tweestapsverificatie en maak indien beschikbaar een [appwachtwoord](https://myaccount.google.com/apppasswords). Vul de zestien tekens zonder spaties in. Zie [Google-account Help](https://support.google.com/accounts/answer/185833?hl=nl) en de [Quarkus-mailhandleiding](https://quarkus.io/guides/mailer-reference/#gmail-specific-configuration). Andere providers moeten geauthenticeerde SMTP met STARTTLS en PLAIN of LOGIN ondersteunen. Gebruik geen poort die uitsluitend impliciete TLS accepteert.

```bash
docker compose config --quiet
docker compose up -d --build
docker compose ps
```

Een wijziging in `.env` pas je toe met `docker compose up -d`. Houd de uitvoer van `docker compose config` zonder `--quiet` privé, want die kan geheimen bevatten.

## 4. HTTPS en de publieke route

Gebruik een reverse proxy op de host naar `http://127.0.0.1:8381`, of koppel een bestaande tunnel. Publiceer alleen de webapp. Houd de gegevensmap, de broncode en het lokale postvak buiten de webroot. Schakel caching uit en stuur de header `Authorization` door. Gebruik de volledige hostnaam voor deze app.

### Optioneel met een Cloudflare-connector in Docker

Maak een eigen intern netwerk met `docker network create --internal santa-edge`. Bewaar in de appmap een bestand `compose.override.yaml` met onderstaande inhoud. Dit voorbeeld gebruikt Compose met ondersteuning voor `gw_priority`.

```yaml
services:
  app:
    networks:
      default: {}
      edge:
        aliases: [santa-app]
        gw_priority: -1
networks:
  edge:
    external: true
    name: santa-edge
```

Voeg ook aan de bestaande connectorservice het netwerk `edge` toe met dezelfde externe netwerknaam. Behoud de andere netwerken van de connector. Pas beide configuraties toe. Maak een [publieke Cloudflare-route](https://developers.cloudflare.com/tunnel/get-started/) voor je eigen hostnaam naar `http://santa-app:8381`. Een connector op de host zelf kan de loopbackpoort gebruiken en heeft geen Docker-netwerkkoppeling nodig.

### Controle vóór de echte trekking

Open je HTTPS-adres in een privévenster. Controleer dat de startpagina verschijnt en dat `/api/admin` en `/api/ticket` zonder sleutel allebei HTTP 401 teruggeven. Een organisator meldt zich aan met de beheersleutel. Controleer dat de testmelding weg is en dat alle namen en adressen kloppen vóór je **Lootjes trekken en mailen** kiest.

## 5. Beheersleutel en nieuwe trekkingen

Bij de installatie maakt `bash init.sh` een willekeurige beheersleutel. Open `.env` op de server, bijvoorbeeld met `nano .env`. Kopieer alleen de waarde achter `SANTA_ADMIN_KEY=`. In de lokale Windows-demo staat de sleutel in `.local/demo/beheersleutel.txt`. Bewaar de sleutel in een wachtwoordbeheerder. Is iemand anders de organisator, deel dan alleen de sleutel via een privéverbinding. Deelnemers krijgen elk hun eigen link.

1. Kies **Trekking beheren**, vul de sleutel in en kies **Verder**. Bij de eerste aanmelding staat het formulier meteen klaar. Ben je nog op je eigen lootje, kies dan eerst **Afmelden**.
2. Geef de trekking een naam en kies de datum van de cadeau-uitwisseling. Pas desgewenst de richtprijs van € 20 aan. Vul voor iedereen een unieke naam en een eigen e-mailadres in. Voeg personen toe of verwijder lege rijen tot je groep klopt. Er zijn minstens drie personen nodig.
3. Kies **Gegevens controleren**. Met **Aanpassen** kun je fouten nog verbeteren. Bevestig met **Lootjes trekken en mailen** of, in de proef, **Testtrekking starten**. Daarna liggen alle namen en adressen vast.
4. Controleer de verzendstatus per persoon. De beheerpagina toont geen koppels of wensen. **Nieuwe link** stuurt hetzelfde lootje nogmaals naar het oorspronkelijke adres.

De uitnodigingen vertrekken meteen na bevestiging. Alle links vervallen bij het begin van de dag na de cadeau-uitwisseling in de tijdzone `Europe/Brussels`. De gekozen datum ligt na de bevestiging vast en geldt ook voor vervangende links. Na die datum kun je de trekking nog afsluiten. De app wist gegevens pas bij het afsluiten.

Bij een upgrade van v1.0.0 blijven bestaande trekkingen zonder feestdatum hun oorspronkelijke vervaltijden behouden. Alleen bij deze oudere trekkingen is een vervangende link opnieuw zeven dagen geldig.

### Eerst een testmail sturen

Meld je aan en kies **Testmail** bovenaan het beheer. Vul je eigen e-mailadres in. De app stuurt één voorbeeld zonder deelnemersgegevens of persoonlijke link. Dit kan ook tijdens een actieve trekking en verandert niets aan de lootjes. Er geldt een wachttijd van 30 seconden tussen pogingen.

- In testmodus maakt **Testmail klaarzetten** lokaal `testmail.html` en `testmail.txt` aan. Een nieuwe test vervangt de vorige voorbeeldbestanden.
- In productie verstuurt **Testmail sturen** een echte e-mail via SMTP. Je ziet dan geen gele testmelding. Controleer je inbox en spamfolder voordat je de uitnodigingen verstuurt.
- Bij **Mailmodus onbekend** of na een wijziging van de mailinstellingen herlaad je de pagina en controleer je de modus. Het openbare eindpunt `/api/mode` vermeldt uitsluitend of de testmodus actief is.

### Een volgende ronde

Kies **Trekking afsluiten** en daarna **Definitief afsluiten** zodra alle gegevens van de lopende trekking weg mogen. Deze stap is onomkeerbaar. Open daarna **Nieuwe trekking**. Je krijgt een leeg deelnemersformulier en de standaardrichtprijs. Ook als je pas volgend jaar terugkomt, kun je dezelfde beheersleutel en installatie gebruiken. De vorige links blijven ongeldig.

Ben je de sleutel kwijt en heb je toegang tot de server? Lees de waarde terug uit `.env`. Bij vermoeden van misbruik maak je op de server een nieuwe met `openssl rand -hex 32`, vervang je alleen `SANTA_ADMIN_KEY` en voer je `docker compose up -d` uit. De bestaande trekking en deelnemerslinks blijven daarbij behouden.

## 6. Problemen oplossen

| Probleem | Aanpak |
| --- | --- |
| De container start niet | Bekijk `docker compose logs --tail 50 app` lokaal. Controleer de sleutel, de HTTPS-URL, de e-mailinstellingen en de schrijfrechten van `data/`. |
| Een mail ontbreekt | Controleer de spamfolder en de verzendstatus. Corrigeer zo nodig de SMTP-instellingen. Gebruik **Nieuwe link** voor de betreffende persoon. |
| De browser verliest de verbinding tijdens het versturen | Meld je opnieuw aan en controleer de status. De verdeling wordt voor de eerste mail bewaard. De app is bedoeld voor kleine groepen en verstuurt de berichten achter elkaar. |
| De link opent alleen de startpagina | Kopieer de volledige URL, inclusief het deel vanaf `#lootje=`. Controleer of een mailfilter de URL heeft aangepast. |
| Een link is verlopen | Controleer de datum en gebruik de meest recente mail. Tot en met de feestdag kan de organisator een nieuwe link sturen naar het oorspronkelijke adres. |
| De trekking is intussen gewijzigd | Herlaad de pagina en meld je opnieuw aan. Een oud tabblad kan geen volgende editie afsluiten of uitnodigingen voor die editie versturen. |
| Twee groepen willen tegelijk spelen | Gebruik per groep een eigen installatiemap, sleutel, hostnaam en lokale poort. |

Voer voor een update uit broncode `git pull --ff-only` en `docker compose up -d --build` uit. Bewaar `.env` en `data/` samen op een afgeschermde plek. Laat één appinstantie tegelijk met een gegevensmap werken.

## 7. Na het feest

1. Kies in het beheer **Trekking afsluiten** en bevestig alleen als de gegevens weg mogen. De app vervangt de trekking door een afgesloten status. Bestaande links geven bij het volgende verzoek geen toegang meer.
2. Verwijder de route en eventueel het DNS-record van deze tijdelijke website. Laat andere routes op een gedeelde tunnel bestaan.
3. Stop de app met `docker compose down`. Verwijder eventueel de specifieke netwerkverbinding van de connector en ruim het lege netwerk op.
4. Trek het appwachtwoord in. Eerder ontvangen en verzonden mails, lokale testmails en reservekopieën blijven afzonderlijk bestaan. Ruim die op waar nodig.
