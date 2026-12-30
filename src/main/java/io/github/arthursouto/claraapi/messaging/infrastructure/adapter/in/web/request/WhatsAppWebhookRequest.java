package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.request;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/** The parts of a Cloud API notification that the application reads. */
public record WhatsAppWebhookRequest(List<Entry> entry) {

    public record Entry(List<Change> changes) {
    }

    public record Change(Value value) {
    }

    public record Value(Metadata metadata, List<Message> messages, List<Status> statuses) {
    }

    public record Metadata(@JsonProperty("phone_number_id") String phoneNumberId) {
    }

    public record Message(String id, String from, String type, Text text, Position location, Media image,
            Button button, Interactive interactive) {
    }

    public record Text(String body) {
    }

    public record Position(Double latitude, Double longitude) {
    }

    public record Media(String id) {
    }

    public record Button(String payload) {
    }

    public record Interactive(@JsonProperty("button_reply") Reply buttonReply,
            @JsonProperty("list_reply") Reply listReply) {
    }

    public record Reply(String id) {
    }

    public record Status(String id, String status, List<Error> errors) {
    }

    public record Error(Integer code) {
    }
}
