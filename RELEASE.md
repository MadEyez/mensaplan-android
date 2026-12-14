# Release von Mensaplan

## Erster öffentlicher Stand

| Merkmal | Wert |
|---|---|
| Name | Mensaplan |
| Paket | `org.mensaplan.app` |
| Version | `1.0.1` |
| Versionscode | `13` |
| Vorgesehener Tag | `v1.0.1` |
| Lizenz | GPL-3.0-or-later |
| Mindestversion | Android 8.0, API 26 |

Die Codes 1 bis 12 waren interne Teststände. Für den ersten öffentlichen Stand gibt es einen [Änderungstext](fastlane/metadata/android/de-DE/changelogs/13.txt). Künftig den Versionscode bei jeder Ausgabe erhöhen, die Versionsnummer in `build.gradle.kts` aktualisieren und je öffentlicher Version eine Datei mit dem Versionscode als Namen ergänzen. Alte öffentliche Texte beibehalten.

## Bauen und prüfen

JDK 17, Android SDK Platform 35 und Build Tools 35.0.0 verwenden. Den SDK-Pfad über `ANDROID_HOME` angeben. Der Gradle Wrapper lädt Gradle 8.13 mit festgelegter Prüfsumme. Kein Schlüssel und keine Anmeldung erforderlich.

```sh
./gradlew check lintRelease checkFdroidMetadata assembleRelease
./gradlew assembleDebug assembleDebugAndroidTest
```

Die unsignierte Ausgabe liegt in `build/outputs/apk/release/Mensaplan-release-unsigned.apk`. Die Debug-APK ist ausschließlich zum Testen bestimmt. Für die Gerätetests nur einen leeren Testemulator verbinden und `./gradlew connectedDebugAndroidTest` verwenden. Der Test für das Store-Symbol schreibt eine PNG-Datei in den Cache des Testgeräts.

## Vor der Freigabe

- [ ] Freigabe für die Nutzung der internen Schnittstelle und Nutzungsbedingungen des Portals klären. Der Client ist unabhängig von meinIBS.
- [ ] Auf einem Gerät ohne Google-Dienste Anmeldung, Neustart, Kontowechsel, Archiv und Löschen prüfen. Verbindliche Umbuchungen nur mit ausdrücklicher Freigabe kontrollieren. Die automatisierten Tests verwenden dafür einen lokalen Testserver.
- [ ] Öffentliche Quelladresse und Kontakt für Fehlerberichte einrichten. Paket-ID vor Erstveröffentlichung auf Kollisionen prüfen.
- [x] Eigene Signatur für GitHub und reproduzierbare Builds bei F-Droid gewählt.
- [ ] Schlüssel und Passwort getrennt außerhalb des Repositories sichern. Die Signatur aller künftigen Versionen gegen den ersten Zertifikatsfingerabdruck prüfen.
- [ ] Installation und Update mit gleicher Signatur testen. Erst danach geprüften Stand markieren und veröffentlichen.

## GitHub und Signatur

Die Datei `Mensaplan-1.0.1.apk` für GitHub mit Android Build Tools 35.0.0 lokal signieren. Die APK vor der Signatur nicht neu packen. Keine Schlüssel oder Passwörter in Git, CI-Protokolle oder Release-Dateien aufnehmen.

```sh
tools="$ANDROID_HOME/build-tools/35.0.0"
apk=build/outputs/apk/release/Mensaplan-release-unsigned.apk
out=build/distributions/Mensaplan-1.0.1.apk
mkdir -p build/distributions
"$tools/zipalign" -c -P 16 4 "$apk"
"$tools/apksigner" sign --ks "$KEYSTORE" --ks-key-alias mensaplan --v4-signing-enabled false --out "$out" "$apk"
"$tools/apksigner" verify --verbose --print-certs "$out"
(cd build/distributions && sha256sum Mensaplan-1.0.1.apk > Mensaplan-1.0.1.apk.sha256)
```

Zum Tag `v1.0.1` die signierte APK, ihre Prüfsumme und den Zertifikatsfingerabdruck veröffentlichen. F-Droid kann die Signatur erst nach erfolgreichem [Vergleich mit der veröffentlichten APK](https://f-droid.org/en/docs/Reproducible_Builds/) übernehmen. Der private Schlüssel verbleibt lokal.

Eine vorhandene Debug-Installation hat eine andere Signatur. Eine Deinstallation kann lokale Archive und Bewertungen löschen. Vor dem Wechsel sichern und nicht ungefragt deinstallieren.
- [ ] Für F-Droid mit dem Team die Kennzeichnungen für die Abhängigkeit von meinIBS klären. Den Build aus dem veröffentlichten Quellstand in fdroiddata prüfen.

## F-Droid

Die Beschreibung, Screenshots und Versionshinweise stehen unter [fastlane/metadata/android/de-DE](fastlane/metadata/android/de-DE/). Nur die Offline-Demo auf einem separaten, leeren Emulator fotografieren. Keine Konten anmelden. Statusleiste und Benachrichtigungen vor der Aufnahme kontrollieren.

Als Ausgangspunkt für `metadata/org.mensaplan.app.yml` in einem Fork von fdroiddata dient folgender Entwurf. Die Platzhalter erst nach Einrichtung des öffentlichen Repositories ersetzen. Der Build erfolgt im Projektstamm.

```yaml
Categories:
  - Diet
License: GPL-3.0-or-later
SourceCode: https://github.com/MadEyez/mensaplan-android
IssueTracker: https://github.com/MadEyez/mensaplan-android/issues
AllowedAPKSigningKeys: ef465b73ed9beac8cd5ff4b3d40a4902b60a8f44e147e3f161d5d851ebbbc415
Binaries: https://github.com/MadEyez/mensaplan-android/releases/download/v%v/Mensaplan-%v.apk
RepoType: git
Repo: https://github.com/MadEyez/mensaplan-android.git

Builds:
  - versionName: 1.0.1
    versionCode: 13
    commit: <vollständiger Commit des Tags v1.0.1>
    gradle:
      - yes

AutoUpdateMode: None
UpdateCheckMode: None
CurrentVersion: 1.0.1
CurrentVersionCode: 13
```

Vor dem Einreichen im fdroiddata-Fork `fdroid lint org.mensaplan.app` und `fdroid build org.mensaplan.app:13` ausführen. Die manuelle Versionspflege kann später durch eine Prüfung stabiler Tags ersetzt werden.

[Aufnahmeregeln](https://f-droid.org/en/docs/Inclusion_Policy/) · [Build-Metadaten](https://f-droid.org/en/docs/Build_Metadata_Reference/) · [Kennzeichnungen](https://f-droid.org/en/docs/Anti-Features/)
