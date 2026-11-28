package at.edu.c02.ledcontroller;

import java.time.LocalDateTime;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;

/**
 * Diese Klasse enthält die eigentliche Programmlogik.
 */
public class LedControllerImpl implements LedController {
    // Dieses Projekt gehört zu Gruppe B.
    private static final String GROUP_NAME = "B";

    private final ApiService apiService;

    public LedControllerImpl(ApiService apiService) {
        this.apiService = apiService;
    }

    @Override
    public JSONArray getGroupLeds() throws IOException {
        // Die API liefert alle LEDs.
        JSONObject response = apiService.getLights();

        // Das Array mit sämtlichen LEDs aus der Antwort holen.
        JSONArray allLights = response.getJSONArray("lights");

        // Hier sammeln wir ausschließlich LEDs unserer Gruppe.
        JSONArray groupLights = new JSONArray();

        for (int i = 0; i < allLights.length(); i++) {
            JSONObject light = allLights.getJSONObject(i);

            // Die Gruppenzuordnung steht im Objekt "groupByGroup".
            JSONObject group = light.optJSONObject("groupByGroup");

            // Nur LEDs mit dem Gruppennamen B übernehmen.
            if (group != null
                    && GROUP_NAME.equals(group.optString("name"))) {

                groupLights.put(light);
            }
        }

        return groupLights;
    }

    @Override
    public JSONObject getLed(int id) throws IOException {
        validateId(id);

        // Die API liefert ein Objekt mit einem "lights"-Array.
        JSONObject light = apiService.getLight(id);

        // Ein leeres Array bedeutet: Diese LED wurde nicht gefunden.
        if(light == null) {
            throw new IOException("LED with ID " + id + " not found.");
        }

        // Das einzelne LED-Objekt aus dem Array zurückgeben.
        return light;
    }

    @Override
    public void demo() throws IOException {
        JSONObject response = apiService.getLights();
        JSONArray lights = response.getJSONArray("lights");
        JSONObject firstLight = lights.getJSONObject(0);

        System.out.println(
                "First light id is: " + firstLight.getInt("id")
        );

        System.out.println(
                "First light color is: " + firstLight.getString("color")
        );
    }

    @Override
    public void setLed(int id, String color) throws IOException {
        validateId(id);
        validateColor(color);

        // true schaltet die LED mit der gewünschten Farbe ein.
        apiService.setLight(id, color, true);
    }

    @Override
    public void turnOffAllLeds() throws IOException {
        // getGroupLeds() liefert ausschließlich unsere Gruppe B.
        turnOffLeds(getGroupLeds());
    }

    @Override
    public void spinningLed(String color, int turns)
            throws IOException, InterruptedException {

        validateColor(color);

        if (turns <= 0) {
            throw new IllegalArgumentException(
                    "Please enter a positive number of turns.");
        }

        // Die Gruppen-LEDs einmal abfragen.
        JSONArray lights = getGroupLeds();

        if (lights.length() == 0) {
            return;
        }

        Exception originalFailure = null;

        try {
            // Vor dem Start alle Gruppen-LEDs ausschalten.
            turnOffLeds(lights);

            for (int turn = 0; turn < turns; turn++) {
                for (int i = 0; i < lights.length(); i++) {
                    JSONObject light = lights.getJSONObject(i);
                    int id = light.getInt("id");

                    // Aktuelle LED einschalten und ihre neue Farbe merken.
                    apiService.setLight(id, color, true);
                    light.put("color", color).put("on", true);

                    pause();

                    // Aktuelle LED ausschalten, danach folgt die nächste.
                    apiService.setLight(id, color, false);
                    light.put("on", false);
                }
            }
        } catch (IOException | InterruptedException | RuntimeException exception) {
            originalFailure = exception;
            throw exception;
        } finally {
            try {
                // Auch nach einem Abbruch das Ausschalten aller LEDs versuchen.
                turnOffLeds(lights);
            } catch (IOException cleanupFailure) {
                if (originalFailure == null) {
                    throw cleanupFailure;
                }

                // Einen zusätzlichen Fehler am ursprünglichen Fehler anhängen.
                if (originalFailure != cleanupFailure) {
                    originalFailure.addSuppressed(cleanupFailure);
                }
            } finally {
                if (originalFailure instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
            }
        }
    }

    // Wartet eine Sekunde. Im Test können wir diese Methode überschreiben.
    protected void pause() throws InterruptedException {
        Thread.sleep(1000);
    }

    // Gemeinsame Hilfsmethode für Ausschalten und Lauflicht.
    private void turnOffLeds(JSONArray lights) throws IOException {
        IOException firstFailure = null;

        for (int i = 0; i < lights.length(); i++) {
            JSONObject light = lights.getJSONObject(i);

            try {
                // Die Farbe bleibt beim Ausschalten erhalten.
                apiService.setLight(
                        light.getInt("id"),
                        light.getString("color"),
                        false
                );

                light.put("on", false);
            } catch (IOException exception) {
                // Auch bei einem Fehler die übrigen LEDs noch ausschalten.
                if (firstFailure == null) {
                    firstFailure = exception;
                } else if (firstFailure != exception) {
                    firstFailure.addSuppressed(exception);
                }
            }
        }

        if (firstFailure != null) {
            throw firstFailure;
        }
    }

    // Eine LED-ID muss positiv sein.
    private void validateId(int id) {
        if (id <= 0) {
            throw new IllegalArgumentException(
                    "Please enter a positive whole number as LED ID.");
        }
    }

    // Erlaubt beispielsweise #f00 und #ff0000.
    private void validateColor(String color) {
        if (color == null || !color.matches("#[0-9a-fA-F]{3}([0-9a-fA-F]{3})?")) {
            throw new IllegalArgumentException(
                    "Please enter a color as #RGB or #RRGGBB.");
        }
    }

    @Override
    public void spinningWheel(int steps)
            throws IOException, InterruptedException {

        if (steps <= 0) {
            throw new IllegalArgumentException(
                    "Please enter a positive number of steps.");
        }

        // Den aktuellen Zustand unserer Gruppen-LEDs einmal abfragen.
        JSONArray lights = getGroupLeds();
        int count = lights.length();

        if (count == 0) {
            return;
        }

        // Die ursprünglichen Werte unabhängig voneinander speichern.
        int[] ids = new int[count];
        String[] colors = new String[count];
        boolean[] states = new boolean[count];

        for (int i = 0; i < count; i++) {
            JSONObject light = lights.getJSONObject(i);

            ids[i] = light.getInt("id");
            colors[i] = light.getString("color");
            states[i] = light.getBoolean("on");
        }

        int offset = 0;

        for (int step = 0; step < steps; step++) {
            // Vor jeder Verschiebung eine Sekunde warten.
            pause();

            offset = (offset + 1) % count;

            for (int target = 0; target < count; target++) {
                // Ermitteln, welcher ursprüngliche Zustand hierher gehört.
                int source = (target - offset + count) % count;

                // Farbe UND Ein-/Aus-Zustand gemeinsam verschieben.
                apiService.setLight(
                        ids[target],
                        colors[source],
                        states[source]
                );
            }
        }
    }
    @Override
    public void showClock(LocalDateTime time) throws IOException {
        if (time == null) {
            throw new IllegalArgumentException("Please provide a time.");
        }

        // Wie beim Spinning Wheel bildet die API-Reihenfolge unseren Kreis.
        // Die erste Gruppen-LED entspricht der 12-Uhr-Position.
        JSONArray lights = getGroupLeds();
        int count = lights.length();

        if (count == 0) {
            return;
        }

        int secondsOfDay = time.toLocalTime().toSecondOfDay();

        // Die Zeiger bewegen sich wie bei einer analogen Uhr.
        // Math.round rundet zur nächsten LED; % count schließt den Kreis.
        int hourPosition = (int) Math.round(
                (secondsOfDay % 43_200) / 43_200.0 * count
        ) % count;

        int minutePosition = (int) Math.round(
                (secondsOfDay % 3_600) / 3_600.0 * count
        ) % count;

        int secondPosition = (int) Math.round(
                time.getSecond() / 60.0 * count
        ) % count;

        for (int i = 0; i < count; i++) {
            boolean hour = i == hourPosition;
            boolean minute = i == minutePosition;
            boolean second = i == secondPosition;

            // Jeder Zeiger steuert einen RGB-Kanal.
            // Beispiel: Stunde + Minute ergibt #ff0 (Gelb).
            String color = "#"
                    + (hour ? "f" : "0")
                    + (minute ? "f" : "0")
                    + (second ? "f" : "0");

            // LEDs ohne Zeiger ausschalten, damit alte Positionen verschwinden.
            apiService.setLight(
                    lights.getJSONObject(i).getInt("id"),
                    color,
                    hour || minute || second
            );
        }
    }
    @Override
    public void deleteLed(int id) throws IOException {
        JSONObject light = getLed(id); // Prüft auch die ID.
        JSONObject group = light.optJSONObject("groupByGroup");

        // Vor dem Löschaufruf die Gruppenzugehörigkeit prüfen.
        if (group == null || !GROUP_NAME.equals(group.optString("name"))) {
            throw new IllegalArgumentException(
                    "Only LEDs of group B can be deleted."
            );
        }

        apiService.deleteLight(id);
    }
}