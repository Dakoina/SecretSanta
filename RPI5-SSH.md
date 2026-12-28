# SecretSanta op rpi5

Dubbelklik op **Start-RPi5-SSH.cmd** in deze map om één SSH-aanmelding maximaal vier uur te delen. Je kunt ook dit volledige commando vanuit eender welke map uitvoeren.

```powershell
powershell.exe -NoProfile -File "C:\Development\Rpi5-SSH\rpi5-ssh.ps1" Open -Minutes 240 -Project SecretSanta
```

Typ het wachtwoord alleen bij de vraag van PuTTY Plink. Laat de vensters open. Een bestaande sessie behoudt haar eindtijd. Starten en testen voeren geen deploy uit.

## Sessie controleren in een tweede venster

```powershell
powershell.exe -NoProfile -File "C:\Development\Rpi5-SSH\rpi5-ssh.ps1" Test -Project SecretSanta
```

## Voorgebouwd pakket overzetten

Maak vanuit de projectmap een pakket met `.\build.ps1`. Stuur daarna het gebouwde pakket en open desgewenst de terminal van de Pi.

```powershell
powershell.exe -NoProfile -File "C:\Development\Rpi5-SSH\rpi5-ssh.ps1" Upload -Project SecretSanta
powershell.exe -NoProfile -File "C:\Development\Rpi5-SSH\rpi5-ssh.ps1" Shell -Project SecretSanta
```

Het pakket uit `output\secret-santa-pi.tar.gz` krijgt een unieke naam in je thuismap. Na de overdracht wordt SHA-256 gecontroleerd. De installatie is een aparte stap. Bestaande bestanden worden niet vervangen.

## Vroeger stoppen

```powershell
powershell.exe -NoProfile -File "C:\Development\Rpi5-SSH\rpi5-ssh.ps1" Stop
```

Dit sluit ook de sessie voor je andere projecten. Wacht tot alle transfers klaar zijn. Het lokale hulpprogramma staat in `C:\Development\Rpi5-SSH`.
