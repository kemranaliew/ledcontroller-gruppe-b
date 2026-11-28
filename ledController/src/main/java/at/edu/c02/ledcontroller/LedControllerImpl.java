package at.edu.c02.ledcontroller;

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
        // Auch die Einzelabfrage liefert ein "lights"-Array.
        JSONObject response = apiService.getLight(id);
        JSONArray lights = response.getJSONArray("lights");

        if (lights.length() == 0) {
            throw new IOException(
                    "LED " + id + " was not found."
            );
        }

        // Bei der Einzelabfrage ist die gesuchte LED das erste Element.
        return lights.getJSONObject(0);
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
}