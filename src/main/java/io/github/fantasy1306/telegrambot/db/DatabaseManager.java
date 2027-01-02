package io.github.fantasy1306.telegrambot.db;

import io.github.fantasy1306.telegrambot.YuGiOh.YuGiOhCard;
import io.github.fantasy1306.telegrambot.YuGiOh.YuGiOhDeck;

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
import java.util.ArrayList;
import java.util.List;

public class DatabaseManager
{
    private final String dbURL = "jdbc:sqlite:yugioh.db";
    private final HttpClient httpClient = HttpClient.newHttpClient();

    public DatabaseManager()
    {
        initTable();
    }

    private void initTable()
    {
        // BLOB = Binary Large Object
        String createCardsSql = """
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

        // deck con nome e id
        String createDecksSql = """
                CREATE TABLE IF NOT EXISTS decks (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    name TEXT UNIQUE NOT NULL
                )
                """;

        // tramite per deck e carte
        // ON DELETE CASCADE -> se elimino deck, elimina le righe collegate
        String createDeckCardsSql = """
                CREATE TABLE IF NOT EXISTS deck_cards (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    deck_id INTEGER NOT NULL,
                    card_id INTEGER NOT NULL,
                    FOREIGN KEY (deck_id) REFERENCES decks(id) ON DELETE CASCADE,
                    FOREIGN KEY (card_id) REFERENCES cards(id)
                )
                """;

        try (Connection c = DriverManager.getConnection(dbURL);
             // esegue la query completa
             Statement query = c.createStatement())
        {
            // PRAGMA... per fa funzionare ...CASCADE
            query.execute("PRAGMA foreign_keys = ON;");
            query.execute(createCardsSql);
            query.execute(createDecksSql);
            query.execute(createDeckCardsSql);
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

    // controllo per creazione deck corretta
    public boolean createDeck(String name)
    {
        if(name == null || name.isBlank())
        {
            return false;
        }

        //mazzi solo con lettere minuscole

        String sql = "INSERT OR IGNORE INTO decks (name) VALUES (?)";

        try (Connection c = DriverManager.getConnection(dbURL);
             PreparedStatement query = c.prepareStatement(sql))
        {
            query.setString(1, readableName(name));

            // mazzo non esisteva -> viene creato
            return query.executeUpdate() > 0;
        }
        catch (SQLException e)
        {
            e.printStackTrace();
            return false;
        }
    }

    private Integer getDeckId(Connection c, String name) throws SQLException
    {
        String sql = "SELECT id FROM decks WHERE name = ?";
        try (PreparedStatement query = c.prepareStatement(sql))
        {
            query.setString(1, readableName(name));
            ResultSet r = query.executeQuery();

            if(r.next())
            {
                return r.getInt("id");
            }
            return null;
        }
    }

    // sempre di controllo
    public boolean addCardToDeck(String dN, String cN)
    {
        if(dN == null || dN.isBlank() || cN == null || cN.isBlank())
        {
            return false;
        }

        String insertSql = "INSERT INTO deck_cards (deck_id, card_id) VALUES (?, ?)";

        try (Connection c = DriverManager.getConnection(dbURL))
        {
            Integer deckId = getDeckId(c, dN);
            if (deckId == null)
            {
                return false;
            }

            Long cardId = null;
            String findCardSql = "SELECT id FROM cards WHERE lookup_key = ? OR name = ?";
            try (PreparedStatement cardQuery = c.prepareStatement(findCardSql))
            {
                cardQuery.setString(1, readableName(cN));
                cardQuery.setString(2, readableName(cN));
                ResultSet r = cardQuery.executeQuery();
                if (r.next())
                {
                    cardId = r.getLong("id");
                }
            }

            if(cardId == null)
            {
                return false;
            }

            try (PreparedStatement insertQuery = c.prepareStatement(insertSql))
            {
                insertQuery.setInt(1, deckId);
                insertQuery.setLong(2, cardId);

                return insertQuery.executeUpdate() > 0;
            }
        }
        catch (SQLException e)
        {
            e.printStackTrace();
            return false;
        }
    }

    public void deleteDeck(String deckName)
    {
        if(deckName == null || deckName.isBlank())
        {
            return;
        }

        String sql = " DELETE FROM decks WHERE name = ? ";

        try (Connection c = DriverManager.getConnection(dbURL);
             PreparedStatement query = c.prepareStatement(sql))
        {
            query.setString(1, readableName(deckName));
            query.executeUpdate();
        }
        catch (SQLException e)
        {
            e.printStackTrace();
        }
    }

    public List<String> getDeckNames()
    {
        List<String> names = new ArrayList<>();
        String sql = "SELECT name FROM decks";

        try (Connection c = DriverManager.getConnection(dbURL);
             PreparedStatement query = c.prepareStatement(sql);
             ResultSet r = query.executeQuery())
        {
            while(r.next())
            {
                names.add(r.getString("name"));
            }
        }
        catch (SQLException e)
        {
            e.printStackTrace();
        }

        return names;
    }

    public List<YuGiOhCard> getDeckCards(String deckName)
    {
        List<YuGiOhCard> cards = new ArrayList<>();

        if (deckName == null || deckName.isBlank())
        {
            return cards;
        }

        String sql = """
            SELECT c.id, c.name, c.type, c.desc
            FROM deck_cards dc
            JOIN decks d ON dc.deck_id = d.id
            JOIN cards c ON dc.card_id = c.id
            WHERE d.name = ?
            """;

        try (Connection c = DriverManager.getConnection(dbURL);
             PreparedStatement query = c.prepareStatement(sql))
        {
            query.setString(1, readableName(deckName));
            ResultSet r = query.executeQuery();

            while(r.next())
            {
                YuGiOhCard card = new YuGiOhCard(
                        r.getLong("id"),
                        r.getString("name"),
                        r.getString("type"),
                        r.getString("desc"),
                        null
                );
                cards.add(card);
            }
        }
        catch (SQLException e)
        {
            e.printStackTrace();
        }

        return cards;
    }
}