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

        JSONObject response = new JSONObject().put(
                "lights",
                new JSONArray().put(light)
        );

        when(apiService.getLight(13)).thenReturn(response);

        LedController ledController =
                new LedControllerImpl(apiService);

        JSONObject result = ledController.getLed(13);

        assertEquals(13, result.getInt("id"));
        assertFalse(result.getBoolean("on"));
        assertEquals("#fff", result.getString("color"));

        verify(apiService).getLight(13);
        verifyNoMoreInteractions(apiService);
    }

    @Test
    public void getLedThrowsIOExceptionWhenLightWasNotFound()
            throws IOException {

        ApiService apiService = mock(ApiService.class);

        when(apiService.getLight(999)).thenReturn(
                new JSONObject().put(
                        "lights",
                        new JSONArray()
                )
        );

        LedController ledController =
                new LedControllerImpl(apiService);

        IOException exception = assertThrows(
                IOException.class,
                () -> ledController.getLed(999)
        );

        assertEquals(
                "LED 999 was not found.",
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
}