package at.edu.c02.ledcontroller;

import org.json.JSONObject;

import java.io.IOException;

public interface ApiService {
    JSONObject getLights() throws IOException;


    //KEMRAN: Ich habe eine weitere Methode hinzugefügt, um ein einzelnes Licht anhand seiner ID abzurufen....
    //... Diese Methode wird in der ApiServiceImpl-Klasse implementiert.
    JSONObject getLight(int id) throws IOException;

    //Marcel: Ich habe die Methode setLight definiert um die Leds zu setzen.
    JSONObject setLight(int id, String color, boolean state) throws IOException;

    //Marcel: deleeeeeeeeeeeeeeeeeeeeeeeeeteAll :D
    void deleteLight(int id) throws IOException;
}
