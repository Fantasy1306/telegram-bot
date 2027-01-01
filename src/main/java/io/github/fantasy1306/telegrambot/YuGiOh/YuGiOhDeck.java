package io.github.fantasy1306.telegrambot.YuGiOh;

import java.util.ArrayList;
import java.util.List;

public class YuGiOhDeck
{
    private final String name;
    private final List<YuGiOhCard> cards;

    public YuGiOhDeck(String name)
    {
        this.name = name;
        this.cards = new ArrayList<>();
    }

    // inserisci carta nel deck
    public void insert(YuGiOhCard selected)
    {
        cards.add(selected);
    }

    // rimuovi carta
    public void remove(YuGiOhCard selected)
    {
        cards.remove(selected);
    }

    public String getName()
    {
        return this.name;
    }

    public List<YuGiOhCard> getCards()
    {
        return this.cards;
    }
}
