package at.edu.c02.ledcontroller;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

import java.io.IOException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

public class LedControllerTest {

    @Test
    public void getGroupLedsReturnsOnlyGroupBAndCallsApiOnce()
            throws IOException {

        // Der Mock ersetzt die echte API.
        // Dieser Test sendet keine HTTP-Anfragen.
        ApiService apiService = mock(ApiService.class);

        // Die Antwort enthält absichtlich verschiedene Gruppen.
        JSONArray allLights = new JSONArray()
                .put(createLight(3, true, "#f00", "A"))
                .put(createLight(13, true, "#fff", "B"))
                .put(createLight(27, true, "#0f0", "C"))
                .put(createLight(14, false, "#00f", "B"));

        // Festlegen, welche Antwort der Mock zurückgeben soll.
        when(apiService.getLights()).thenReturn(
                new JSONObject().put("lights", allLights)
        );

        LedController ledController =
                new LedControllerImpl(apiService);

        // Die zu testende Methode aufrufen.
        JSONArray result = ledController.getGroupLeds();

        // Ausschließlich die beiden LEDs aus Gruppe B erwarten.
        assertEquals(2, result.length());

        assertEquals(
                13,
                result.getJSONObject(0).getInt("id")
        );
        assertTrue(
                result.getJSONObject(0).getBoolean("on")
        );
        assertEquals(
                "#fff",
                result.getJSONObject(0).getString("color")
        );

        assertEquals(
                14,
                result.getJSONObject(1).getInt("id")
        );
        assertFalse(
                result.getJSONObject(1).getBoolean("on")
        );
        assertEquals(
                "#00f",
                result.getJSONObject(1).getString("color")
        );

        // getLights() muss genau einmal aufgerufen werden.
        verify(apiService).getLights();

        // Es darf keine weitere API-Methode aufgerufen worden sein.
        verifyNoMoreInteractions(apiService);
    }

    @Test
    public void getGroupLedsReturnsEmptyArrayWhenGroupHasNoLights()
            throws IOException {

        ApiService apiService = mock(ApiService.class);

        JSONArray allLights = new JSONArray()
                .put(createLight(3, true, "#f00", "A"))
                .put(createLight(27, false, "#0f0", "C"));

        when(apiService.getLights()).thenReturn(
                new JSONObject().put("lights", allLights)
        );

        LedController ledController =
                new LedControllerImpl(apiService);

        assertEquals(
                0,
                ledController.getGroupLeds().length()
        );

        verify(apiService).getLights();
        verifyNoMoreInteractions(apiService);
    }

    @Test
    public void getLedReturnsRequestedLightAndCallsApiOnce()
            throws IOException {

        ApiService apiService = mock(ApiService.class);

        JSONObject light = createLight(
                13,
                false,
                "#fff",
                "B"
        );

        // getLight() liefert inzwischen direkt das einzelne LED-Objekt.
        when(apiService.getLight(13)).thenReturn(light);

        LedController ledController =
                new LedControllerImpl(apiService);

        JSONObject result = ledController.getLed(13);

        // ID, Zustand und Farbe der zurückgegebenen LED prüfen.
        assertEquals(13, result.getInt("id"));
        assertFalse(result.getBoolean("on"));
        assertEquals("#fff", result.getString("color"));

        // Die API darf genau einmal nach dieser LED gefragt werden.
        verify(apiService).getLight(13);
        verifyNoMoreInteractions(apiService);
    }

    @Test
    public void getLedThrowsIOExceptionWhenLightWasNotFound()
            throws IOException {

        ApiService apiService = mock(ApiService.class);

        // Bei einer unbekannten ID liefert getLight() jetzt null zurück.
        when(apiService.getLight(999)).thenReturn(null);

        LedController ledController =
                new LedControllerImpl(apiService);

        // Der Controller muss daraus eine IOException machen.
        IOException exception = assertThrows(
                IOException.class,
                () -> ledController.getLed(999)
        );

        // Diese Meldung entspricht eurem aktuellen getLed()-Code.
        assertEquals(
                "LED with ID 999 not found.",
                exception.getMessage()
        );

        verify(apiService).getLight(999);
        verifyNoMoreInteractions(apiService);
    }

    // Erstellt eine LED für unsere vorbereitete Testantwort.
    private JSONObject createLight(
            int id,
            boolean on,
            String color,
            String groupName
    ) {
        return new JSONObject()
                .put("id", id)
                .put("on", on)
                .put("color", color)
                .put(
                        "groupByGroup",
                        new JSONObject().put("name", groupName)
                );
    }
    @Test
    public void turnOffAllLedsOnlyChangesGroupB() throws IOException {
        ApiService apiService = mock(ApiService.class);

        JSONArray lights = new JSONArray()
                .put(createLight(1, true, "#fff", "A"))
                .put(createLight(13, true, "#fff", "B"))
                .put(createLight(14, true, "#00f", "B"));

        when(apiService.getLights()).thenReturn(
                new JSONObject().put("lights", lights)
        );

        LedController controller = new LedControllerImpl(apiService);

        controller.turnOffAllLeds();

        // Ausschließlich die LEDs aus Gruppe B werden ausgeschaltet.
        verify(apiService).getLights();
        verify(apiService).setLight(13, "#fff", false);
        verify(apiService).setLight(14, "#00f", false);
        verifyNoMoreInteractions(apiService);
    }
    @Test
    public void spinningLedRunsTwoRounds()
            throws IOException, InterruptedException {

        ApiService apiService = mock(ApiService.class);

        JSONArray lights = new JSONArray()
                .put(createLight(13, false, "#fff", "B"))
                .put(createLight(14, false, "#00f", "B"));

        when(apiService.getLights()).thenReturn(
                new JSONObject().put("lights", lights)
        );

        // Im Test überspringen wir die Wartezeit.
        LedController controller = new LedControllerImpl(apiService) {
            @Override
            protected void pause() {
                // Kein Thread.sleep() im Test.
            }
        };

        controller.spinningLed("#f00", 2);

        // Prüft auch die Reihenfolge der API-Aufrufe.
        org.mockito.InOrder order = org.mockito.Mockito.inOrder(apiService);

        order.verify(apiService).getLights();

        // Zuerst beide LEDs ausschalten.
        order.verify(apiService).setLight(13, "#fff", false);
        order.verify(apiService).setLight(14, "#00f", false);

        // Pro Runde jede LED einmal ein- und ausschalten.
        for (int turn = 0; turn < 2; turn++) {
            order.verify(apiService).setLight(13, "#f00", true);
            order.verify(apiService).setLight(13, "#f00", false);
            order.verify(apiService).setLight(14, "#f00", true);
            order.verify(apiService).setLight(14, "#f00", false);
        }

        // Zum Abschluss nochmals alle Gruppen-LEDs ausschalten.
        order.verify(apiService).setLight(13, "#f00", false);
        order.verify(apiService).setLight(14, "#f00", false);

        verifyNoMoreInteractions(apiService);
    }
    @Test
    public void setLightEndToEnd() throws IOException {
        // Nur bei ausdrücklich aktiviertem Live-Test auf den Server zugreifen.
        org.junit.Assume.assumeTrue(Boolean.getBoolean("led.e2e"));

        ApiService apiService = new ApiServiceImpl();

        JSONObject original = apiService.getLight(13);
        assertTrue("LED 13 was not found.", original != null);

        // Vor dem Schreiben prüfen, dass es wirklich unsere LED ist.
        assertEquals(13, original.getInt("id"));
        assertEquals(
                "B",
                original.getJSONObject("groupByGroup").getString("name")
        );

        String oldColor = original.getString("color");
        boolean oldState = original.getBoolean("on");

        // Eine andere Farbe als bisher auswählen.
        boolean wasRed = oldColor.equalsIgnoreCase("#f00")
                || oldColor.equalsIgnoreCase("#ff0000");

        String testColor = wasRed ? "#0f0" : "#f00";
        String testColorLong = wasRed ? "#00ff00" : "#ff0000";

        try {
            apiService.setLight(13, testColor, true);

            JSONObject updated = apiService.getLight(13);
            assertTrue("LED 13 was not found after updating.", updated != null);

            assertEquals(13, updated.getInt("id"));
            assertTrue(updated.getBoolean("on"));

            // Die API darf die kurze oder lange Hex-Schreibweise zurückgeben.
            String actualColor = updated.getString("color");

            assertTrue(
                    actualColor.equalsIgnoreCase(testColor)
                            || actualColor.equalsIgnoreCase(testColorLong)
            );
        } finally {
            // Den vorherigen Zustand wiederherstellen.
            apiService.setLight(13, oldColor, oldState);
        }
    }
    @Test
    public void spinningWheelRotatesColorsAndStatesForTwoSteps()
            throws IOException, InterruptedException {

        ApiService apiService = mock(ApiService.class);
        Runnable waiting = mock(Runnable.class);

        JSONArray lights = new JSONArray()
                .put(createLight(1, true, "#00f", "A"))
                .put(createLight(9, true, "#f00", "B"))
                .put(createLight(10, false, "#0f0", "B"))
                .put(createLight(11, true, "#ff0", "B"));

        when(apiService.getLights()).thenReturn(
                new JSONObject().put("lights", lights)
        );

        LedController controller = new LedControllerImpl(apiService) {
            @Override
            protected void pause() {
                // Die Pause protokollieren, ohne wirklich zu warten.
                waiting.run();
            }
        };

        controller.spinningWheel(2);

        org.mockito.InOrder order =
                org.mockito.Mockito.inOrder(apiService, waiting);

        order.verify(apiService).getLights();

        // Schritt 1: gelb/ein, rot/ein, grün/aus.
        order.verify(waiting).run();
        order.verify(apiService).setLight(9, "#ff0", true);
        order.verify(apiService).setLight(10, "#f00", true);
        order.verify(apiService).setLight(11, "#0f0", false);

        // Schritt 2: grün/aus, gelb/ein, rot/ein.
        order.verify(waiting).run();
        order.verify(apiService).setLight(9, "#0f0", false);
        order.verify(apiService).setLight(10, "#ff0", true);
        order.verify(apiService).setLight(11, "#f00", true);

        // Keine zusätzlichen Schaltvorgänge oder Zugriffe auf andere Gruppen.
        verifyNoMoreInteractions(apiService, waiting);
    }
}