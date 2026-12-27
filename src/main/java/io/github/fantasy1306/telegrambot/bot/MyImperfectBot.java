package io.github.fantasy1306.telegrambot.bot;

import io.github.fantasy1306.telegrambot.YuGiOh.YuGiOhAPI;
import io.github.fantasy1306.telegrambot.YuGiOh.YuGiOhCard;
import io.github.fantasy1306.telegrambot.config.ConfigurationManager;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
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
        if (update.hasMessage() && update.getMessage().hasText())
        {
            // oggetto per mandare messaggio


            // per ora copia solo quello che scrive utente
            //String message_text = update.getMessage().getText();

            // contenuto del messaggio Pokemon
            YuGiOhAPI api = new YuGiOhAPI();
            YuGiOhCard card;

            try
            {
                card = api.getCardByName(update.getMessage().getText());
            }
            catch (IOException | InterruptedException e)
            {
                throw new RuntimeException(e);
            }

            String message_text = card.toString();
            long chat_id = update.getMessage().getChatId();

            // creo oggetto messaggio da inviare
            SendMessage message = SendMessage
                    .builder()
                    .chatId(chat_id)
                    .text(message_text)
                    .build();
            try
            {
                // invia il messaggio preparato
                telegramClient.execute(message);
            } catch (TelegramApiException e)
            {
                e.printStackTrace();
            }
        }
    }
}