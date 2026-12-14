# Release von Mensaplan

## Nächster Stand

| Merkmal | Wert |
|---|---|
| Name | Mensaplan |
| Paket | `org.mensaplan.app` |
| Version | `1.0.5` |
| Versionscode | `17` |
| Vorgesehener Tag | `v1.0.5` |
| Lizenz | GPL-3.0-or-later |
| Mindestversion | Android 8.0, API 26 |

Änderungstexte für Version 1.0.5 auf [Deutsch](fastlane/metadata/android/de-DE/changelogs/17.txt) und [Englisch](fastlane/metadata/android/en-US/changelogs/17.txt). Künftig den Versionscode bei jeder Ausgabe erhöhen, die Versionsnummer in `build.gradle.kts` aktualisieren und je öffentlicher Version eine Datei mit dem Versionscode als Namen ergänzen. Alte öffentliche Texte beibehalten.

## Entwurf für die Versionshinweise

Mit dem Schülermodus können Kinder im Wochenplan nachsehen, was bestellt ist, und ihre Favoriten und Symbole ändern. Bestellungen sind gesperrt, Guthaben und Preise ausgeblendet. Unter **Konto** lässt sich der Modus mit einer fünfstelligen PIN einrichten. Zum Ausschalten reicht die PIN beim Öffnen des Kontomenüs.

Das Guthaben bleibt beim Scrollen links neben **Konto** sichtbar. Unter **Konto** findest du jetzt auch Archiv, Anleitung und Erscheinungsbild. Eine gesperrte Menülinie ohne Bestellung und mit Menge null blockiert andere verfügbare Gerichte nicht mehr. Das betrifft auch Dienstage.

## Bauen und prüfen

JDK 17, Android SDK Platform 35 und Build Tools 35.0.0 verwenden. Den SDK-Pfad über `ANDROID_HOME` angeben. Der Gradle Wrapper lädt Gradle 8.13 mit festgelegter Prüfsumme. Kein Schlüssel und keine Anmeldung erforderlich.

```sh
./gradlew clean check lintRelease checkFdroidMetadata assembleRelease
./gradlew assembleDebug assembleDebugAndroidTest
```

Die unsignierte Ausgabe liegt in `build/outputs/apk/release/Mensaplan-release-unsigned.apk`. Die Debug-APK ist ausschließlich zum Testen bestimmt. Für die Gerätetests nur einen leeren Testemulator verbinden und `./gradlew connectedDebugAndroidTest` verwenden. Der Test für das Store-Symbol schreibt eine PNG-Datei in den Cache des Testgeräts.

## Vor der Freigabe

- [ ] Freigabe für die Nutzung der internen Schnittstelle und Nutzungsbedingungen des Portals klären. Der Client ist unabhängig von meinIBS.
- [ ] Auf einem Gerät ohne Google-Dienste Anmeldung, Neustart, Kontowechsel, Archiv und Löschen prüfen. Verbindliche Umbuchungen nur mit ausdrücklicher Freigabe kontrollieren. Die automatisierten Tests verwenden dafür einen lokalen Testserver.
- [ ] Quellcode veröffentlichen, Fehlerberichte über GitHub Issues ermöglichen und Paket-ID vor der Einreichung erneut prüfen.
- [x] Eigene Signatur für GitHub und reproduzierbare Builds bei F-Droid gewählt.
- [ ] Schlüssel und Passwort getrennt außerhalb des Repositories sichern. Die Signatur aller künftigen Versionen gegen den ersten Zertifikatsfingerabdruck prüfen.
- [x] Installation und Update im Testemulator mit gleicher Signatur geprüft.

## GitHub und Signatur

Pro Release genau eine signierte APK unter `Mensaplan-<Version>.apk` veröffentlichen. GitHub und F-Droid verwenden dieselbe Datei. Die folgenden Befehle zeigen Version 1.0.5 mit Android Build Tools 35.0.0. Für spätere Releases die Version anpassen.

Beim Signieren mit `--alignment-preserved true` die ZIP-Ausrichtung beibehalten. Andernfalls kann die F-Droid-Signaturübernahme selbst bei identischen unsignierten Builds fehlschlagen. Die APK vor der Signatur nicht neu packen. Keine Schlüssel oder Passwörter in Git, CI-Protokolle oder Release-Dateien aufnehmen.

```sh
tools="$ANDROID_HOME/build-tools/35.0.0"
apk=build/outputs/apk/release/Mensaplan-release-unsigned.apk
out=build/distributions/Mensaplan-1.0.5.apk
mkdir -p build/distributions
"$tools/zipalign" -c -P 16 4 "$apk"
"$tools/apksigner" sign --ks "$KEYSTORE" --ks-key-alias mensaplan --alignment-preserved true --v4-signing-enabled false --out "$out" "$apk"
"$tools/apksigner" verify --verbose --print-certs "$out"
(cd build/distributions && sha256sum Mensaplan-1.0.5.apk > Mensaplan-1.0.5.apk.sha256)
```

Zum Tag `v1.0.5` die signierte APK, ihre Prüfsumme und den Zertifikatsfingerabdruck veröffentlichen. F-Droid kann die Signatur erst nach erfolgreichem [Vergleich mit der veröffentlichten APK](https://f-droid.org/en/docs/Reproducible_Builds/) übernehmen. Der private Schlüssel verbleibt lokal.

Eine vorhandene Debug-Installation hat eine andere Signatur. Eine Deinstallation kann lokale Archive und Bewertungen löschen. Vor dem Wechsel sichern und nicht ungefragt deinstallieren.
- [ ] Für F-Droid mit dem Team die Kennzeichnungen für die Abhängigkeit von meinIBS klären. Den Build aus dem veröffentlichten Quellstand in fdroiddata prüfen.

## F-Droid

Die deutschen und englischen Store-Texte, Screenshots und Versionshinweise stehen unter [fastlane/metadata/android](fastlane/metadata/android/). Die App selbst ist deutschsprachig. Nur die Offline-Demo auf einem separaten, leeren Emulator fotografieren. Die Bilder beider Sprachordner bei Änderungen gemeinsam aktualisieren. Für beide Sprachen den Changelog nach dem Versionscode benennen.

### Reihenfolge für die erste Veröffentlichung

1. Den freigegebenen Quellstand auf GitHub veröffentlichen. Vor dem Tag prüfen, dass der Commit zum getesteten Build passt. Den Tag `v1.0.5` auf genau diesem Commit anlegen und pushen.
2. Im öffentlichen [GitHub-Release](https://github.com/MadEyez/mensaplan-android/releases) zum Tag die signierte `Mensaplan-1.0.5.apk`, ihre SHA-256-Datei und den öffentlichen Zertifikatsfingerabdruck anbieten. Die APK muss unter der in Binaries angegebenen Adresse erreichbar sein.
3. Die [Aufnahmeregeln](https://f-droid.org/en/docs/Inclusion_Policy/) prüfen. In der Regel werden sechs Monate aktive öffentliche Entwicklung erwartet. Eine Ausnahme etwa bei nachweisbarer Nutzung im Merge Request belegen. Die interne Schnittstelle und die Bindung an meinIBS offenlegen.
4. Im [fdroiddata-Fork](https://gitlab.com/fdroid/fdroiddata/-/blob/master/CONTRIBUTING.md) einen eigenen Branch von master erstellen. Nur die folgende Datei als `metadata/org.mensaplan.app.yml` einreichen. Platzhalter durch die Ausgabe von `git rev-parse 'v1.0.5^{commit}'` ersetzen. Die Fastlane-Dateien bleiben im Android-Projekt. Die Kennzeichnungen sind Vorschläge zur Prüfung durch das F-Droid-Team.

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
  - versionName: 1.0.5
    versionCode: 17
    commit: <Commit des Release-Tags>
    gradle:
      - yes

AllowedAPKSigningKeys: ef465b73ed9beac8cd5ff4b3d40a4902b60a8f44e147e3f161d5d851ebbbc415

AutoUpdateMode: Version
UpdateCheckMode: Tags ^v[0-9]+\.[0-9]+\.[0-9]+$
CurrentVersion: 1.0.5
CurrentVersionCode: 17
```

Im Fork die Datei mit `fdroid rewritemeta org.mensaplan.app` im Format der aktuellen F-Droid-CI speichern. Der Formatierer kann ein Leerzeichen nach `Binaries:` vor dem Zeilenumbruch setzen. Anschließend `fdroid lint org.mensaplan.app` und `fdroid build -v -l org.mensaplan.app:17` prüfen. Erst nach erfolgreicher Pipeline den Merge Request stellen. Die automatische Aktualisierung berücksichtigt stabile Tags wie `v1.0.6`. Dazu den Versionscode erhöhen, die neue Version im Gradle-Projekt und in beiden Changelogs pflegen und die signierte APK zum Tag bereitstellen.

[Build-Metadaten](https://f-droid.org/en/docs/Build_Metadata_Reference/) · [Kennzeichnungen](https://f-droid.org/en/docs/Anti-Features/)
