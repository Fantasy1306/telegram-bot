package io.github.fantasy1306.telegrambot.bot;

import io.github.fantasy1306.telegrambot.YuGiOh.YuGiOhAPI;
import io.github.fantasy1306.telegrambot.YuGiOh.YuGiOhCard;
import io.github.fantasy1306.telegrambot.config.ConfigurationManager;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.send.SendPhoto;
import org.telegram.telegrambots.meta.api.objects.InputFile;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.io.IOException;

public class MyImperfectBot implements LongPollingSingleThreadUpdateConsumer
{
    // prendo dati dall'env
    ConfigurationManager boh = ConfigurationManager.getInstance();

    // istanza del client
    TelegramClient telegramClient = new OkHttpTelegramClient(boh.getBotToken());

    public MyImperfectBot(String botToken)
    {
        telegramClient = new OkHttpTelegramClient(botToken);
    }

    // consume() viene richiamato ogni volta che il bot esegue un Update
    @Override
    public void consume(Update update)
    {
        // controlla se update ha un messaggio e se il messaggio è un testo
        if(update.hasMessage() && update.getMessage().hasText())
        {
            long chat_id = update.getMessage().getChatId();
            String user_text = update.getMessage().getText();

            YuGiOhAPI api = new YuGiOhAPI();
            YuGiOhCard card;

            try
            {
                card = api.getCardByName(user_text);
            }
            catch (IOException | InterruptedException e)
            {
                SendMessage errorMessage = SendMessage.builder()
                        .chatId(chat_id)
                        .text("Carta " + user_text + " non trovata")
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

            String croppedImageUrl = card.getCroppedImageUrl();
            String cardDescription = card.toString();

            // limite di 1024 caratteri per la didascalia foto su telegram
            if(cardDescription.length() > 1024)
            {
                cardDescription = cardDescription.substring(0, 1021) + "...";
            }

            // creo oggetto messaggio da inviare


            try
            {
                if(croppedImageUrl != null)
                {
                    SendPhoto message = SendPhoto
                            .builder()
                            .chatId(chat_id)
                            .photo(new InputFile(croppedImageUrl))
                            .caption(cardDescription)
                            .build();

                    telegramClient.execute(message);
                }
                else
                {
                    SendMessage message = SendMessage
                            .builder()
                            .chatId(chat_id)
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
}