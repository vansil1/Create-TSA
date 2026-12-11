# Create: Train Signals and Announcements
Starter 0.1.0 — Minecraft 1.21.1, Java 21, NeoForge, Create 6.0.10.

1. ZIP entpacken und den Ordner Create-TSA in IntelliJ öffnen.
2. Gradle JVM auf Java 21 setzen.
3. Ein offizieller Gradle Wrapper ist nicht enthalten. Kopiere gradlew, gradlew.bat und den kompletten Ordner gradle/wrapper aus dem offiziellen MDK (https://github.com/NeoForgeMDKs/MDK-1.21.1-ModDevGradle) in den Projektordner. Alternativ nutze eine passende lokale Gradle-Installation.
4. Gradle neu laden und runClient starten (Windows: .\gradlew.bat runClient).
5. Prüfe, ob Create und Create TSA in der Modliste stehen.

Dies ist das Grundprojekt, noch ohne Abfahrtserkennung und Soundregistrierung. Es wurde nicht kompiliert oder in Minecraft getestet. Die eigene OGG-Datei kommt später in src/main/resources/assets/create_tsa/sounds/departure.ogg.

Quellen: https://wiki.createmod.net/developers/depend-on-create/neoforge-1.21.1 und https://github.com/NeoForgeMDKs/MDK-1.21.1-ModDevGradle.
