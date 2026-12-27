package org.example.finbot;

import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.api.objects.Message;

public interface MessageSender {
    Message sendMessage(SendMessage msg);
    Message sendMessage(EditMessageText msg);
}
