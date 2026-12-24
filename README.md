# Mahlzeit

**Wochenplan, Bestellungen und Guthaben für meinIBS auf Android** (ab Android 8.0). Unabhängiger Open-Source-Client — verbindet sich direkt über HTTPS mit meinIBS, ohne eigenen Server, Werbung oder Tracker.

[Datenschutz](PRIVACY.md) · [Änderungen](fastlane/metadata/android/de-DE/changelogs/) · [Bauanleitung](BUILD.md) · [Lizenz](LICENSE)

## Ansichten (Beispieldaten)

<p>
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/1.png" width="30%" alt="Heute mit gebuchtem Gericht und Alternativen zum Umbuchen">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/2.png" width="30%" alt="Schülermodus mit Umbuchungen und Preisen ohne Guthaben">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/3.png" width="30%" alt="Symbole für Gerichte auswählen">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/4.png" width="30%" alt="Auswahl der Wochentage">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/5.png" width="30%" alt="Nur gebuchte Gerichte im dunklen Design">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/6.png" width="30%" alt="Startbildschirm mit den Widgets „Heute“ und „Heute und morgen“">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/7.png" width="30%" alt="Essenspreise pro Konto einschalten">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/8.png" width="30%" alt="Heute vor der ersten Bestellung im dunklen Design">
</p>

## Funktionen

- **Wochenplan & Heute-Karte:** Aktuelle Woche per Wischen oder Pfeilen durchblättern, mit hervorgehobener blauer Heute-Karte, Wochentagsfilter pro Konto und „Nur gebucht“.
- **Bestellen, umbuchen & stornieren:** Verbindliche Änderungen erst nach ausdrücklicher Bestätigung mit Konto, Datum, Gericht und — sofern meinIBS ihn liefert — dem Essenspreis.
- **Gerichte auf einen Blick:** 48 eigene 3D-Essensmotive (manuell änderbar), antippbare Menükennzeichen (*Vegetarisch, Geflügel, Rind, Schwein, Fisch*) sowie Bewertung per Herz bzw. Daumen runter.
- **Startbildschirm-Widgets:** Zwei größenveränderbare Widgets (*Heute* und *Heute und morgen*) mit eigener Kontoauswahl — zeigen nur gespeicherte Daten, ohne Preise oder Guthaben.
- **Schülermodus mit PIN:** Fünfstellige PIN (sperrt das Kontomenü beim Verlassen der App wieder) und einzeln schaltbare Rechte für Neubestellen, Umbuchen, Stornieren, Preise, Guthaben, Bewertungen, Symbole und Design.
- **Mehrere Konten & Offline-Archiv:** Beliebige Konten mit eigenen Anzeigenamen, optional verschlüsselte Anmeldung im Android Keystore, Archiv-Import vergangener Wochen und Warnung bei Daten älter als 48 Stunden.
- **Offline-Demo & Anleitung:** Zwei erfundene Beispielwochen direkt von der Startseite ohne Anmeldung ausprobieren; eine integrierte Schritt-für-Schritt-Tour erklärt die Bedienung in der App.

## Hinweise

- **Inoffizieller Client:** Mahlzeit nutzt die interne Schnittstelle von meinIBS; Funktionsumfang und Menükennzeichen hängen von der jeweiligen Einrichtung ab.
- **Lokal gespeichert:** Bewertungen, eigene Symbole, Filter und Archiv bleiben auf dem Gerät. Bei „Status unklar“ nach einer Änderung zuerst im Portal prüfen, bevor erneut gebucht wird.
- **Umbenennung:** Mensaplan heißt jetzt **Mahlzeit**; bei regulären Updates bleiben Konten und Einstellungen erhalten.

## Entwicklung

Mit JDK 17/21, Android SDK Platform 35, Build Tools 35.0.0 und gesetztem `ANDROID_HOME`:

```sh
./gradlew testDebugUnitTest checkFdroidMetadata assembleDebug
```

Details zu Gerätetests und reproduzierbaren Builds stehen in [BUILD.md](BUILD.md).

## Lizenz

Quellcode, Menüillustrationen und App-Symbol stehen unter [GPL-3.0-or-later](LICENSE), ohne Gewährleistung. Externe Komponenten sind in [NOTICE.md](NOTICE.md) aufgeführt.
