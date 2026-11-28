package at.edu.c02.ledcontroller;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.util.Locale;

public class Main {
    public static void main(String[] args) throws IOException {
        LedController ledController =
                new LedControllerImpl(new ApiServiceImpl());

        BufferedReader reader =
                new BufferedReader(new InputStreamReader(System.in));

        run(ledController, reader, System.out);
    }

    // Die getrennte Methode erlaubt Konsolentests
    // mit einem gemockten Controller.
    static void run(
            LedController ledController,
            BufferedReader reader,
            PrintStream output
    ) throws IOException {

        while (true) {
            output.println("=== LED Controller ===");
            output.println("Enter 'demo' to send a demo request");
            output.println("Enter 'groupstatus' to show all LEDs of your group");
            output.println("Enter 'status' to show one LED");
            output.println("Enter 'exit' to exit the program");

            String input = reader.readLine();

            // Falls keine Eingabe mehr vorhanden ist, sauber beenden.
            if (input == null) {
                return;
            }

            try {
                switch (input.trim().toLowerCase(Locale.ROOT)) {
                    case "demo":
                        ledController.demo();
                        break;

                    case "groupstatus":
                        JSONArray lights = ledController.getGroupLeds();

                        if (lights.length() == 0) {
                            output.println("No LEDs found for this group.");
                        }

                        for (int i = 0; i < lights.length(); i++) {
                            printStatus(
                                    lights.getJSONObject(i),
                                    output
                            );
                        }
                        break;

                    case "status":
                        output.println("Please specify LED ID:");

                        String idInput = reader.readLine();

                        if (idInput == null) {
                            return;
                        }

                        int id = Integer.parseInt(idInput.trim());

                        if (id <= 0) {
                            output.println(
                                    "Please enter a positive whole number as LED ID."
                            );
                            break;
                        }

                        JSONObject light = ledController.getLed(id);

                        printStatus(light, output);
                        break;

                    case "exit":
                        return;

                    case "":
                        break;

                    default:
                        output.println("Unknown command.");
                }
            } catch (NumberFormatException exception) {
                output.println(
                        "Please enter a positive whole number as LED ID."
                );
            } catch (IOException exception) {
                output.println(
                        "Request failed: " + exception.getMessage()
                );
            }
        }
    }

    // Beide Befehle verwenden dieselbe Ausgabeformatierung.
    private static void printStatus(
            JSONObject light,
            PrintStream output
    ) {
        int id = light.getInt("id");

        String status = light.getBoolean("on")
                ? "on"
                : "off";

        String color = light.getString("color");

        output.printf(
                "LED %d is currently %s. Color: %s.%n",
                id,
                status,
                color
        );
    }
}
