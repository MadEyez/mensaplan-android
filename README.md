# Mahlzeit

**Wochenplan, Bestellungen und Guthaben für meinIBS auf Android.** Mahlzeit ist ein unabhängiger Client für Android ab 8.0. Er verbindet sich direkt mit meinIBS. Es ist kein eigener Server nötig.

[Datenschutz](PRIVACY.md) · [Änderungen](fastlane/metadata/android/de-DE/changelogs/) · [Bauanleitung](BUILD.md) · [Lizenz](LICENSE)

## Ausprobieren

Wähle auf der Anmeldeseite **Offline-Demo ansehen**. Die beiden Beispielwochen enthalten ausschließlich erfundene Gerichte und Buchungen. Du kannst zwischen den Wochen wischen, filtern, Herzen vergeben und Symbole ändern. Die Demo kontaktiert kein Portal und kann keine Bestellung auslösen. Bei großer Schrift oder wenig Platz beendet das × oben rechts die Demo. Wenn du sie von einem gespeicherten Offline-Plan aus geöffnet hast, wähle nach „Demo beenden“ auf der Anmeldeseite **Zurück zum Plan**.

## Anleitung

Mensaplan heißt jetzt **Mahlzeit**. Bei einem regulären Update bleiben Konten und Einstellungen erhalten.

In der blauen Karte **Heute gibt’s** siehst du die verfügbaren Gerichte für heute. Dein gebuchtes Gericht steht groß oben. Auf schmalen Displays stehen Preis und Aktion unter dem Gericht. Auf größeren Displays steht der Preis bei offenen Angeboten unter der Schaltfläche.

Beim ersten Öffnen erklären schwebende Hinweise die markierten Bedienelemente. Mit **Weiter** und **Zurück** wechselst du den Schritt. **Schließen** beendet die Tour vorzeitig. Im letzten Schritt wählst du **Fertig**. Du findest **Anleitung** unter **Konto**, auf der Anmeldeseite und unten in der Offline-Demo. Je nach Konto und verfügbaren Gerichten siehst du unterschiedliche Hinweise.

Du öffnest **Konto** über das Personensymbol oben rechts. Dort findest du **Archiv** und **Anleitung** direkt unter der Kontenauswahl. Unter **Einstellungen → Essenspreise anzeigen** schaltest du die Preise für das aktive Konto ein oder aus. Anfangs sind sie ausgeblendet. Wenn meinIBS für ein Gericht einen Preis liefert, erscheint er im Plan und im Bestätigungsdialog. Das gilt auch für ungebuchte Gerichte. Fehlt der Preis, bleibt die Stelle leer. Beim Umbuchen siehst du die verfügbaren Preise für beide Gerichte. Hier kannst du auch den Anzeigenamen ändern. Unter **Zugriff und Anmeldung** verwaltest du den Schülermodus und die automatische Anmeldung.

Über das **Kreissymbol oben rechts** wählst du **Systemstandard**, **Hell** oder **Dunkel**. Systemstandard folgt dem Android-Design. Die Auswahl gilt für alle Konten auf diesem Gerät.

## Widgets auf dem Startbildschirm

1. Melde dich in der App an und lade den Wochenplan. Für mehrere Konten helfen kurze Anzeigenamen unter **Konto → Einstellungen**.
2. Halte eine freie Stelle auf dem Startbildschirm gedrückt und wähle **Widgets → Mahlzeit**. **Heute** startet mit 2 × 2 Feldern, **Heute und morgen** mit 4 × 2.
3. Wähle das Konto für dieses Widget. Weitere Widgets können andere Konten zeigen. Die Größe lässt sich je nach Launcher über die Ziehpunkte ändern.
4. Tippe auf das Widget, um die Woche in der App zu öffnen. Zum Aktualisieren eines fehlenden oder veralteten Plans öffne die App und lade die Woche neu.

Das Widget bevorzugt bestellte Gerichte. Ohne Bestellung erscheint, soweit vorhanden, das erste buchbare Angebot mit „Nicht gebucht“. Eine Zahl mit Pluszeichen steht für weitere Gerichte. Die Filter im Wochenplan ändern das Widget nicht. Es übernimmt die Gerichtssymbole und das Erscheinungsbild der App. Preise, Guthaben und Portalhinweise bleiben verborgen.

Das Widget liest nur gespeicherte Daten. Änderungen in der App aktualisieren die Anzeige. Android kann die Aktualisierung zum Tageswechsel verzögern. Im Schülermodus ist nur das aktive Konto sichtbar. Andere Widgets zeigen dann „Konto nicht aktiv“. Nach dem Abmelden werden die betreffenden Gerichte ausgeblendet.

Nach einem Neustart bleibt das zuletzt aktive Konto ausgewählt. Ohne gespeicherte Anmeldung siehst du dessen Offline-Plan oder die Anmeldung. Auch ein Tipp auf das Widget eines anderen Kontos wechselt im Schülermodus nicht zu diesem Konto.

## Schülermodus

Wähle im Wochenplan **Konto → Zugriff und Anmeldung → PIN festlegen und Schülermodus aktivieren**. Gib beim ersten Aktivieren fünf Ziffern ein und wiederhole sie. Ein Schloss neben dem Personensymbol zeigt den aktiven Modus an. Zum Öffnen des Kontomenüs über den Namen oder das Personensymbol brauchst du die PIN. Im geöffneten Kontomenü kannst du den Schülermodus ohne zweite PIN-Eingabe deaktivieren. Solange der Schülermodus aktiv ist, sperrt sich das Kontomenü wieder, sobald du es schließt oder die App verlässt. Das gilt auch beim Wechsel zu einer anderen App. Der Modus gilt für alle Konten auf diesem Gerät und bleibt nach einem Neustart aktiv.

Speiseplan und bestehende Bestellungen bleiben sichtbar. Gespeicherte Wochen erreichst du durch Wischen. Die Archivübersicht liegt im PIN-geschützten Kontomenü. Filtern und Blättern bleiben möglich. Unter **Konto → Zugriff und Anmeldung → Rechte im Schülermodus** kannst du Neubestellungen, Umbuchungen, Stornos, Essenspreise, Guthaben, Favoriten, Symbole und das Erscheinungsbild einzeln erlauben. Anfangs sind Favoriten, Symbole und das Erscheinungsbild freigegeben. Bei freigegebenem Erscheinungsbild öffnet das halb ausgefüllte Kreissymbol oben neben dem Personensymbol die Auswahl.

Mit **Umbuchen** allein darf dein Kind an einem bereits gebuchten Tag das Gericht wechseln. Jede Änderung muss bestätigt werden und kann Kosten verursachen. Die Freigaben **Essenspreise anzeigen** und **Guthaben anzeigen** sind unabhängig voneinander und vom Elternmodus. Du kannst zum Beispiel die Preise der Gerichte zeigen und das Guthaben verbergen. Freie Portalhinweise bleiben im Schülermodus ausgeblendet, weil sie weitere Beträge enthalten können.

Unter **Konto → Zugriff und Anmeldung → PIN ändern** gibst du die bisherige PIN und zweimal eine neue fünfstellige PIN ein. Das geht auch bei deaktiviertem Schülermodus. Der Modus und die Freigaben bleiben erhalten.

Nach drei falschen PIN-Eingaben musst du 30 Sekunden warten. Jeder weitere Fehlversuch verlängert die nächste Pause auf 60, 120, 240 und höchstens 300 Sekunden. Die Wartezeit gilt auch nach einem App-Neustart und beim Ändern der PIN. Eine richtige PIN setzt den Zähler zurück.

Die Sperre gilt nur in dieser App. Es gibt keine PIN-Wiederherstellung. Das Löschen der Android-App-Daten entfernt auch die PIN, alle lokalen Pläne und gespeicherten Anmeldungen.

## Ansichten mit Beispieldaten

<p>
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/1.png" width="30%" alt="Heute mit gebuchtem Gericht und zwei Alternativen zum Umbuchen">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/2.png" width="30%" alt="Schülermodus mit Umbuchungen und Preisen ohne Guthaben">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/3.png" width="30%" alt="Symbole für Gerichte auswählen">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/4.png" width="30%" alt="Auswahl der Wochentage">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/5.png" width="30%" alt="Nur gebuchte Gerichte im dunklen Design">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/6.png" width="30%" alt="Startbildschirm mit den Widgets „Heute“ und „Heute und morgen“ für zwei Konten">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/7.png" width="30%" alt="Essenspreise pro Konto einschalten">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/8.png" width="30%" alt="Heute vor der ersten Bestellung im dunklen Design">
</p>

## Im Alltag

- **Planen.** Wische nach links oder rechts, nutze die Pfeile oder springe mit „Heute“ zurück. Samstags und sonntags öffnet sich standardmäßig die Folgewoche. Unter **Wochentage** wählst du die sichtbaren Tage pro Konto aus. Mit **Alle Tage** und **Übernehmen** setzt du die Auswahl zurück. Ausgeblendete Bestellungen bleiben bestehen. Der Wochenplan nennt die betroffenen Tage. Tippe auf den Hinweis, um den Filter anzupassen. „Nur gebucht“ lässt sich zusätzlich einschalten. Die frühere Einstellung für Dienstag wird übernommen.
- **Verfügbarkeit.** Der Plan zeigt buchbare Gerichte sowie bestellte und gelieferte Gerichte. Fehlt bei einer Bestellung der Name des Gerichts, steht dort „Essen gebucht“ oder „Essen geliefert“. An Tagen ohne Angebot siehst du „Kein Essen buchbar“. Mit „Nur gebucht“ steht an Tagen ohne Bestellung „Keine Bestellung“.
- **Gerichte erkennen.** Tippe auf das Herz am Bild für Lieblingsgericht, „Mag ich nicht“ oder neutral. Über das Bild kannst du ein Symbol wählen. Die Emojis unten links am Bild zeigen die Menükennzeichen. Tippe darauf, um alle Bedeutungen zu lesen. Eine Zahl mit Pluszeichen steht für weitere Kennzeichen. Menükennzeichen beruhen auf ausdrücklichen Kürzeln im Speiseplan. Bei einem Kennzeichen für Fleisch oder Fisch entfällt „Vegetarisch“ für das gesamte Gericht. Die Kennzeichen sind keine vollständige Zutatenliste.
- **Heute umbuchen.** Schalte „Nur gebucht“ aus. Tippe auf der blauen Karte beim gewünschten Gericht auf **Umbuchen** und prüfe beide Gerichte vor der Bestätigung.
- **Bestellen.** Prüfe vor dem Bestätigen Konto, Datum und Gericht. Bestellungen, Umbuchungen und Stornos sind verbindlich. Die App prüft die Auswahl unmittelbar vorher und liest danach den Tag erneut. Bei „Status unklar“ die Änderung nicht wiederholen. Prüfe zuerst im Portal, ob die Änderung angekommen ist. Der Hinweis bleibt, bis die App den Tag wieder prüfen konnte.
- **Unvollständige Pläne.** Eine bestätigte Änderung gilt für den betroffenen Tag. Fehlen Angaben zu anderen Buchungen, zeigen Plan und Widgets für diese Tage den letzten bekannten Stand mit „Zuletzt gebucht“. Für diese Tage sind Änderungen erst wieder möglich, wenn meinIBS ihren Stand bestätigt. An anderen, aktuell geprüften Tagen kannst du weiterhin bestellen, umbuchen oder stornieren.
- **Konten wechseln.** Tippe auf den Namen unter „Mahlzeit!“ oder auf das Personensymbol oben rechts. Dort kannst du weitere Konten anmelden und eigene Anzeigenamen vergeben. Ein eigener Name hat Vorrang vor dem vom Portal gelieferten Vornamen und der Anmeldekennung.
- **Archiv nutzen.** Bei der Ersteinrichtung kannst du vergangene Wochen importieren. Vorgeschlagen werden zwölf abgeschlossene Kalenderwochen. Unter „Konto → Archiv“ lässt sich der Import mit demselben Startdatum fortsetzen. Bereits aus dem Portal entfernte Angaben lassen sich nicht rekonstruieren.
- **Offline lesen.** Gespeicherte Pläne zeigen ihren Abrufzeitpunkt. Fehlt die Zeitangabe bei älteren Plänen, erscheint „Stand unbekannt“. Ab 48 Stunden warnen Plan und Widgets vor möglicherweise veralteten Daten. Für Aktualisierungen und Änderungen brauchst du eine Verbindung und ein eigenes meinIBS-Konto. Bei einer vorübergehenden Störung bleibt die gespeicherte Anmeldung erhalten. Versuche es später über „Aktualisieren“ erneut.

## Grenzen

Die App verwendet die interne Schnittstelle von meinIBS. Einrichtungen und Kontotypen können abweichen. Mehrfachbestellungen und nicht eindeutig zuordenbare Menüs sind für Änderungen gesperrt. Bewertungen und eigene Symbole bleiben auf dem Gerät. Eine Übernahme aus der Datenbank der Web-App ist nicht enthalten.

## Entwicklung

Mit JDK 17, Android SDK Platform 35, Build Tools 35.0.0 und gesetztem `ANDROID_HOME` im Projektverzeichnis ausführen

```sh
./gradlew testDebugUnitTest checkFdroidMetadata assembleDebug
```

Der erste Build lädt Abhängigkeiten. Zugangsdaten sind dafür nicht erforderlich. Weitere Hinweise zu Gerätetests und reproduzierbaren Builds stehen in der [Bauanleitung](BUILD.md).

## Lizenz

Der eigene Quellcode, die Menüillustrationen und das App-Symbol stehen unter [GPL-3.0-or-later](LICENSE). Die App wird ohne Gewährleistung bereitgestellt. Für externe Komponenten gelten deren eigene [Lizenzhinweise](NOTICE.md).
