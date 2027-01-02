package io.github.fantasy1306.telegrambot.commands;

import io.github.fantasy1306.telegrambot.YuGiOh.YuGiOhAPI;
import io.github.fantasy1306.telegrambot.YuGiOh.YuGiOhCard;
import io.github.fantasy1306.telegrambot.YuGiOh.YuGiOhDeck;
import io.github.fantasy1306.telegrambot.db.DatabaseManager;
import org.telegram.telegrambots.meta.api.methods.send.SendMediaGroup;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.send.SendPhoto;
import org.telegram.telegrambots.meta.api.objects.InputFile;
import org.telegram.telegrambots.meta.api.objects.media.InputMedia;
import org.telegram.telegrambots.meta.api.objects.media.InputMediaPhoto;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class ChatManager
{
    // client, api, db
    private final TelegramClient telegramClient;
    private final YuGiOhAPI api;
    private final DatabaseManager db;
    // vari deck dal db
    private final List<YuGiOhDeck> decks = new ArrayList<>();

    public ChatManager(YuGiOhAPI api, DatabaseManager cardDatabase, TelegramClient telegramClient)
    {
        this.api = api;
        this.db = cardDatabase;
        this.telegramClient = telegramClient;

        List<String> dbDecks = db.getDeckNames();
        for(int i = 0; i < dbDecks.size(); i ++)
        {
            // creo deck
            YuGiOhDeck actualDeck = new YuGiOhDeck(dbDecks.get(i));
            // metto carte nel deck creato
            List<YuGiOhCard> cards = db.getDeckCards(actualDeck.getName());
            for(int j = 0; j < cards.size(); j ++)
            {
                actualDeck.insert(cards.get(j));
            }
            // inserisco deck completo
            decks.add(actualDeck);
        }
    }

    public void handleMessage(long chatId, String userText)
    {
        if(userText == null || userText.isBlank())
        {
            handleError(chatId, "");
            return;
        }

        // me lo divide al massimo in 2
        String[] parts = userText.split(" ", 2);
        String command = parts[0].toLowerCase();

        switch (command)
        {
            // cerca carta precisa
            case "/search" ->
            {
                if(parts.length < 2 || parts[1].isBlank())
                {
                    handleError(chatId, userText);
                    return;
                }
                searchCard(chatId, parts[1].trim());
            }

            // cerca carta random
            case "/random" -> searchRandomCard(chatId);

            // comandi per deck
            case "/deck" ->
            {
                if(parts.length < 2 || parts[1].isBlank())
                {
                    handleError(chatId, userText);
                    return;
                }

                parts = parts[1].trim().split(" ", 2);
                String command2 = parts[0].toLowerCase();
                String other = parts.length > 1 ? parts[1].trim() : "";

                switch (command2)
                {
                    // /deck create nomeDeck
                    case "create" ->
                    {
                        if(other.isBlank())
                        {
                            handleError(chatId, userText);
                            return;
                        }

                        String deckName = other.toLowerCase();
                        boolean created = db.createDeck(deckName);

                        if(!created)
                        {
                            sendText(chatId, "Mazzo \"" + deckName + "\" già esistente o nome non valido");
                            return;
                        }

                        decks.add(new YuGiOhDeck(deckName));
                        sendText(chatId, "Mazzo \"" + deckName + "\" creato");
                    }
                    // /deck add nomeCarta * nomeDeck
                    case "add" ->
                    {
                        if(!other.contains("*"))
                        {
                            sendText(chatId, "Manca *");
                            return;
                        }

                        String[] nomeNome = other.split("\\*", 2);
                        String cardName = nomeNome[0].trim();
                        String deckName = nomeNome[1].trim().toLowerCase();

                        if(cardName.isBlank() || deckName.isBlank())
                        {
                            handleError(chatId, userText);
                            return;
                        }

                        YuGiOhDeck deck = findDeckHere(deckName);
                        if(deck == null)
                        {
                            sendText(chatId, "Mazzo \"" + deckName + "\" non trovato");
                            return;
                        }

                        YuGiOhCard card = db.findByLookupKey(cardName);
                        if(card == null)
                        {
                            try
                            {
                                YuGiOhCard fromApi = api.getCardByName(cardName);
                                card = db.saveFromApi(cardName, fromApi);
                            }
                            catch (IOException | InterruptedException e)
                            {
                                sendText(chatId, "Carta \"" + cardName + "\" non trovata");
                                return;
                            }
                        }

                        boolean added = db.addCardToDeck(deckName, card.name());
                        if (!added)
                        {
                            sendText(chatId, "Impossibile aggiungere \"" + card.name() + "\" a \"" + deckName + "\"");
                            return;
                        }

                        deck.insert(card);
                        sendText(chatId, "Aggiunta carta \"" + card.name() + "\" a \"" + deckName + "\"");
                    }
                    // /deck view nomeDeck
                    case "view" ->
                    {
                        if (other.isBlank())
                        {
                            handleError(chatId, userText);
                            return;
                        }

                        String deckName = other.toLowerCase();
                        YuGiOhDeck deck = findDeckHere(deckName);

                        if (deck == null)
                        {
                            sendText(chatId, "Mazzo \"" + deckName + "\" non trovato");
                            return;
                        }

                        sendDeckImages(chatId, deck);
                    }
                    // /deck viewAll
                    case "viewall" ->
                    {
                        if(decks.isEmpty())
                        {
                            sendText(chatId, "Non hai ancora mazzi");
                            return;
                        }

                        String testo = "Mazzi disponibili:\n";
                        for(int i = 0; i < decks.size(); i++)
                        {
                            YuGiOhDeck d = decks.get(i);
                            testo += d.getName() + "\n";
                        }
                        sendText(chatId, testo.trim());
                    }
                    // /deck delete nomeDeck
                    case "delete" ->
                    {
                        if(other.isBlank())
                        {
                            handleError(chatId, userText);
                            return;
                        }

                        String deckName = other.toLowerCase();
                        YuGiOhDeck deck = findDeckHere(deckName);

                        if(deck == null)
                        {
                            sendText(chatId, "Mazzo \"" + deckName + "\" non trovato");
                            return;
                        }

                        db.deleteDeck(deckName);
                        decks.remove(deck);

                        sendText(chatId, "Mazzo \"" + deckName + "\" eliminato correttamente");
                    }
                }
            }

            default -> handleError(chatId, userText);
        }
    }

    // generico
    private void sendText(long chatId, String text)
    {
        SendMessage message = SendMessage.builder()
                .chatId(chatId)
                .text(text)
                .build();
        try
        {
            telegramClient.execute(message);
        }
        catch (TelegramApiException e)
        {
            e.printStackTrace();
        }
    }

    private void handleError(long chatId, String userText)
    {
        sendText(chatId, "Comando \"" + userText + "\" non valido");
    }

    private void searchCard(long chatId, String userText)
    {
        YuGiOhCard card = db.findByLookupKey(userText);

        // se carta manca nel database
        if(card == null)
        {
            try
            {
                YuGiOhCard theChosenOne = api.getCardByName(userText);
                card = db.saveFromApi(userText, theChosenOne);
            }
            catch (IOException | InterruptedException e)
            {
                // se non riesce a prenderla dall'API
                sendText(chatId, "Carta \"" + userText + "\" non trovata");
                return;
            }
        }

        sendMessage(chatId, userText, card);
    }

    private void searchRandomCard(long chatId)
    {
        try
        {
            YuGiOhCard theRandomOne = api.getRandomCard();
            String realName = theRandomOne.name();
            YuGiOhCard saved = db.saveFromApi(realName, theRandomOne);

            sendMessage(chatId, realName, saved);
        }
        catch (IOException | InterruptedException e)
        {
            // se non riesce a prenderla dall'API
            e.printStackTrace();
            sendText(chatId, "Carta randomica non reperibile al momento");
        }
    }

    private void sendMessage(long chatId, String userText, YuGiOhCard card)
    {
        String cardDescription = card.toString();

        // limite di 1024 caratteri per la didascalia foto su telegram
        if(cardDescription.length() > 1024)
        {
            cardDescription = cardDescription.substring(0, 1021) + "...";
        }

        // creazione messaggio da inviare (immagine + descrizione)

        byte[] croppedImage = db.getCroppedImage(userText);

        try
        {
            if(croppedImage != null && croppedImage.length > 0)
            {
                InputFile photoFile = new InputFile(new ByteArrayInputStream(croppedImage), "card.jpg");
                SendPhoto message = SendPhoto
                        .builder()
                        .chatId(chatId)
                        .photo(photoFile)
                        .caption(cardDescription)
                        .build();

                telegramClient.execute(message);
            }
            else
            {
                SendMessage message = SendMessage
                        .builder()
                        .chatId(chatId)
                        .text(cardDescription)
                        .build();

                telegramClient.execute(message);
            }
        }
        catch (TelegramApiException e)
        {
            e.printStackTrace();
        }
    }

    private YuGiOhDeck findDeckHere(String deckName)
    {
        String chosen = deckName.trim().toLowerCase();

        for(int i = 0; i < decks.size(); i++)
        {
            YuGiOhDeck d = decks.get(i);
            if(d.getName().equals(chosen))
            {
                return d;
            }
        }
        return null;
    }

    private void sendDeckImages(long chatId, YuGiOhDeck deck)
    {
        List<YuGiOhCard> cards = deck.getCards();

        if(cards.isEmpty())
        {
            sendText(chatId, deck.getName() + "\n(mazzo vuoto)");
            return;
        }

        // SendMediaGroup vuole >=2 elementi, quindi uso SendPhoto
        if(cards.size() == 1)
        {
            YuGiOhCard card = cards.get(0);
            byte[] fullImage = db.getFullImage(card.name());

            if(fullImage != null && fullImage.length > 0)
            {
                InputFile photoFile = new InputFile(new ByteArrayInputStream(fullImage), card.name() + ".jpg");
                SendPhoto photo = SendPhoto.builder()
                        .chatId(chatId)
                        .photo(photoFile)
                        .caption(deck.getName())
                        .build();
                try
                {
                    telegramClient.execute(photo);
                }
                catch (TelegramApiException e)
                {
                    e.printStackTrace();
                }
            }
            else
            {
                sendText(chatId, deck.getName());
            }
            return;
        }

        // telegram vuole <=10 foto per ogni SendMediaGroup, quindi lo allargo
        // divido tutto in batch e media per gestire più roba
        int chunkSize = 10;
        for(int i = 0; i < cards.size(); i += chunkSize)
        {
            List<YuGiOhCard> batch = cards.subList(i, Math.min(i + chunkSize, cards.size()));
            List<InputMedia> medias = new ArrayList<>();

            for(int j = 0; j < batch.size(); j++)
            {
                YuGiOhCard card = batch.get(j);
                byte[] fullImage = db.getFullImage(card.name());

                if(fullImage == null || fullImage.length == 0)
                {
                    continue;
                }

                InputMediaPhoto.InputMediaPhotoBuilder builder = InputMediaPhoto.builder()
                        .media(new ByteArrayInputStream(fullImage), card.name() + ".jpg");

                // nome del deck solo su primissima foto
                if(i == 0 && j == 0)
                {
                    builder.caption(deck.getName());
                }

                medias.add(builder.build());
            }

            if(!medias.isEmpty())
            {
                try
                {
                    SendMediaGroup group = SendMediaGroup.builder()
                            .chatId(chatId)
                            .medias(medias)
                            .build();
                    telegramClient.execute(group);
                }
                catch (TelegramApiException e)
                {
                    e.printStackTrace();
                }
            }
        }
    }

}
