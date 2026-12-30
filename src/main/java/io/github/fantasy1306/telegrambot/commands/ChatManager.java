package io.github.fantasy1306.telegrambot.commands;

import io.github.fantasy1306.telegrambot.YuGiOh.YuGiOhAPI;
import io.github.fantasy1306.telegrambot.YuGiOh.YuGiOhCard;
import io.github.fantasy1306.telegrambot.db.CardDatabase;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.send.SendPhoto;
import org.telegram.telegrambots.meta.api.objects.InputFile;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Locale;

public class ChatManager
{
    // client, api, db
    private final TelegramClient telegramClient;
    private final YuGiOhAPI api;
    private final CardDatabase cardDb;

    public ChatManager(TelegramClient telegramClient, YuGiOhAPI api, CardDatabase cardDatabase)
    {
        this.telegramClient = telegramClient;
        this.api = api;
        this.cardDb = cardDatabase;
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
                searchCard(chatId, parts[1], true);
            }

            // cerca carta random
            case "/random" ->
            {
                searchCard(chatId, "", false);
            }

            // crea nuovo deck vuoto
            case "/create" ->
            {

            }

            // visualizza deck
            case "/view" ->
            {
                if(parts[1].equals("deck"))
                {
                    // selezionato
                }
                else if(parts[1].equals("decks"))
                {
                    // tutti
                }
                else
                {
                    handleError(chatId, userText);
                }
            }

            default -> handleError(chatId, userText);
        }
    }

    private void handleError(long chatId, String userText)
    {
        SendMessage errorMessage = SendMessage.builder()
                .chatId(chatId)
                .text("Comando \"" + userText + "\" non valido")
                .build();
        try
        {
            telegramClient.execute(errorMessage);
        }
        catch (TelegramApiException er)
        {
            er.printStackTrace();
        }
    }

    private void searchCard(long chatId, String userText, boolean isSearching)
    {
        YuGiOhCard card = cardDb.findByLookupKey(userText);

        // se carta manca nel database
        if(card == null)
        {
            try
            {
                YuGiOhCard theChosenOne = api.getCardByName(userText, isSearching);
                card = cardDb.saveFromApi(userText, theChosenOne);
            }
            catch (IOException | InterruptedException e)
            {
                // se non riesce a prenderla dall'API
                SendMessage errorMessage = SendMessage.builder()
                        .chatId(chatId)
                        .text("Carta " + userText + " non trovata")
                        .build();
                try
                {
                    telegramClient.execute(errorMessage);
                }
                catch (TelegramApiException er)
                {
                    er.printStackTrace();
                }
                return;
            }
        }

        String cardDescription = card.toString();

        // limite di 1024 caratteri per la didascalia foto su telegram
        if(cardDescription.length() > 1024)
        {
            cardDescription = cardDescription.substring(0, 1021) + "...";
        }

        // creazione messaggio da inviare (immagine + descrizione)

        byte[] croppedImage = cardDb.getCroppedImage(userText);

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

}
