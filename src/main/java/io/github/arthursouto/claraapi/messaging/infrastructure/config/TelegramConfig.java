package io.github.arthursouto.claraapi.messaging.infrastructure.config;

import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.telegram.TelegramPhotoSource;
import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.telegram.TelegramMessageSender;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;

@Configuration
@EnableConfigurationProperties(TelegramProperties.class)
public class TelegramConfig {

    @Bean
    TelegramMessageSender telegramMessageSender(TelegramProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.connectTimeout())
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.readTimeout());
        RestClient restClient = RestClient.builder()
                .baseUrl(properties.apiUrl() + "/bot" + properties.botToken())
                .requestFactory(requestFactory)
                .build();
        return new TelegramMessageSender(restClient);
    }

    @Bean
    TelegramPhotoSource telegramPhotoSource(TelegramProperties properties) {
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(properties.connectTimeout()).build());
        requestFactory.setReadTimeout(properties.readTimeout());
        RestClient.Builder builder = RestClient.builder().requestFactory(requestFactory);
        return new TelegramPhotoSource(
                builder.clone().baseUrl(properties.apiUrl() + "/bot" + properties.botToken()).build(),
                builder.clone().baseUrl(properties.apiUrl() + "/file/bot" + properties.botToken()).build());
    }
}
