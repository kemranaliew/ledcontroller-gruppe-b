package at.edu.c02.ledcontroller;

import org.json.JSONArray;
import org.json.JSONObject;
import java.time.LocalDateTime;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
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
            output.println("Enter 'spinningwheel' to rotate the current LED states");
            output.println("Enter 'clock' to display the current time");
            output.println("Enter 'delete' to delete one of your group's LEDs");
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
                    case "setled": {
                        output.println("Which LED?");
                        String ledIdInput = reader.readLine();

                        if (ledIdInput == null) {
                            return;
                        }

                        int ledId = readPositiveNumber(
                                ledIdInput,
                                "Please enter a positive whole number as LED ID."
                        );

                        output.println("Which color?");
                        String colorInput = reader.readLine();

                        if (colorInput == null) {
                            return;
                        }

                        String color = readColor(colorInput);

                        // Farbe setzen und die LED automatisch einschalten.
                        ledController.setLed(ledId, color);
                        output.println("LED color set!");
                        break;
                    }

                    case "alloff":
                        ledController.turnOffAllLeds();
                        output.println("All group LEDs turned off.");
                        break;

                    case "spinningled": {
                        output.println("Which color?");
                        String colorInput = reader.readLine();

                        if (colorInput == null) {
                            return;
                        }

                        String color = readColor(colorInput);

                        output.println("How many turns?");
                        String turnsInput = reader.readLine();

                        if (turnsInput == null) {
                            return;
                        }

                        int turns = readPositiveNumber(
                                turnsInput,
                                "Please enter a positive whole number of turns."
                        );

                        output.println("Starting SpinningLed effect...");
                        ledController.spinningLed(color, turns);
                        output.println("SpinningLed effect finished.");
                        break;

                    }

                    case "spinningwheel": {
                        output.println("How many steps?");
                        String wheelStepsInput = reader.readLine();

                        if (wheelStepsInput == null) {
                            return;
                        }

                        int wheelSteps = readPositiveNumber(
                                wheelStepsInput,
                                "Please enter a positive whole number of steps."
                        );

                        output.println("Starting SpinningWheel effect...");
                        ledController.spinningWheel(wheelSteps);
                        output.println("SpinningWheel effect finished.");
                        break;
                    }

                    case "clock":
                        runClock(ledController, reader, output);
                        break;

                    case "delete": {
                        output.println("Which LED should be deleted?");
                        String deleteIdInput = reader.readLine();

                        if (deleteIdInput == null) {
                            return;
                        }

                        int deleteId = readPositiveNumber(
                                deleteIdInput,
                                "Please enter a positive whole number as LED ID."
                        );

                        ledController.deleteLed(deleteId);
                        output.println("LED " + deleteId + " deleted.");
                        break;
                    }

                    case "exit":
                        return;

                    case "":
                        break;

                    default:
                        output.println("Unknown command.");
                }
            } catch (NumberFormatException exception) {
            output.println(
                    "Please enter a positive whole number as LED ID.");
        } catch (IllegalArgumentException exception) {
            output.println(exception.getMessage());
        } catch (InterruptedException exception) {
            // Bei einer Unterbrechung das Programm sauber beenden.
            Thread.currentThread().interrupt();
            output.println("Effect stopped.");
            return;
        } catch (IOException exception) {
            output.println("Request failed: " + exception.getMessage());
        }
        }
    }

    private static void runClock(
            LedController ledController,
            BufferedReader reader,
            PrintStream output
    ) throws IOException {
        // Sofort die erste Uhrzeit anzeigen.
        ledController.showClock(LocalDateTime.now());
        output.println("Clock running. Press Enter to stop.");

        // Ein einzelner Hintergrund-Thread aktualisiert die Uhr alle 5 Sekunden.
        try (ScheduledExecutorService timer =
                     Executors.newSingleThreadScheduledExecutor()) {

            ScheduledFuture<?> task = timer.scheduleAtFixedRate(() -> {
                try {
                    ledController.showClock(LocalDateTime.now());
                } catch (IOException | RuntimeException exception) {
                    output.println("Clock failed: " + exception.getMessage());
                    output.println("Press Enter to return to the menu.");

                    // Nach einem Fehler keine weiteren Aktualisierungen starten.
                    throw new IllegalStateException(exception);
                }
            }, 5, 5, TimeUnit.SECONDS);

            try {
                reader.readLine(); // Enter beendet den Uhrmodus.
            } finally {
                task.cancel(false);
            }

            // Beim Schließen einen laufenden Durchlauf fertigstellen.
        }

        output.println("Clock stopped.");
    }

    // Wandelt eine Eingabe in eine positive ganze Zahl um.
    private static int readPositiveNumber(String input, String errorMessage) {
        try {
            int number = Integer.parseInt(input.trim());

            if (number > 0) {
                return number;
            }
        } catch (NumberFormatException exception) {
            // Die passende Fehlermeldung wird unten ausgelöst.
        }

        throw new IllegalArgumentException(errorMessage);
    }

    // Prüft, ob eine gültige Hex-Farbe eingegeben wurde.
    private static String readColor(String input) {
        String color = input.trim();

        if (!color.matches("#[0-9a-fA-F]{3}([0-9a-fA-F]{3})?")) {
            throw new IllegalArgumentException(
                    "Please enter a color in #RGB or #RRGGBB format.");
        }

        return color;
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
