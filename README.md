![VIS-inventwo-Kiosk](img/icon-preview-circle.png)

# VIS-inventwo-Kiosk

Schlanker Kiosk-Browser für ein Android-Wandtablet. Die App zeigt die ioBroker-VIS und legt nach einer Wartezeit einen Screensaver mit Uhrzeit und Datum darüber.

Die VIS-Adresse liegt **nicht** fest in der APK. Nach der Einrichtung liest das Tablet URL, Screensaver-Zeit, Hinweistext und Hinweisfarbe aus ioBroker-Datenpunkten.

## Voraussetzungen

- Android 8 oder neuer, getestet auf Android 12
- Adapter `web`
- Adapter `vis-2` oder `vis`
- Adapter `simple-api` ohne Authentifizierung
- Adapter `javascript`

VIS und Simple-API sollten im lokalen Netz ohne Login erreichbar sein.

## Einrichtung

1. Skript [`javascript/vis-inventwo-kiosk-setup.js`](javascript/vis-inventwo-kiosk-setup.js) in ioBroker als JavaScript anlegen und einmal starten
2. Datei [`VIS-inventwo-Kiosk.apk`](VIS-inventwo-Kiosk.apk) auf das Tablet kopieren und installieren
3. App starten und beim ersten Mal die vom Skript ausgegebene ioBroker-Adresse sowie den Simple-API-Port eintragen
4. Danach lädt die App die VIS-URL aus `0_userdata.0.VIS-inventwo-Kiosk.url`

Das Skript erkennt die LAN-IP, den Web-Port und ob vis-2 oder die klassische VIS aktiv ist. Bereits vorhandene Datenpunktwerte bleiben erhalten. Alte Datenpunkte unter `0_userdata.0.VIS-Kiosk` werden übernommen, falls die neuen noch leer sind. Die Projekt-URL kann anschließend im Datenpunkt angepasst werden, z. B. auf ein bestimmtes VIS-Projekt.

Falls das Skript die IP nicht findet, `HOST_OVERRIDE` im Skript setzen.

Die Verbindung zum ioBroker lässt sich später ändern, indem man siebenmal kurz in die obere linke Ecke tippt.

## Verhalten

- Bildschirm bleibt an
- Nach der eingestellten Wartezeit ohne Berührung: schwarzer Screensaver
- Große Uhrzeit, kleines Datum darunter, hellgrau
- Die Uhr wandert durchgehend langsam über den Bildschirm
- Ein Tipp beendet den Screensaver
- Home-Taste und andere Apps bleiben nutzbar
- Einstellungen kommen aus ioBroker

## Datenpunkte

- `0_userdata.0.VIS-inventwo-Kiosk.url` – VIS-Adresse
- `0_userdata.0.VIS-inventwo-Kiosk.screensaverTimeout` – Wartezeit in Sekunden, Standard 120
- `0_userdata.0.VIS-inventwo-Kiosk.hint` – optionaler Hinweistext im Screensaver
- `0_userdata.0.VIS-inventwo-Kiosk.hintColor` – HEX-Farbe für den Hinweistext, z. B. `#FFFFFF` oder `#FF0000`
- `0_userdata.0.VIS-inventwo-Kiosk.host` – vom Setup-Skript ermittelte ioBroker-Adresse
- `0_userdata.0.VIS-inventwo-Kiosk.apiPort` – vom Setup-Skript ermittelter Simple-API-Port

Die App liest URL, Timeout, Hinweis und Farbe etwa alle 5 Sekunden über die Simple-API. Solange die neuen Datenpunkte noch fehlen, liest sie übergangsweise die bisherigen Werte unter `0_userdata.0.VIS-Kiosk`.

## Installation auf dem Tablet

1. Datei `VIS-inventwo-Kiosk.apk` auf das Tablet kopieren
2. APK öffnen und Installation aus unbekannter Quelle erlauben
3. App über das Homescreen-Icon starten

## Neu bauen

Voraussetzung: Android Studio bzw. das Android SDK.

```bat
build.bat
```

## Lizenz

MIT
