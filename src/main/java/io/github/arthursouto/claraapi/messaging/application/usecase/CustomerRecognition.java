package io.github.arthursouto.claraapi.messaging.application.usecase;

import io.github.arthursouto.claraapi.messaging.application.port.out.CustomerContacts;
import io.github.arthursouto.claraapi.messaging.domain.model.Channel;
import io.github.arthursouto.claraapi.messaging.domain.model.ChatId;
import io.github.arthursouto.claraapi.customers.domain.model.Contact;
import io.github.arthursouto.claraapi.customers.domain.model.PhoneNumber;

import java.util.List;

/** Says who is writing. On Telegram the invitation link already did it; on WhatsApp the phone does. */
public class CustomerRecognition {

    private final CustomerContacts contacts;

    public CustomerRecognition(CustomerContacts contacts) {
        this.contacts = contacts;
    }

    boolean recognizes(ChatId chatId) {
        if (chatId.channel() != Channel.WHATSAPP || contacts.isLinked(chatId)) {
            return true;
        }
        PhoneNumber phone = PhoneNumber.of(Long.toString(chatId.value()));
        List<Contact> matches = contacts.withPhoneEnding(phone.ending()).stream()
                .filter(contact -> PhoneNumber.of(contact.phone()).equals(phone))
                .toList();
        // With two customers on one number there is no telling who is writing, so nothing is shown.
        if (matches.size() != 1) {
            return false;
        }
        contacts.link(matches.getFirst().customer(), chatId);
        return true;
    }
}
