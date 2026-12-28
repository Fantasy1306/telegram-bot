package io.github.fantasy1306.telegrambot.YuGiOh;

import java.util.List;

public record YuGiOhCard(
        long id,
        String name,
        String type,
        String desc,
        List<CardImage> card_images
)
{
    public record CardImage(
            String image_url,
            String image_url_small,
            String image_url_cropped
    )
    {

    }

    public String getFullImageUrl()
    {
        if(card_images == null || card_images.isEmpty())
        {
            return null;
        }
        return card_images.getFirst().image_url();
    }

    public String getCroppedImageUrl()
    {
        if(card_images == null || card_images.isEmpty())
        {
            return null;
        }
        return card_images.getFirst().image_url_cropped();
    }

    @Override
    public String toString()
    {
        return "Carta n° " + id + ": " + name + "\nTipo: " + type + "\nEffetto: " + desc;
    }

}
