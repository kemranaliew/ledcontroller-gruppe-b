package at.edu.c02.ledcontroller;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * This class should handle all HTTP communication with the server.
 * Each method here should correspond to an API call, accept the correct parameters and return the response.
 * Do not implement any other logic here - the ApiService will be mocked to unit test the logic without needing a server.
 */
public class ApiServiceImpl implements ApiService {
    /**
     * This method calls the `GET /getLights` endpoint and returns the response.
     * TODO: When adding additional API calls, refactor this method. Extract/Create at least one private method that
     * handles the API call + JSON conversion (so that you do not have duplicate code across multiple API calls)
     *
     * @return `getLights` response JSON object
     * @throws IOException Throws if the request could not be completed successfully
     */

    /**
     * KEMRAN: Ich habe die BASE_URL und GROUP_KEY hier als Konstanten hinzugefügt, da sie in der gesamten Klasse verwendet werden.
     * Dabei habe ich die BASE_URL auf die URL des Servers gesetzt und den GROUP_KEY auf "B" gesetzt, da wir in der Gruppe B sind.
     * Anschließend habe ich die getRequest-Methode hinzugefügt, die eine GET-Anfrage an den Server sendet und die Antwort als JSONObject zurückgibt.
     * Diese Methode wird in den getLights- und getLight-Methoden verwendet, um die API-Aufrufe zu vereinfachen und den Code zu reduzieren.
     */
    private static final String BASE_URL = "https://campus02-led-server.vercel.app/api/rest";

    private static final String GROUP_KEY = "B";

    private JSONObject getRequest(String endpoint) throws IOException {
        // Connect to the server
        URL url = new URL(BASE_URL + endpoint);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();

        // and send a GET request
        connection.setRequestMethod("GET");
        connection.setRequestProperty("X-LED-Group-Key", GROUP_KEY);

        // Read the response code
        int responseCode = connection.getResponseCode();
        if(responseCode != HttpURLConnection.HTTP_OK) {

            // Something went wrong with the request
            throw new IOException("Error: " + endpoint + " request failed with response code " + responseCode);

        }

        // The request was successful, read the response
        BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));

        // Save the response in this StringBuilder
        StringBuilder sb = new StringBuilder();

        int character;

        // Read the response, character by character. The response ends when we read -1.
        while((character = reader.read()) != -1) {
            sb.append((char) character);
        }

        String jsonText = sb.toString();

        // Convert response into a json object
        return new JSONObject(jsonText);
    }

    @Override
    public JSONObject getLights() throws IOException
    {
        return getRequest("/getLights");
    }

    //KEMRAN: Ich habe diese Methode hier erstmal hinzugefügt, da wir ein Override brauchen, um die ApiService-Implementierung zu vervollständigen....
    // ... Diese Methode wird in der Zukunft implementiert.

    @Override
    public JSONObject getLight(int id) throws IOException {
        JSONObject response = getLights();

        // Das Array mit sämtlichen LEDs aus der Antwort holen.
        JSONArray allLights = response.getJSONArray("lights");

        // Hier suchen wir die LED mit der angegebenen ID.
        for (int i = 0; i < allLights.length(); i++) {
            JSONObject light = allLights.getJSONObject(i);

            // Wenn die ID übereinstimmt, geben wir die LED zurück.
            if (light.getInt("id") == id) {
                return light;
            }
        }

        // Wenn wir hier ankommen, wurde die LED nicht gefunden.
        return null;
    }
}
