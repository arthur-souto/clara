package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.claraapi.messaging.application.port.in.ReadConversationUseCase;
import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.shared.domain.model.PageResult;
import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.response.ChatMessageResponse;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ConversationController {

    private final ReadConversationUseCase conversations;

    public ConversationController(ReadConversationUseCase conversations) {
        this.conversations = conversations;
    }

    @GetMapping("/api/appointments/{number}/messages")
    public ResponseEntity<PageResult<ChatMessageResponse>> messages(
            @PathVariable long number,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        var result = conversations.messages(number, new PageQuery(page, size));
        var items = result.items().stream().map(ChatMessageResponse::of).toList();
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(new PageResult<>(items, result.total(), result.page(), result.size()));
    }

    @GetMapping("/api/appointments/{number}/messages/{id}/photo")
    public ResponseEntity<byte[]> photo(@PathVariable long number, @PathVariable long id) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .cacheControl(CacheControl.noStore())
                .body(conversations.photo(number, id));
    }

    @GetMapping("/api/appointments/{number}/conversation.png")
    public ResponseEntity<byte[]> image(@PathVariable long number) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("conversa-" + number + ".png").build().toString())
                .body(conversations.image(number));
    }
}
