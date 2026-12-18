# Release von Mensaplan

## Nächster Stand

| Merkmal | Wert |
|---|---|
| Name | Mensaplan |
| Paket | `org.mensaplan.app` |
| Version | `1.0.9` |
| Versionscode | `21` |
| Vorgesehener Tag | `v1.0.9` |
| Lizenz | GPL-3.0-or-later |
| Mindestversion | Android 8.0, API 26 |

Änderungstexte für Version 1.0.9 auf [Deutsch](fastlane/metadata/android/de-DE/changelogs/21.txt) und [Englisch](fastlane/metadata/android/en-US/changelogs/21.txt). Künftig den Versionscode bei jeder Ausgabe erhöhen, die Versionsnummer in `build.gradle.kts` aktualisieren und je öffentlicher Version eine Datei mit dem Versionscode als Namen ergänzen. Alte öffentliche Texte beibehalten.

## Entwurf für die Versionshinweise

• Wähle die sichtbaren Wochentage für jedes Konto. Deine bisherige Dienstagseinstellung bleibt erhalten.
• Im Schülermodus sperrt sich das Kontomenü beim Verlassen der App wieder.
• Nach der Demo kommst du zurück zum vorherigen Offline-Plan.
• Bei großer Schrift steht der Name unter dem Titel.

## Bauen und prüfen

JDK 17, Android SDK Platform 35 und Build Tools 35.0.0 verwenden. Den SDK-Pfad über `ANDROID_HOME` angeben. Der Gradle Wrapper lädt Gradle 8.13 mit festgelegter Prüfsumme. Kein Schlüssel und keine Anmeldung erforderlich.

```sh
./scripts/release.sh
./gradlew assembleDebug assembleDebugAndroidTest
```

Die temporären Vergleichsbuilds werden nach der Prüfung entfernt. Die Debug-APK ist ausschließlich zum Testen bestimmt. Für die Gerätetests nur einen leeren Testemulator verbinden und `./gradlew connectedDebugAndroidTest` verwenden. Der Test für das Store-Symbol schreibt eine PNG-Datei in den Cache des Testgeräts.

## Vor der Freigabe

- [ ] Freigabe für die Nutzung der internen Schnittstelle und Nutzungsbedingungen des Portals klären. Der Client ist unabhängig von meinIBS.
- [ ] Auf einem Gerät ohne Google-Dienste Anmeldung, Neustart, Kontowechsel, Archiv und Löschen prüfen. Verbindliche Umbuchungen nur mit ausdrücklicher Freigabe kontrollieren. Die automatisierten Tests verwenden dafür einen lokalen Testserver.
- [ ] Quellcode veröffentlichen, Fehlerberichte über GitHub Issues ermöglichen und Paket-ID vor der Einreichung erneut prüfen.
- [x] Eigene Signatur für GitHub und reproduzierbare Builds bei F-Droid gewählt.
- [ ] Schlüssel und Passwort getrennt außerhalb des Repositories sichern. Die Signatur aller künftigen Versionen gegen den ersten Zertifikatsfingerabdruck prüfen.
- [x] Installation und Update im Testemulator mit gleicher Signatur geprüft.

## GitHub und Signatur

Pro Release genau eine signierte APK unter `Mensaplan-<Version>.apk` veröffentlichen. GitHub und F-Droid verwenden dieselbe Datei. Für jede Veröffentlichung auf einem sauberen Git-Stand den folgenden Befehl ausführen. ANDROID_HOME und KEYSTORE müssen auf das Android-SDK und die externe Schlüsseldatei verweisen.

```sh
./scripts/release.sh --sign
```

Das Skript baut denselben Commit zweimal in leeren Verzeichnissen ohne Gradle-Build-Cache. Es prüft Tests, Lint, Metadaten, Paket, Version und ZIP-Ausrichtung. Nur bei bytegleichen APKs signiert es mit erhaltener Ausrichtung und prüft das Zertifikat. Das Passwort am Prompt eingeben. Nur die geprüfte Ausgabe unter `build/distributions/` verwenden. Bei einem Fehler die Veröffentlichung abbrechen. Keine APK einer veröffentlichten Version ersetzen.

Den ausgegebenen Commit taggen und die SHA-256-Prüfsumme und den Zertifikatsfingerabdruck im Release-Text angeben. Den Download mit der lokalen Datei vergleichen. Bei offenem F-Droid-MR den bisherigen Build ersetzen und die Pipeline einschließlich APK-Prüfung abwarten.

Eine vorhandene Debug-Installation hat eine andere Signatur. Eine Deinstallation kann lokale Archive und Bewertungen löschen. Vor dem Wechsel sichern und nicht ungefragt deinstallieren.
- [ ] Für F-Droid mit dem Team die Kennzeichnungen für die Abhängigkeit von meinIBS klären. Den Build aus dem veröffentlichten Quellstand in fdroiddata prüfen.

## F-Droid

Die deutschen und englischen Store-Texte, Screenshots und Versionshinweise stehen unter [fastlane/metadata/android](fastlane/metadata/android/). Die App selbst ist deutschsprachig. Nur die Offline-Demo auf einem separaten, leeren Emulator fotografieren. Die Bilder beider Sprachordner bei Änderungen gemeinsam aktualisieren. Für beide Sprachen den Changelog nach dem Versionscode benennen.

### Reihenfolge für die erste Veröffentlichung

1. Den freigegebenen Quellstand auf GitHub veröffentlichen. Vor dem Tag prüfen, dass der Commit zum getesteten Build passt. Den Tag `v1.0.9` auf genau diesem Commit anlegen und pushen.
2. Im öffentlichen [GitHub-Release](https://github.com/MadEyez/mensaplan-android/releases) zum Tag die signierte `Mensaplan-1.0.9.apk`, ihre SHA-256-Prüfsumme im Text und den öffentlichen Zertifikatsfingerabdruck anbieten. Die APK muss unter der in Binaries angegebenen Adresse erreichbar sein.
3. Die [Aufnahmeregeln](https://f-droid.org/en/docs/Inclusion_Policy/) prüfen. In der Regel werden sechs Monate aktive öffentliche Entwicklung erwartet. Eine Ausnahme etwa bei nachweisbarer Nutzung im Merge Request belegen. Die interne Schnittstelle und die Bindung an meinIBS offenlegen.
4. Im [fdroiddata-Fork](https://gitlab.com/fdroid/fdroiddata/-/blob/master/CONTRIBUTING.md) einen eigenen Branch von master erstellen. Nur die folgende Datei als `metadata/org.mensaplan.app.yml` einreichen. Platzhalter durch die Ausgabe von `git rev-parse 'v1.0.9^{commit}'` ersetzen. Die Fastlane-Dateien bleiben im Android-Projekt. Die Kennzeichnungen sind Vorschläge zur Prüfung durch das F-Droid-Team.

```yaml
AntiFeatures:
  NonFreeNet:
    en-US: Orders and account information depend on the proprietary meinIBS service.
  TetheredNet:
    en-US: The app connects to meinibs.de and cannot use another server.
Categories:
  - Diet
License: GPL-3.0-or-later
AuthorName: MadEyez
SourceCode: https://github.com/MadEyez/mensaplan-android
IssueTracker: https://github.com/MadEyez/mensaplan-android/issues
Changelog: https://github.com/MadEyez/mensaplan-android/releases

AutoName: Mensaplan

RepoType: git
Repo: https://github.com/MadEyez/mensaplan-android.git
Binaries: https://github.com/MadEyez/mensaplan-android/releases/download/v%v/Mensaplan-%v.apk

Builds:
  - versionName: 1.0.9
    versionCode: 21
    commit: <Commit des Release-Tags>
    gradle:
      - yes

AllowedAPKSigningKeys: ef465b73ed9beac8cd5ff4b3d40a4902b60a8f44e147e3f161d5d851ebbbc415

AutoUpdateMode: Version
UpdateCheckMode: Tags ^v[0-9]+\.[0-9]+\.[0-9]+$
CurrentVersion: 1.0.9
CurrentVersionCode: 21
```

Im Fork die Datei mit `fdroid rewritemeta org.mensaplan.app` im Format der aktuellen F-Droid-CI speichern. Der Formatierer kann ein Leerzeichen nach `Binaries:` vor dem Zeilenumbruch setzen. Anschließend `fdroid lint org.mensaplan.app` und `fdroid build -v -l org.mensaplan.app:21` prüfen. Erst nach erfolgreicher Pipeline den Merge Request stellen. Die automatische Aktualisierung berücksichtigt stabile Tags wie `v1.0.9`. Dazu den Versionscode erhöhen, die neue Version im Gradle-Projekt und in beiden Changelogs pflegen und die signierte APK zum Tag bereitstellen.

[Build-Metadaten](https://f-droid.org/en/docs/Build_Metadata_Reference/) · [Kennzeichnungen](https://f-droid.org/en/docs/Anti-Features/)
