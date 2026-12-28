package io.github.fantasy1306.telegrambot.YuGiOh;

import com.google.gson.Gson;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

public class YuGiOhAPI
{
    private HttpClient client;
    private final String baseURL = "https://db.ygoprodeck.com/api/v7/cardinfo.php";

    public YuGiOhAPI()
    {
        this.client = HttpClient.newHttpClient();
    }

    public YuGiOhCard getCardByName(String name) throws InterruptedException, IOException
    {
        String encodedName = URLEncoder.encode(name.trim(), StandardCharsets.UTF_8);
        HttpRequest httpRequest =
                HttpRequest.newBuilder()
                        .GET()
                        .uri(URI.create(baseURL + "?name=" + encodedName + "&language=it"))
                        .build();

        HttpResponse<String> response = client.send(httpRequest, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200)
        {
            throw new IOException("Errore: "+ response.statusCode() + "\nFallito recupero dei dati delle carte yu-gi-oh");
        }

        Gson gson = new Gson();

        //return gson.fromJson(response.body(), YuGiOhCard.class);
        // converte da testo json a oggetto java, creando istanza di YuGiOhResponse
        YuGiOhResponse info = gson.fromJson(response.body(), YuGiOhResponse.class);

        // il metodo data() dipende dal nome del record
        if (info == null || info.data() == null || info.data().isEmpty())
        {
            throw new IOException("Nessuna carta trovata per: " + name);
        }
        return info.data().getFirst();
    }

}
