package io.github.fantasy1306.telegrambot.bot;

import io.github.fantasy1306.telegrambot.YuGiOh.YuGiOhAPI;
import io.github.fantasy1306.telegrambot.YuGiOh.YuGiOhCard;
import io.github.fantasy1306.telegrambot.commands.ChatManager;
import io.github.fantasy1306.telegrambot.config.ConfigurationManager;
import io.github.fantasy1306.telegrambot.db.CardDatabase;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.send.SendPhoto;
import org.telegram.telegrambots.meta.api.objects.InputFile;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.io.ByteArrayInputStream;
import java.io.IOException;

public class MyImperfectBot implements LongPollingSingleThreadUpdateConsumer
{
    private final ConfigurationManager config = ConfigurationManager.getInstance();
    private final ChatManager chatManager;

    public MyImperfectBot(String botToken)
    {
        YuGiOhAPI api = new YuGiOhAPI();
        CardDatabase cardDb = new CardDatabase();
        TelegramClient telegramClient = new OkHttpTelegramClient(botToken);

        chatManager = new ChatManager(api, cardDb, telegramClient);
    }

    // consume() viene richiamato ogni volta che il bot esegue un Update
    @Override
    public void consume(Update update)
    {
        // controlla se update ha un messaggio e se il messaggio è un testo
        if(update.hasMessage() && update.getMessage().hasText())
        {
            long chatId = update.getMessage().getChatId();
            String userText = update.getMessage().getText();

            chatManager.handleMessage(chatId, userText);
        }
    }
}