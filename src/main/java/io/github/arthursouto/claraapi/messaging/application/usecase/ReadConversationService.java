package io.github.arthursouto.claraapi.messaging.application.usecase;

import io.github.arthursouto.claraapi.messaging.application.port.in.ReadConversationUseCase;
import io.github.arthursouto.claraapi.messaging.application.port.out.ConversationArchive;
import io.github.arthursouto.claraapi.messaging.application.port.out.ConversationImage;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.claraapi.messaging.domain.model.ChatMessage;
import io.github.arthursouto.claraapi.messaging.domain.model.ConversationSession;
import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.shared.domain.model.PageResult;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ReadConversationService implements ReadConversationUseCase {

    /** Bounds the size of the picture; a session has far fewer. */
    static final int IMAGE_LIMIT = 200;

    private final ConversationArchive archive;
    private final ConversationImage renderer;

    public ReadConversationService(ConversationArchive archive, ConversationImage renderer) {
        this.archive = archive;
        this.renderer = renderer;
    }

    @Override
    public PageResult<ChatMessage> messages(long appointment, PageQuery page) {
        session(appointment);
        return archive.messages(appointment, page);
    }

    @Override
    public byte[] photo(long appointment, long message) {
        return archive.message(appointment, message)
                .map(ChatMessage::photoId)
                .flatMap(archive::attachment)
                .orElseThrow(() -> new ResourceNotFoundException("This message has no kept photo"));
    }

    @Override
    public byte[] image(long appointment) {
        ConversationSession session = session(appointment);
        List<ChatMessage> messages = archive.latest(appointment, IMAGE_LIMIT);
        if (messages.isEmpty()) {
            throw new ResourceNotFoundException("This appointment has no kept conversation");
        }
        long total = archive.messages(appointment, new PageQuery(0, 1)).total();
        Map<String, byte[]> photos = new HashMap<>();
        messages.stream()
                .map(ChatMessage::photoId)
                .filter(id -> id != null)
                .forEach(id -> archive.attachment(id).ifPresent(content -> photos.put(id, content)));
        return renderer.png(session, messages, total - messages.size(), photos);
    }

    private ConversationSession session(long appointment) {
        return archive.session(appointment)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
    }
}
