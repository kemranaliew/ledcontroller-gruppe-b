# LedController
# Dokumentation von Kemran, Marcel und Daniel   
# LEDController – Gruppe B

Java-Konsolenanwendung zur Abfrage und Steuerung der LED-Wall im Rahmen der Lehrveranstaltung Softwareentwicklung.

Unser Projekt gehört zur **Gruppe B**. Laut Gruppenzuordnung auf der LED-Wall sind uns die **LEDs 9 bis 16** zugeordnet. Der Code ermittelt die Gruppen-LEDs anhand der API-Antwort und filtert nach `groupByGroup.name == "B"`.

## Voraussetzungen

- Java Development Kit **21**
- Maven
- Eine Internetverbindung für Zugriffe auf den LED-Server
- Ein gültiger API-Schlüssel der Gruppe B für Schreibzugriffe

Die Abhängigkeiten JUnit, Mockito und `org.json` werden über `ledController/pom.xml` eingebunden.

## Projekt starten

1. Das Projekt in IntelliJ IDEA öffnen und `ledController/pom.xml` als Maven-Projekt laden.
2. Java 21 als Projekt-SDK einstellen.
3. In `ApiServiceImpl.java` bei `GROUP_KEY` den gültigen Gruppenschlüssel konfigurieren. Dieser wird als HTTP-Header `X-LED-Group-Key` übertragen.
4. Die Methode `main()` in `Main.java` starten.
5. Einen der unten beschriebenen Befehle in der Konsole eingeben.

Die Gruppenauswahl erfolgt in `LedControllerImpl.java` über `GROUP_NAME = "B"`. Gruppenname und API-Schlüssel erfüllen unterschiedliche Aufgaben: Der Gruppenname filtert die LEDs, der Schlüssel berechtigt zum Schreiben.

## Konsolenbefehle

| Befehl | Funktion | Weitere Eingaben |
| --- | --- | --- |
| `demo` | Zeigt ID und Farbe der ersten LED aus der allgemeinen API-Antwort. | Keine |
| `groupstatus` | Zeigt Zustand und Farbe aller LEDs der Gruppe B. | Keine |
| `status` | Fragt den Zustand und die Farbe einer einzelnen LED ab. | LED-ID |
| `setled` | Setzt die Farbe einer LED und schaltet sie ein. | LED-ID und Farbe |
| `alloff` | Schaltet alle LEDs der Gruppe B aus. | Keine |
| `spinningled` | Startet das Lauflicht für die LEDs der Gruppe B. | Farbe und Anzahl der Runden |
| `exit` | Beendet das Programm. | Keine |

Farben werden als Hex-Wert in der Form `#RGB` oder `#RRGGBB` eingegeben, beispielsweise `#f00` oder `#ff0000` für Rot. LED-IDs und Rundenanzahl müssen positive ganze Zahlen sein. Schreibzugriffe auf fremde Gruppen werden vom Server abgewiesen.

### Beispiel: Einzelne LED einschalten

```text
setled
Which LED?
13
Which color?
#f00
LED color set!
```

### Beispiel: LED-Status abfragen

```text
status
Please specify LED ID:
13
LED 13 is currently on. Color: #f00.
```

Die Farbausgabe entspricht der vom Server zurückgegebenen Schreibweise.

### Beispiel: Lauflicht starten

```text
spinningled
Which color?
#f00
How many turns?
3
Starting SpinningLed effect...
SpinningLed effect finished.
```

## Ablauf des Lauflichts

1. Die LEDs der Gruppe B werden abgefragt und ausgeschaltet.
2. Die erste LED wird mit der gewählten Farbe eingeschaltet.
3. Nach einer Sekunde wird diese LED ausgeschaltet und die nächste eingeschaltet.
4. Sobald jede Gruppen-LED einmal geleuchtet hat, ist eine Runde abgeschlossen.
5. Der Ablauf wird für die eingegebene Anzahl an Runden wiederholt.
6. Am Ende werden alle Gruppen-LEDs nochmals ausgeschaltet.

Die Reihenfolge entspricht der Reihenfolge der LEDs in der API-Antwort. Zur Wartezeit von einer Sekunde pro LED kommt die Dauer der HTTP-Anfragen hinzu. Während des Lauflichts wartet die Konsole auf dessen Abschluss.

Auch bei einem Fehler oder einer Unterbrechung versucht das Programm, alle Gruppen-LEDs auszuschalten. Beim Ausschalten bleibt die zuletzt bekannte Farbe erhalten.

## Aufbau des Programms

Die Java-Dateien befinden sich unter `ledController/src/main/java/at/edu/c02/ledcontroller/`.

| Datei | Aufgabe |
| --- | --- |
| `ApiService.java` | Definiert die API-Methoden `getLights()`, `getLight(id)` und `setLight(id, color, state)`. |
| `ApiServiceImpl.java` | Führt HTTP-Anfragen aus und verarbeitet JSON-Daten. Die GET-Abfragen verwenden die gemeinsame Hilfsmethode `getRequest()`. |
| `LedController.java` | Definiert die Funktionen zur Statusabfrage und LED-Steuerung. |
| `LedControllerImpl.java` | Enthält Gruppenfilter, Eingabeprüfungen, Ausschalten und Lauflicht. |
| `Main.java` | Liest Konsoleneingaben, ruft den Controller auf und gibt Ergebnisse oder Fehlermeldungen aus. |

Der `ApiService` wird dem Controller über den Konstruktor übergeben. Dadurch kann er in Unit-Tests durch einen Mock ersetzt werden.

## Verwendete API

Basisadresse: [LED-Server](https://campus02-led-server.vercel.app/api/rest)

| HTTP-Methode | Endpunkt | Zweck |
| --- | --- | --- |
| `GET` | `/getLights` | Alle LEDs abfragen. |
| `GET` | `/lights/{id}` | Eine bestimmte LED abfragen. |
| `PUT` | `/setLight` | Farbe und Zustand einer LED setzen. |

Beispiel für den JSON-Body beim Einschalten von LED 13:

```json
{
  "id": 13,
  "color": "#f00",
  "state": true
}
```

Beim **Schreiben** heißt das Zustandsfeld `state`. In der Antwort beim **Lesen** heißt es `on`. Die Leseantworten enthalten ein `lights`-Array; das gilt auch für die Einzelabfrage.

## Tests ausführen

Die Testdateien liegen unter `ledController/src/test/java/at/edu/c02/ledcontroller/`.

### Unit-Tests

Im Hauptordner des Repositorys ausführen:

```bash
mvn --batch-mode -f ledController/pom.xml test
```

Die Controller-Tests verwenden JUnit und einen gemockten `ApiService`. Sie senden keine Anfragen an den tatsächlichen LED-Server. Geprüft werden unter anderem:

- Die Auswahl ausschließlich der LEDs aus Gruppe B.
- Die Einzelabfrage und der Fall einer nicht gefundenen LED.
- Das Ausschalten ausschließlich der Gruppen-LEDs.
- Die Reihenfolge der Schaltvorgänge beim Lauflicht über zwei vollständige Runden.

Im Lauflicht-Test wird `pause()` überschrieben, damit der Test keine echten Wartezeiten benötigt.

### End-to-End-Test am echten Server

Die Methode `setLightEndToEnd()` in `LedControllerTest.java` ist bei normalen Testläufen deaktiviert. Sie wird mit `-Dled.e2e=true` aktiviert:

```bash
mvn --batch-mode -f ledController/pom.xml "-Dtest=LedControllerTest#setLightEndToEnd" "-Dled.e2e=true" test
```

Voraussetzung ist ein gültiger Gruppenschlüssel in `ApiServiceImpl.java`.

Der Test liest den bisherigen Zustand von LED 13 und prüft deren Zugehörigkeit zur Gruppe B. Anschließend setzt er eine andere Farbe, schaltet die LED ein und kontrolliert den Zustand mit einer erneuten Abfrage. Zum Abschluss versucht er, den ursprünglichen Zustand wiederherzustellen.

### Projekt vollständig bauen und prüfen

```bash
mvn --batch-mode -f ledController/pom.xml clean verify
```

## Häufige Fehler

| Meldung oder HTTP-Status | Prüfung |
| --- | --- |
| `401` | Den API-Schlüssel und den Header `X-LED-Group-Key` prüfen. |
| `403` | Prüfen, ob die LED zur eigenen Gruppe B gehört. |
| `405` | Die HTTP-Methode prüfen; `/setLight` erwartet `PUT`. |
| Ungültige Farbe | Eine Hex-Farbe wie `#f00` oder `#ff0000` verwenden. |
| Ungültige ID oder Rundenanzahl | Eine positive ganze Zahl eingeben. |

## Dokumentation Übung 3

In Übung 3 wurde der Gruppenschlüssel aus dem Quellcode ausgelagert und die Anwendung um den Effekt `SpinningWheel` erweitert.

### Story 3.1 – Secrets

Der Gruppenschlüssel wird in der lokalen Datei `secret.txt` gespeichert. Diese liegt direkt neben `README.md` im Hauptordner des Repositorys und enthält nur den Schlüssel in einer Zeile.

Die `.gitignore` im Hauptordner enthält folgenden Eintrag:

```gitignore
secret.txt
```

In `ApiServiceImpl` wurde die Konstante mit dem fest eingetragenen Schlüssel entfernt. Die Methode `readGroupKey(...)` liest den Schlüssel als UTF-8-Text aus der Datei. Der Dateipfad funktioniert beim Start im Hauptordner des Repositorys und im Unterordner `ledController`.

Der Schlüssel wird erst bei einem Schreibzugriff eingelesen und im HTTP-Header `X-LED-Group-Key` übertragen. Programmstart, reine Statusabfragen und normale Unit-Tests benötigen deshalb keine echte Schlüsseldatei. Eine fehlende, leere oder ungültige Datei führt zu einer verständlichen Fehlermeldung, die den Schlüssel nicht ausgibt.

Wurde ein Schlüssel bereits öffentlich eingecheckt, muss er gemäß Aufgabenstellung durch die Lehrenden ausgetauscht werden. Das Entfernen aus dem aktuellen Quellcode löscht ihn nicht aus früheren Commits.

### Story 3.2 – Spinning Wheel

Das Interface `LedController` und die Implementierung `LedControllerImpl` wurden um die Methode `spinningWheel(int steps)` erweitert.

Der Effekt liest zuerst die aktuellen LEDs der Gruppe B. Ihre IDs, Farben und Ein-/Aus-Zustände werden getrennt gespeichert. Die Reihenfolge aus `getGroupLeds()` wird als Kreis behandelt.

Vor jedem Schritt wartet das Programm eine Sekunde. Danach werden die gespeicherten Zustände um eine Position weitergeschoben: Der letzte Zustand wandert an die erste Position. Farbe und Ein-/Aus-Zustand werden gemeinsam übertragen; die IDs bleiben den jeweiligen LED-Positionen zugeordnet.

Vereinfachtes Beispiel mit drei LEDs:

| Zustand | Position 1 | Position 2 | Position 3 |
| --- | --- | --- | --- |
| Anfang | Rot | Grün | Gelb |
| Nach einem Schritt | Gelb | Rot | Grün |
| Nach zwei Schritten | Grün | Gelb | Rot |

Die Anzahl `steps` gibt einzelne Verschiebungen an und muss positiv sein. Nach dem letzten Schritt bleibt das entstandene Muster sichtbar. Während des Effekts wartet die Konsole auf dessen Abschluss. Zur Wartezeit kommt die Dauer der HTTP-Anfragen hinzu.

### Story 3.3 – Demo-Anwendung

Die Klasse `Main` wurde um den Befehl `spinningwheel` erweitert. Das Programm fragt die Anzahl der Schritte ab und startet anschließend den Effekt mit den bereits vorhandenen LED-Farben und Zuständen.

```text
spinningwheel
How many steps?
3
Starting SpinningWheel effect...
SpinningWheel effect finished.
```

Ungültige Schrittzahlen werden abgefangen. Die gemeinsame Fehlerbehandlung behandelt außerdem fehlgeschlagene API-Anfragen und Unterbrechungen des Effekts.

### Tests und Prüfung

Die Rotation wird mit einem gemockten `ApiService` geprüft. Dabei werden die Verschiebung der Farben, die Übertragung ausgeschalteter Zustände und die Reihenfolge der API-Aufrufe kontrolliert. Die Methode `pause()` wird im Test überschrieben, damit keine echte Wartezeit entsteht. Die normalen Tests senden keine Schreibanfragen an die LED-Wall.

Im Hauptordner des Repositorys kann das Projekt mit folgendem Befehl gebaut und geprüft werden:

```bash
mvn --batch-mode -f ledController/pom.xml verify
```

Der Live-Test aus Übung 2 bleibt standardmäßig übersprungen und wird nur mit `-Dled.e2e=true` aktiviert. Für ihn ist ein gültiger Schlüssel in `secret.txt` erforderlich.

## Dokumentation Ãœbung 4

### Story 4.1 â€“ Uhrzeit

Die Methode `showClock(LocalDateTime time)` zeigt die Ã¼bergebene Uhrzeit auf den LEDs der Gruppe B. Der Zeitparameter erlaubt Tests mit festen Uhrzeiten. Die erste LED aus `getGroupLeds()` entspricht 12 Uhr, die weiteren LEDs bilden in der bisherigen API-Reihenfolge einen Kreis. Bei der Reihenfolge 9 bis 16 ist LED 9 die 12-Uhr-Position.

Der Stundenzeiger ist rot, der Minutenzeiger grÃ¼n und der Sekundenzeiger blau. Stunden und Minuten berÃ¼cksichtigen auch die jeweils kleineren Zeiteinheiten, wie bei einer analogen Uhr. Die berechneten Positionen werden mit `Math.round` auf die nÃ¤chste LED gerundet. Die Modulo-Operation fÃ¼hrt eine Position hinter der letzten LED wieder zur ersten LED zurÃ¼ck.

Treffen mehrere Zeiger auf dieselbe LED, werden ihre RGB-KanÃ¤le kombiniert:

| Zeiger | Farbe |
| --- | --- |
| Stunden | Rot: `#f00` |
| Minuten | GrÃ¼n: `#0f0` |
| Sekunden | Blau: `#00f` |
| Stunden + Minuten | Gelb: `#ff0` |
| Stunden + Sekunden | Magenta: `#f0f` |
| Minuten + Sekunden | Cyan: `#0ff` |
| Alle drei | WeiÃŸ: `#fff` |

LEDs ohne Zeiger werden ausgeschaltet. Die Anzahl der Positionen richtet sich nach den vorhandenen Gruppen-LEDs; eine leere Gruppe verursacht keine Schreibzugriffe. Nach einer LÃ¶schung verteilt sich die Uhr auf die verbleibenden Positionen.

### Story 4.2 â€“ LÃ¶schen

`ApiService.deleteLight(int id)` sendet `DELETE /api/rest/lights/{id}`. Der GruppenschlÃ¼ssel wird wie bei `setLight` aus `secret.txt` gelesen und im Header `X-LED-Group-Key` Ã¼bertragen. Erfolgreiche HTTP-Statuscodes von 200 bis 299 werden akzeptiert; andere Statuscodes fÃ¼hren zu einer `IOException`.

`LedController.deleteLed(int id)` prÃ¼ft zuerst die ID und die GruppenzugehÃ¶rigkeit. Nur fÃ¼r eine vorhandene LED der Gruppe B wird der LÃ¶schaufruf gesendet. LÃ¶schen entfernt die LED vom Server; zum Ausschalten wird weiterhin `alloff` verwendet.

### Story 4.3 â€“ Demo-Anwendung

Der Befehl `clock` zeigt sofort die aktuelle lokale Systemzeit an. Ein einzelner Hintergrund-Thread plant weitere Aktualisierungen im Abstand von fÃ¼nf Sekunden. Die Konsole wartet wÃ¤hrenddessen auf Enter. Danach werden weitere Aktualisierungen gestoppt und ein eventuell laufender Durchlauf abgeschlossen, bevor das MenÃ¼ wieder erscheint. Bei einem Fehler stoppt die automatische Aktualisierung; Enter fÃ¼hrt zurÃ¼ck ins MenÃ¼. Langsame HTTP-Anfragen kÃ¶nnen die sichtbaren Aktualisierungen verzÃ¶gern.

```text
clock
Clock running. Press Enter to stop.

Clock stopped.
```

Der Befehl `delete` fragt eine LED-ID ab und lÃ¶scht diese LED:

```text
delete
Which LED should be deleted?
13
LED 13 deleted.
```

### Tests und PrÃ¼fung

Die neuen Tests prÃ¼fen feste Uhrzeiten, Rundung, Farbmischung, den Ãœbergang zur ersten LED sowie das Ausschalten alter Zeigerpositionen. Eine fremde Gruppe wird dabei nicht verÃ¤ndert. AuÃŸerdem werden leere Gruppen, ungÃ¼ltige Eingaben, das LÃ¶schen einer eigenen LED und das Ablehnen einer fremden LED geprÃ¼ft. Konsolentests prÃ¼fen den Stopp der Uhr mit Enter und die Eingabe der LED-ID beim LÃ¶schen.

Alle neuen Tests verwenden Mocks. Sie senden keine LÃ¶sch- oder Schaltanfragen an den tatsÃ¤chlichen Server. Der vorhandene Live-Test bleibt standardmÃ¤ÃŸig deaktiviert.

```bash
mvn --batch-mode -f ledController/pom.xml clean verify
```