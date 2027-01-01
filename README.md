# Secret Santa

Organiseer een cadeautjesronde voor familie of vrienden op je eigen server. Iedereen krijgt een persoonlijke mail met de naam van de persoon voor wie die een cadeau zoekt. Via dezelfde link kun je je eigen wensen invullen en die van de ander bekijken.

| Overdag | 's Avonds |
| --- | --- |
| [![Startpagina overdag met een wuivende kerstman en een besneeuwd dorp](docs/dag.png)](docs/dag.png) | [![Startpagina met de maan, kerstlichtjes en verlichte huizen](docs/nacht.png)](docs/nacht.png) |

**Eén kring, vanaf drie personen.** De app schudt de namen en verbindt de laatste persoon weer met de eerste. Iedereen geeft en krijgt precies één cadeau. Niemand trekt zichzelf en geen twee deelnemers trekken elkaar. Op het feest kan wie een cadeau kreeg het volgende geven.

- Het formulier begint met vijf personen en een aanpasbare richtprijs van **ongeveer € 20**. Een ludiek cadeau is altijd welkom.
- Deelnemers hebben geen account nodig. De links werken tot en met de dag van de cadeau-uitwisseling, ook als je ze opnieuw opent.
- De organisator ziet wie een uitnodiging kreeg en kan een nieuwe link sturen zonder opnieuw te trekken.
- Als je je verlanglijstje invult, wijzigt of leegmaakt, krijgt je gever automatisch een melding. De wensen blijven op de site. Gebruik de persoonlijke link uit de uitnodiging. In de testmodus staat de laatste melding per gever in het lokale postvak als `update-1.html`, `update-1.txt`, enzovoort.
- De Nederlandse interface volgt automatisch de zonsopgang en zonsondergang in Brussel. Met de zon of maan kies je zelf een weergave. **Auto** hervat de automatische wissel. De browser onthoudt je keuze.
- De sneeuw, kerstlichtjes, wuivende kerstman en rookpluimen kun je pauzeren. De site respecteert de voorkeur voor minder beweging en laadt de illustraties en lettertypes lokaal.

## Snel proberen met Docker

Gebruik Git, Bash, OpenSSL en Docker met Compose v2 of nieuwer. De eerste build haalt de afhankelijkheden op en draait de tests.

```bash
git clone https://github.com/Dakoina/SecretSanta.git
cd SecretSanta
bash init.sh
docker compose up -d --build
```

Open [de lokale website](http://127.0.0.1:8381/). In de standaardtestmodus schrijft de app voor elke deelnemer een voorbeeldmail naar `data/postvak/`. Er vertrekt geen echte e-mail. Gebruik fictieve gegevens, bijvoorbeeld `ada@example.org`. Stop de app met `docker compose down`. De trekking blijft bewaard.

**Wil je echte mails sturen of de site op een Raspberry Pi 5 draaien?** Volg de [installatiehandleiding](deploy/README.md) voor een eigen HTTPS-adres, een SMTP-account, optioneel een Cloudflare Tunnel en het afsluiten na het feest. Alle instellingen staan in [`.env.example`](.env.example). Bewaar je eigen waarden uitsluitend in de lokale `.env`.

## Waar vind ik mijn beheersleutel?

| Installatie | Vindplaats |
| --- | --- |
| Docker of Pi | `bash init.sh` maakt de sleutel aan. Open `.env` in de installatiemap en kopieer alleen de waarde achter `SANTA_ADMIN_KEY=`. |
| Windows-demo | `demo.ps1` genereert bij de eerste start de sleutel in `.local/demo/beheersleutel.txt`. |
| Iemand anders beheert de server | Vraag die persoon de beheersleutel privé te delen. Het hele configuratiebestand bevat ook andere geheimen. |

De sleutel geeft toegang tot de deelnemerslijst en kan de trekking definitief afsluiten. Deelnemers hebben alleen hun eigen link nodig. Zie de [beheerhandleiding](deploy/README.md#5-beheersleutel-en-nieuwe-trekkingen) als je de sleutel wilt vervangen.

## Eerst een testmail sturen

Meld je aan via **Trekking beheren** en kies bovenaan **Testmail**. Vul je eigen adres in. De feestelijke testmail bevat geen lootje of deelnemersgegevens. Je kunt dit ook tijdens de trekking doen. De app laat één test per 30 seconden toe.

**Testmodus · Geen echte mails** staat in de demo op elke pagina. De voorbeeldmails staan in het lokale postvak als HTML en tekst. In productie verdwijnt de testmelding en verstuurt de app beide versies in één e-mail. Als de site de modus niet kan bepalen, krijg je een waarschuwing.

[Bekijk de testmail](docs/testmail.png) · [Bekijk een voorbeelduitnodiging](docs/uitnodiging.png)

## Een trekking starten

1. Kies **Trekking beheren**, vul de sleutel in en kies **Verder**. Bij de eerste trekking opent het formulier meteen.
2. Geef je trekking een naam, kies de **datum van de cadeau-uitwisseling** en pas eventueel de richtprijs aan. Kies vandaag of een latere dag. Vul per deelnemer een herkenbare, unieke naam en een eigen e-mailadres in. Als je zelf meedoet, vul dan ook je eigen gegevens in.
3. Kies **Deelnemer toevoegen** voor extra personen. Verwijder ongebruikte rijen met het prullenbakje. Kies **Gegevens controleren** en kijk alle adressen na.
4. Controleer ook de datum en bevestig met **Testtrekking starten** of **Lootjes trekken en mailen**. Nu liggen de namen, adressen en datum vast. De app bewaart de verdeling en verstuurt de uitnodigingen meteen.
5. Controleer de verzendstatus. Ontbreekt er een mail? Controleer ook de spamfolder. **Nieuwe link** stuurt hetzelfde lootje naar het oorspronkelijke adres. Bij een geslaagde verzending vervalt de oude link. De einddatum verandert niet.

Alle persoonlijke links werken tot en met de gekozen feestdag om 23.59 uur Belgische tijd. Kies je 24 december, dan stopt de toegang op 25 december om middernacht in Brussel. Daarna kun je geen nieuwe links meer sturen. De organisator kan nog wel inloggen en de trekking afsluiten.

### Nog een editie organiseren

Er kan één trekking tegelijk lopen. Kies na het feest **Trekking afsluiten** en vervolgens **Definitief afsluiten**. **Dit wist de namen, e-mailadressen, wensen en verdeling uit de app.** De persoonlijke links werken daarna niet meer. Ontvangen en verzonden mails, proefmails en reservekopieën blijven afzonderlijk bestaan.

Met **Nieuwe trekking** krijg je weer een leeg formulier. Je gebruikt dezelfde beheersleutel. Er vertrekken pas nieuwe uitnodigingen nadat je de nieuwe deelnemers hebt gecontroleerd en de trekking bevestigt.

## Privacy en grenzen

- De persoonlijke link geeft toegang tot je lootje en wensen. Stuur de link niet door. Gebruik **Afmelden** op een gedeeld toestel.
- De link bevat de toegangscode in het URL-fragment. De app haalt die uit de adresbalk en bewaart die voor het tabblad in `sessionStorage`. De API ontvangt de code in de `Authorization`-header. In het gegevensbestand staat alleen een SHA-256-vingerafdruk van de code.
- Het beheerscherm toont geen koppels of wensen. Wie het bestand `data/trekking.json` op de server kan lezen, kan de verdeling en wensen wel zien. Ook de verzonden mails kunnen de namen en persoonlijke links bevatten. Een apart mailaccount helpt om verrassingen te bewaren.
- Gebruik één draaiende app per gegevensmap. Het bestand is bedoeld voor een kleine groep. Iedere uitnodiging wordt afzonderlijk verstuurd. De verzendstatus bevestigt aanvaarding door de mailserver, geen aankomst in de inbox.
- Houd `.env`, `data/`, `.local/`, postvakken en back-ups privé. Plaats een publieke installatie achter HTTPS en schakel caching voor deze site uit.

## Ontwikkelen en testen

De frontend gebruikt Angular 22. Quarkus 3.40 LTS levert de gebouwde frontend en de REST-API samen op één poort. De backend scheidt de trekking, opslag, toegangscontrole, mail en HTTP-afhandeling. Een aparte databaseserver is niet nodig.

### Windows met PowerShell

Installeer Node.js 24 met npm en JDK 21. Voer in de projectmap uit.

```powershell
.\build.ps1 -Install
.\demo.ps1 -Background
```

Open [de demo](http://127.0.0.1:8381/). De voorbeeldmails staan in `.local/demo/postvak/`. Stop met `.\demo.ps1 -Stop`. De build maakt tevens `output/secret-santa-pi.tar.gz` voor de [Pi-installatie](deploy/README.md#voorgebouwd-pakket-voor-de-pi).

### Linux of macOS met Node.js 24 en JDK 21

```bash
cd frontend
npm ci
npm test -- --watch=false
npm run build
cd ../backend
./mvnw clean package
umask 077
mkdir -p data
test -s data/beheersleutel.txt || openssl rand -hex 32 > data/beheersleutel.txt
SANTA_ADMIN_KEY="$(cat data/beheersleutel.txt)" java -jar target/quarkus-app/quarkus-run.jar
```

De sleutel staat hier in `backend/data/beheersleutel.txt` en de voorbeeldmails in `backend/data/postvak/`. Stop met Ctrl+C. Zie ook de [frontendhandleiding](frontend/README.md) voor het apart starten van de Angular-ontwikkelserver.

## Versies

Onderaan de website staat het versienummer uit `frontend/package.json`. Zie het [wijzigingsoverzicht](CHANGELOG.md) en de [Git-tags](https://github.com/Dakoina/SecretSanta/tags). Elke versietag wijst naar de bijbehorende broncode. Instellingen en gegevens staan buiten Git.

Voor een release verhoog je de versie in `backend/pom.xml` en in de frontend met `npm version <versie> --no-git-tag-version` in de map `frontend`. Werk het wijzigingsoverzicht bij, voer de tests en build uit en maak na de commit een geannoteerde tag van de vorm `vX.Y.Z`. Push de commit en de tag samen.

## Licentie

Copyright © 2026 Dakoina. Dit project valt onder de [GNU General Public License versie 3](LICENSE) (`GPL-3.0-only`). Bij verspreiding van een gewijzigde versie gelden de voorwaarden van die licentie, waaronder het beschikbaar stellen van de bijbehorende broncode.

Onderdelen van derden behouden hun eigen licenties. Zie onder meer de licenties van [Fraunces](frontend/public/Fraunces-LICENSE.txt) en [Nunito](frontend/public/Nunito-LICENSE.txt), de licentie in de [Maven Wrapper](backend/mvnw) en het bestand `3rdpartylicenses.txt` uit de Angular-build.

Gemaakt voor [oaklore.be](https://oaklore.be/).

[RPi5 SSH](RPI5-SSH.md) · Dubbelklik op **Start-RPi5-SSH.cmd** voor vier uur gedeelde toegang vanaf deze Windows-pc.
