package at.edu.c02.ledcontroller;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

import java.nio.file.Files;
import java.nio.file.Path;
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

    private JSONObject getRequest(String endpoint) throws IOException {
        // Connect to the server
        URL url = new URL(BASE_URL + endpoint);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();

        // and send a GET request
        connection.setRequestMethod("GET");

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
        JSONArray lights = response.getJSONArray("lights");

        for (int i = 0; i < lights.length(); i++) {
            JSONObject light = lights.getJSONObject(i);
            if (light.getInt("id") == id) {
                return light;
            }
        }

        throw new IOException("LED with ID " + id + " not found.");
    }

    // Setzt Farbe und Zustand einer LED mit einer PUT-Anfrage.
    @Override
    public JSONObject setLight(int id, String color, boolean state) throws IOException {
        if (id <= 0) {
            throw new IllegalArgumentException("The LED ID must be positive.");
        }

        if (color == null || !color.matches("#([0-9a-fA-F]{3}|[0-9a-fA-F]{6})")) {
            throw new IllegalArgumentException("Use a color such as #f00 or #ff0000.");
        }

        // Beim Schreiben erwartet die API das Feld "state".
        JSONObject body = new JSONObject()
                .put("id", id)
                .put("color", color)
                .put("state", state);

        HttpURLConnection connection = (HttpURLConnection)
                new URL(BASE_URL + "/setLight").openConnection();

        try {
            connection.setRequestMethod("PUT");
            // Den Gruppenschlüssel erst beim Schreiben aus der Datei lesen.
            connection.setRequestProperty(
                    "X-LED-Group-Key",
                    readGroupKey(Path.of(""))
            );
            connection.setRequestProperty(
                    "Content-Type", "application/json; charset=UTF-8");
            connection.setRequestProperty("Accept", "application/json");
            connection.setConnectTimeout(10_000);
            connection.setReadTimeout(10_000);
            connection.setDoOutput(true);

            // Den JSON-Text an den Server senden.
            try (OutputStream stream = connection.getOutputStream()) {
                stream.write(body.toString().getBytes(StandardCharsets.UTF_8));
            }

            int status = connection.getResponseCode();

            if (status < 200 || status >= 300) {
                throw new IOException(
                        "setLight failed with response code " + status);
            }

            if (status == HttpURLConnection.HTTP_NO_CONTENT) {
                return new JSONObject();
            }

            // Die Antwort lesen. Eine erfolgreiche Antwort darf auch leer sein.
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    connection.getInputStream(), StandardCharsets.UTF_8))) {

                StringBuilder response = new StringBuilder();
                String line;

                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }

                String text = response.toString();

                return text.isBlank()
                        ? new JSONObject()
                        : new JSONObject(text);
            }
        } finally {
            connection.disconnect();
        }
    }

    @Override
    public void deleteLight(int id) throws IOException {
        if (id <= 0) {
            throw new IllegalArgumentException("The LED ID must be positive.");
        }

        // Die ID gehört in die URL. Ein JSON-Body ist hier nicht nötig.
        HttpURLConnection connection = (HttpURLConnection)
                new URL(BASE_URL + "/lights/" + id).openConnection();

        try {
            connection.setRequestMethod("DELETE");
            connection.setRequestProperty(
                    "X-LED-Group-Key",
                    readGroupKey(Path.of(""))
            );
            connection.setConnectTimeout(10_000);
            connection.setReadTimeout(10_000);

            int status = connection.getResponseCode();

            // Auch 204 (erfolgreich, ohne Antwortinhalt) ist erlaubt.
            if (status < 200 || status >= 300) {
                throw new IOException(
                        "deleteLight failed with response code " + status
                );
            }
        } finally {
            connection.disconnect();
        }
    }
    // Liest den Gruppenschlüssel aus secret.txt.
// Der Pfad als Parameter erlaubt Tests mit einer temporären Datei.
    static String readGroupKey(Path workingDirectory) throws IOException {
        Path directory = workingDirectory.toAbsolutePath().normalize();
        Path secretFile = directory.resolve("secret.txt");

        // Beim Start im Unterordner ledController liegt die Datei eine Ebene höher.
        if (!Files.isRegularFile(secretFile)) {
            Path parent = directory.getParent();

            if (parent != null) {
                secretFile = parent.resolve("secret.txt");
            }
        }

        if (!Files.isRegularFile(secretFile)) {
            throw new IOException(
                    "secret.txt not found. Place it next to README.md.");
        }

        String key = Files.readString(secretFile, StandardCharsets.UTF_8);

        // Ein optionales UTF-8-BOM gehört nicht zum Schlüssel.
        if (key.startsWith("\uFEFF")) {
            key = key.substring(1);
        }

        key = key.strip();

        // Leere Dateien und mehrere durch Leerraum getrennte Einträge ablehnen.
        if (key.isEmpty() || key.chars().anyMatch(Character::isWhitespace)) {
            throw new IOException(
                    "secret.txt must contain only the group key on one line.");
        }

        return key;
    }
}
