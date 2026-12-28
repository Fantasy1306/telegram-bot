package io.github.fantasy1306.telegrambot.db;

import io.github.fantasy1306.telegrambot.YuGiOh.YuGiOhCard;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class CardDatabase
{
    private final String dbURL = "jdbc:sqlite:yugioh.db";
    private final HttpClient httpClient = HttpClient.newHttpClient();

    public CardDatabase()
    {
        initTable();
    }

    private void initTable()
    {
        // BLOB = Binary Large Object
        String sql = """
                CREATE TABLE IF NOT EXISTS cards (
                    id INTEGER PRIMARY KEY,
                    lookup_key TEXT UNIQUE NOT NULL,
                    name TEXT NOT NULL,
                    type TEXT NOT NULL,
                    desc TEXT NOT NULL,
                    cropped_image BLOB,
                    full_image BLOB
                )
                """;
        try (Connection c = DriverManager.getConnection(dbURL);
             // esegue la query completa
             Statement query = c.createStatement())
        {
            query.execute(sql);
        }
        catch (SQLException e)
        {
            throw new RuntimeException("Errore inizializzazione database SQLite", e);
        }
    }

    // trova la carta nel database
    public YuGiOhCard findByLookupKey(String n)
    {
        String name = readableName(n);
        String sql = """
                SELECT id, name, type, desc, cropped_image, full_image
                FROM cards
                WHERE lookup_key = ?
                """;

        try (Connection c = DriverManager.getConnection(dbURL);
             // esegue la query con ?
             PreparedStatement query = c.prepareStatement(sql))
        {
            query.setString(1, name);

            ResultSet r = query.executeQuery();

            if(r.next())
            {
                return new YuGiOhCard(
                        r.getLong("id"),
                        r.getString("name"),
                        r.getString("type"),
                        r.getString("desc"),
                        null
                );
            }
        }
        catch (SQLException e)
        {
            e.printStackTrace();
        }
        return null;
    }

    // API -> database
    public YuGiOhCard saveFromApi(String n, YuGiOhCard card) throws IOException, InterruptedException
    {
        String name = readableName(n);
        // immagini = sequenze di byte
        byte[] croppedBytes = downloadImage(card.getCroppedImageUrl());
        byte[] fullBytes = downloadImage(card.getFullImageUrl());

        String sql = """
                INSERT OR REPLACE INTO cards (id, lookup_key, name, type, desc, cropped_image, full_image)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection c = DriverManager.getConnection(dbURL);
             PreparedStatement query = c.prepareStatement(sql))
        {
            query.setLong(1, card.id());
            query.setString(2, name);
            query.setString(3, card.name());
            query.setString(4, card.type());
            query.setString(5, card.desc());
            query.setBytes(6, croppedBytes);
            query.setBytes(7, fullBytes);
            query.executeUpdate();
        }
        catch (SQLException e)
        {
            e.printStackTrace();
        }
        return card;
    }

    // per non mandare troppe richieste
    private byte[] downloadImage(String imageUrl) throws IOException, InterruptedException
    {
        if(imageUrl == null || imageUrl.isBlank())
        {
            return null;
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(imageUrl))
                .GET()
                .build();

        HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());

        if(response.statusCode() != 200)
        {
            return null;
        }
        return response.body();
    }

    private String readableName(String fakeName)
    {
        return fakeName.trim().toLowerCase();
    }

    public byte[] getCroppedImage(String n)
    {
        String key = readableName(n);
        String sql = """
            SELECT cropped_image
            FROM cards
            WHERE lookup_key = ?
            """;

        try (Connection c = DriverManager.getConnection(dbURL);
             PreparedStatement query = c.prepareStatement(sql))
        {
            query.setString(1, key);
            ResultSet r = query.executeQuery();

            if(r.next())
            {
                return r.getBytes("cropped_image");
            }
        }
        catch (SQLException e)
        {
            e.printStackTrace();
        }
        return null;
    }

    public byte[] getFullImage(String n)
    {
        String key = readableName(n);
        String sql = """
            SELECT full_image
            FROM cards
            WHERE lookup_key = ?
            """;

        try (Connection c = DriverManager.getConnection(dbURL);
             PreparedStatement query = c.prepareStatement(sql))
        {
            query.setString(1, key);
            ResultSet r = query.executeQuery();

            if(r.next())
            {
                return r.getBytes("full_image");
            }
        }
        catch (SQLException e)
        {
            e.printStackTrace();
        }
        return null;
    }
}