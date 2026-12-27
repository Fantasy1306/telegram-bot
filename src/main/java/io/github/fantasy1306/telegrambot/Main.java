package io.github.fantasy1306.telegrambot;

import io.github.fantasy1306.telegrambot.bot.MyImperfectBot;
import io.github.fantasy1306.telegrambot.config.ConfigurationManager;
import org.telegram.telegrambots.longpolling.TelegramBotsLongPollingApplication;

import static java.lang.IO.println;

public class Main
{
    static void main()
    {
        // prendo dati dall'env
        ConfigurationManager boh = ConfigurationManager.getInstance();
        String botToken = boh.getBotToken();

        // Istanzio API del bot:
        // ogni istanza può gestire + bot, ma può eseguirne solo 1 alla volta.
        // Se lo metto nel try(...), me lo distrugge se non va a buon fine,
        // altrimenti rimane "sospeso" in memoria
        try (TelegramBotsLongPollingApplication botsApplication = new TelegramBotsLongPollingApplication())
        {
            // Registro il bot
            botsApplication.registerBot(botToken, new MyImperfectBot(botToken));
            println("MyImperfectBot è partito correttamente!");
            Thread.currentThread().join();
        }
        catch (Exception e)
        {
            e.printStackTrace();
        }
    }
}
