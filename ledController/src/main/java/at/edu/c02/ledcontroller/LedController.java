package at.edu.c02.ledcontroller;
import java.time.LocalDateTime;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;

public interface LedController {
    void demo() throws IOException;

    // Gibt die Statusdaten aller LEDs unserer Gruppe zurück.
    JSONArray getGroupLeds() throws IOException;

    // Gibt die Statusdaten einer LED anhand ihrer ID zurück.
    JSONObject getLed(int id) throws IOException;

    // Setzt eine Farbe und schaltet die LED automatisch ein.
    void setLed(int id, String color) throws IOException;

    // Schaltet alle LEDs unserer Gruppe B aus.
    void turnOffAllLeds() throws IOException;

    // Führt das Lauflicht für die gewünschte Anzahl an Runden aus.
    void spinningLed(String color, int turns)
            throws IOException, InterruptedException;

    // Verschiebt die aktuellen LED-Zustände pro Schritt um eine Position.
    void spinningWheel(int steps) throws IOException, InterruptedException;

    // Zeigt eine vorgegebene Uhrzeit auf den Gruppen-LEDs an.
    void showClock(LocalDateTime time) throws IOException;

    // Löscht eine LED unserer Gruppe.
    void deleteLed(int id) throws IOException;
}