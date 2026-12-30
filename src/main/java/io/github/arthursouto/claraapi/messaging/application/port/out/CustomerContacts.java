package io.github.arthursouto.claraapi.messaging.application.port.out;

import io.github.arthursouto.claraapi.messaging.domain.model.ChatId;
import io.github.arthursouto.claraapi.customers.domain.model.Contact;

import java.util.List;

/** Ties a channel that knows people by phone, as WhatsApp does, to the registered customers. */
public interface CustomerContacts {

    boolean isLinked(ChatId chatId);

    /** Customers whose phone ends with these digits. */
    List<Contact> withPhoneEnding(String digits);

    void link(long customer, ChatId chatId);
}
