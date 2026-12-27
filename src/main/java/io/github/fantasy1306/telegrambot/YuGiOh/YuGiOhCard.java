package io.github.fantasy1306.telegrambot.YuGiOh;

public record YuGiOhCard(
                            long id,
                            String name,
                            String type
                        )
{
    @Override
    public String toString()
    {
        return "Carta n° " + id + ": " + name + "\t" + type;
    }

}
