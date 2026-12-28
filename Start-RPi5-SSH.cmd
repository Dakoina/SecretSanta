@echo off
powershell.exe -NoProfile -File "C:\Development\Rpi5-SSH\rpi5-ssh.ps1" Open -Minutes 240 -Project SecretSanta
if errorlevel 1 pause
