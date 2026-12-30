package io.github.arthursouto.claraapi.messaging.infrastructure.config;

import io.github.arthursouto.claraapi.messaging.application.port.out.MessageSender;
import io.github.arthursouto.claraapi.messaging.application.port.out.PhotoSource;
import io.github.arthursouto.claraapi.messaging.domain.model.Channel;
import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.channel.ChannelMessageSender;
import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.channel.ChannelPhotoSource;
import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.telegram.TelegramMessageSender;
import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.telegram.TelegramPhotoSource;
import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.whatsapp.WhatsAppMessageSender;
import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.whatsapp.WhatsAppPhotoSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.net.http.HttpClient;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Telegram is always there; WhatsApp joins it when configured. */
@Configuration
@EnableConfigurationProperties(WhatsAppProperties.class)
public class ChannelConfig {

    @Bean
    @Primary
    MessageSender channelMessageSender(TelegramMessageSender telegram, WhatsAppProperties whatsApp) {
        Map<Channel, MessageSender> senders = new EnumMap<>(Channel.class);
        senders.put(Channel.TELEGRAM, telegram);
        if (whatsApp.enabled()) {
            senders.put(Channel.WHATSAPP, new WhatsAppMessageSender(client(whatsApp), whatsApp.phoneNumberId()));
        }
        return new ChannelMessageSender(senders);
    }

    @Bean
    @Primary
    PhotoSource channelPhotoSource(TelegramPhotoSource telegram, WhatsAppProperties whatsApp) {
        PhotoSource source = whatsApp.enabled()
                ? new WhatsAppPhotoSource(client(whatsApp),
                        List.of("fbsbx.com", "facebook.com", URI.create(whatsApp.apiUrl()).getHost()))
                : null;
        return new ChannelPhotoSource(telegram, source);
    }

    private static RestClient client(WhatsAppProperties properties) {
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(properties.connectTimeout()).build());
        requestFactory.setReadTimeout(properties.readTimeout());
        return RestClient.builder()
                .baseUrl(properties.apiUrl())
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.accessToken())
                .requestFactory(requestFactory)
                .build();
    }
}
