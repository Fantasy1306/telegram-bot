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
    private final HttpClient client;

    public YuGiOhAPI()
    {
        this.client = HttpClient.newBuilder()
                // per gestire /random che ridireziona il sito alla carta specifica
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public YuGiOhCard getCardByName(String name) throws InterruptedException, IOException
    {
        String encodedName = URLEncoder.encode(name.trim(), StandardCharsets.UTF_8);
        String total = "cardinfo.php?name=" + encodedName + "&language=it";

        YuGiOhResponse info = response(total);

        // il metodo data() dipende dal nome del record
        if(info == null || info.data() == null || info.data().isEmpty())
        {
            throw new IOException("Nessuna carta trovata per: " + name);
        }
        return info.data().getFirst();
    }

    public YuGiOhCard getRandomCard() throws InterruptedException, IOException
    {
        String total = "randomcard.php?language=it";

        YuGiOhResponse info = response(total);

        // il metodo data() dipende dal nome del record
        if(info == null || info.data() == null || info.data().isEmpty())
        {
            throw new IOException("Nessuna carta randomica trovata");
        }
        return info.data().getFirst();
    }

    private YuGiOhResponse response(String plusURL) throws IOException, InterruptedException
    {
        String baseURL = "https://db.ygoprodeck.com/api/v7/";

        HttpRequest httpRequest =
                HttpRequest.newBuilder()
                        .GET()
                        .uri(URI.create(baseURL + plusURL))
                        .build();

        HttpResponse<String> response = client.send(httpRequest, HttpResponse.BodyHandlers.ofString());

        if(response.statusCode() != 200)
        {
            throw new IOException("Errore: "+ response.statusCode() + "\nFallito recupero dei dati della carta yu-gi-oh");
        }

        Gson gson = new Gson();

        //return gson.fromJson(response.body(), YuGiOhCard.class);
        // converte da testo json a oggetto java, creando istanza di YuGiOhResponse
        YuGiOhResponse info = gson.fromJson(response.body(), YuGiOhResponse.class);

        return info;
    }

}
