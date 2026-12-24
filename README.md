![VIS-inventwo-Kiosk](img/logo.png)

# VIS-inventwo-Kiosk

Schlanker Kiosk-Browser für ein Android-Wandtablet. Die App zeigt die ioBroker-VIS und legt nach einer Wartezeit einen Screensaver mit Uhrzeit und Datum darüber.

Die VIS-Adresse liegt **nicht** fest in der APK. Nach der Einrichtung liest das Tablet URL, Screensaver-Zeit, Hinweistext und Hinweisfarbe aus ioBroker-Datenpunkten.

## Achtung:
Dies ist KEIN Adapter, hier stellen wir nur die apk und das Javascript zur Verfügung!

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

---

## Unterstützung

Falls Dir unsere Arbeit gefällt und Du uns unterstützen möchtest, wir freuen uns über jede Spende.
<i>(Dieser Link führt zu unserem PayPal-Konto)</i>

[![Spende](https://raw.githubusercontent.com/inventwo/ioBroker.vis-icontwo/refs/heads/master/img/spende.png)](https://www.paypal.com/donate/?hosted_button_id=7W6M3TFZ4W9LW)

---

## License

Copyright (c) 2026 [jkvarel](https://github.com/jkvarel) und [skvarel](https://github.com/skvarel) von [inventwo](https://github.com/inventwo)

MIT License (nur in englisch / englisch only)

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
