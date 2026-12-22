# Mahlzeit für Android bauen

Du benötigst JDK 17, Android SDK Platform 35 und Android SDK Build Tools 35.0.0.
Setze `ANDROID_HOME` auf das SDK-Verzeichnis. Führe die Befehle im Projektstamm aus.
Der Gradle-Wrapper lädt beim ersten Aufruf Gradle und die benötigten Abhängigkeiten.

## Debug-App und Tests

```sh
./gradlew testDebugUnitTest checkFdroidMetadata assembleDebug
```

Die APK liegt unter `build/outputs/apk/debug/Mensaplan-debug.apk`.
Der technische Dateiname bleibt für den bisherigen F-Droid-Downloadpfad bei `Mensaplan`. Der App-Name ist seit Version 1.1.0 „Mahlzeit“. Die Paket-ID bleibt `org.mensaplan.app`.
Für Gerätetests einen leeren Testemulator starten und mit `adb devices` prüfen,
dass nur dieser Emulator verbunden ist. Dann die Tests ausführen.

```sh
./gradlew connectedDebugAndroidTest
```

## Reproduzierbaren Build prüfen

Unter Linux im sauberen Git-Arbeitsverzeichnis den gewünschten Commit auschecken
und das Prüfskript ohne Argumente starten. Dafür ist kein Signaturschlüssel nötig.

```sh
./scripts/release.sh
```

Das Skript baut denselben Commit zweimal in getrennten temporären Verzeichnissen,
führt Tests und Lint aus und prüft die F-Droid-Metadaten. Es vergleicht die
unsignierten APKs byteweise und prüft Paketnamen und Version. Bei Erfolg gibt es
den Commit und die SHA-256-Prüfsumme der unsignierten APK aus. Die temporären
Builds werden anschließend gelöscht.

Die signierte APK einer Veröffentlichung hat durch die Signatur eine andere Prüfsumme.
