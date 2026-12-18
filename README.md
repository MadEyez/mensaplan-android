# Mensaplan

**Wochenplan, Bestellungen und Guthaben für meinIBS auf Android.** Mensaplan ist ein unabhängiger Client für Android ab 8.0. Er verbindet sich direkt mit meinIBS. Es ist kein eigener Server nötig.

[Datenschutz](PRIVACY.md) · [Änderungen](fastlane/metadata/android/de-DE/changelogs/) · [Build und Veröffentlichung](RELEASE.md) · [Lizenz](LICENSE)

## Ausprobieren

Wähle auf der Anmeldeseite **Offline-Demo ansehen**. Die beiden Beispielwochen enthalten ausschließlich erfundene Gerichte und Buchungen. Du kannst zwischen den Wochen wischen, filtern, Herzen vergeben und Symbole ändern. Die Demo kontaktiert kein Portal und kann keine Bestellung auslösen. Wenn du sie von einem gespeicherten Offline-Plan aus geöffnet hast, wähle nach „Demo beenden“ auf der Anmeldeseite **Zurück zum Plan**.

## Anleitung

Beim ersten Öffnen erklären schwebende Hinweise die markierten Bedienelemente. Mit **Weiter** und **Zurück** wechselst du den Schritt. **Schließen** beendet die Tour vorzeitig. Im letzten Schritt wählst du **Fertig**. Du findest **Anleitung** unter **Konto**, auf der Anmeldeseite und unten in der Offline-Demo. Je nach Konto und verfügbaren Gerichten siehst du unterschiedliche Hinweise.

Unter **Konto** findest du **Archiv** und **Anleitung** direkt unter der Kontenauswahl. Im Abschnitt **Einstellungen** kannst du den Anzeigenamen ändern. Unter **Zugriff und Anmeldung** verwaltest du den Schülermodus und die automatische Anmeldung.

Unter **Konto → Erscheinungsbild** wählst du **Systemstandard**, **Hell** oder **Dunkel**. Systemstandard folgt dem Android-Design. Die Auswahl gilt für alle Konten auf diesem Gerät und ist auch unten in der Offline-Demo und auf der Anmeldeseite erreichbar.

## Schülermodus

Wähle im Wochenplan **Konto → Zugriff und Anmeldung → Schülermodus einrichten**. Gib beim ersten Aktivieren fünf Ziffern ein und wiederhole sie. Ein Schloss neben **Konto** zeigt den aktiven Modus an. Zum Öffnen des Kontomenüs über den Namen oder **Konto** brauchst du die PIN. Im geöffneten Kontomenü kannst du den Schülermodus ohne zweite PIN-Eingabe deaktivieren. Solange der Schülermodus aktiv ist, sperrt sich das Kontomenü wieder, sobald du es schließt oder die App verlässt. Das gilt auch beim Wechsel zu einer anderen App. Der Modus gilt für alle Konten auf diesem Gerät und bleibt nach einem Neustart aktiv.

Speiseplan und bestehende Bestellungen bleiben sichtbar. Gespeicherte Wochen erreichst du durch Wischen. Die Archivübersicht liegt im PIN-geschützten Kontomenü. Du kannst filtern, blättern, Favoriten bewerten und Symbole ändern. Bestellen, Umbuchen und Stornieren sind gesperrt. Guthaben, Preise und freie Portalhinweise bleiben ausgeblendet, da diese Beträge enthalten können.

Die Sperre gilt nur in dieser App. Es gibt keine PIN-Wiederherstellung. Das Löschen der Android-App-Daten entfernt auch die PIN, alle lokalen Pläne und gespeicherten Anmeldungen.

## Ansichten aus der Offline-Demo

<p>
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/1.png" width="30%" alt="Wochenplan mit Menükennzeichen">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/2.png" width="30%" alt="Symbole für Gerichte auswählen">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/3.png" width="30%" alt="Anleitung zur Bewertung im dunklen Design">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/4.png" width="30%" alt="Auswahl der Wochentage">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/5.png" width="30%" alt="Nur gebuchte Gerichte im dunklen Design">
</p>

## Im Alltag

- **Planen.** Wische nach links oder rechts, nutze die Pfeile oder springe mit „Heute“ zurück. Samstags und sonntags öffnet sich standardmäßig die Folgewoche. Unter **Wochentage** wählst du die sichtbaren Tage pro Konto aus. Mit **Alle Tage** und **Übernehmen** setzt du die Auswahl zurück. Ausgeblendete Bestellungen bleiben bestehen. „Nur gebucht“ lässt sich zusätzlich einschalten. Die frühere Einstellung für Dienstag wird übernommen.
- **Verfügbarkeit.** Der Plan zeigt buchbare Gerichte sowie bestellte und gelieferte Gerichte. Fehlt bei einer Bestellung der Name des Gerichts, steht dort „Essen gebucht“ oder „Essen geliefert“. An Tagen ohne Angebot siehst du „Kein Essen buchbar“. Mit „Nur gebucht“ steht an Tagen ohne Bestellung „Keine Bestellung“.
- **Gerichte erkennen.** Tippe auf das Herz für Lieblingsgericht, „Mag ich nicht“ oder neutral. Über das Bild kannst du ein Symbol wählen. Tippe auf das kleine Kennzeichen am Bild, um seine Bedeutung zu lesen. Menükennzeichen beruhen auf ausdrücklichen Kürzeln im Speiseplan. Sie sind keine vollständige Zutatenliste.
- **Bestellen.** Prüfe vor dem Bestätigen Konto, Datum und Gericht. Bestellungen, Umbuchungen und Stornos sind verbindlich. Die App prüft die Auswahl unmittelbar vorher und liest danach den Tag erneut. Bei einem unklaren Ergebnis zuerst im Portal nachsehen.
- **Konten wechseln.** Tippe auf den Namen neben „Mensaplan“ oder auf „Konto“. Dort kannst du weitere Konten anmelden und eigene Anzeigenamen vergeben. Ein eigener Name hat Vorrang vor dem vom Portal gelieferten Vornamen und der Anmeldekennung.
- **Archiv nutzen.** Bei der Ersteinrichtung kannst du vergangene Wochen importieren. Vorgeschlagen werden zwölf abgeschlossene Kalenderwochen. Unter „Konto → Archiv“ lässt sich der Import mit demselben Startdatum fortsetzen. Bereits aus dem Portal entfernte Angaben lassen sich nicht rekonstruieren.
- **Offline lesen.** Gespeicherte Pläne zeigen ihren Abrufzeitpunkt. Für Aktualisierungen und Änderungen brauchst du eine Verbindung und ein eigenes meinIBS-Konto.

## Grenzen

Die App verwendet die interne Schnittstelle von meinIBS. Einrichtungen und Kontotypen können abweichen. Mehrfachbestellungen und nicht eindeutig zuordenbare Menüs sind für Änderungen gesperrt. Bewertungen und eigene Symbole bleiben auf dem Gerät. Eine Übernahme aus der Datenbank der Web-App ist nicht enthalten.

## Entwicklung

Mit JDK 17, Android SDK Platform 35, Build Tools 35.0.0 und gesetztem `ANDROID_HOME` im Projektverzeichnis ausführen

```sh
./gradlew testDebugUnitTest checkFdroidMetadata assembleDebug
```

Der erste Build lädt Abhängigkeiten. Zugangsdaten sind dafür nicht erforderlich. Unter Linux kann `./scripts/testen.sh NAME_DES_AVD` die gebaute Debug-App im gewünschten Emulator öffnen.

## Lizenz

Der eigene Quellcode, die Menüillustrationen und das App-Symbol stehen unter [GPL-3.0-or-later](LICENSE). Die App wird ohne Gewährleistung bereitgestellt. Für externe Komponenten gelten deren eigene [Lizenzhinweise](NOTICE.md).
