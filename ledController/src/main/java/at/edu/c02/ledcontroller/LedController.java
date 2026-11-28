package at.edu.c02.ledcontroller;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;

public interface LedController {
    void demo() throws IOException;

    // Gibt die Statusdaten aller LEDs unserer Gruppe zurück.
    JSONArray getGroupLeds() throws IOException;

    // Gibt die Statusdaten einer LED anhand ihrer ID zurück.
    JSONObject getLed(int id) throws IOException;
}