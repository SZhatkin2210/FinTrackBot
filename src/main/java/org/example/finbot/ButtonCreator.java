package org.example.finbot;

import org.example.finbot.TrackingService.Entityes.Category;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;

import java.util.ArrayList;
import java.util.List;

@Component
public class ButtonCreator {

    public InlineKeyboardMarkup createModifierButtons(){
        InlineKeyboardButton cancelButton = new InlineKeyboardButton("❌ Отменить");
        cancelButton.setCallbackData("cancel");

        InlineKeyboardButton changeCategoryButton = new InlineKeyboardButton("Другая категория");
        changeCategoryButton.setCallbackData("changeCategory");

        List<List<InlineKeyboardButton>> keyboardButtons = List.of(List.of(cancelButton, changeCategoryButton));

        InlineKeyboardMarkup keyboardMarkup = new InlineKeyboardMarkup();
        keyboardMarkup.setKeyboard(keyboardButtons);
        return keyboardMarkup;
    }

    public InlineKeyboardMarkup createAllCategoriesButtons(){
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();
        List<InlineKeyboardButton> currentRow = new ArrayList<>();

        for(Category category : Category.values()){
            InlineKeyboardButton button = new InlineKeyboardButton(category.getEmoji() + " " + category.getDisplayName());
            button.setCallbackData("Category: " + category.name());
            currentRow.add(button);

            if(currentRow.size() == 2){
                rows.add(currentRow);
                currentRow = new ArrayList<>();
            }
        }

        if(currentRow.size() > 0){
            rows.add(currentRow);
        }

        InlineKeyboardMarkup keyboardMarkup = new InlineKeyboardMarkup();
        keyboardMarkup.setKeyboard(rows);
        return keyboardMarkup;
    }
}
