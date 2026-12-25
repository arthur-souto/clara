package io.github.arthursouto.claraapi.infrastructure.config;

import io.github.arthursouto.claraapi.application.port.in.ReplyToMessageUseCase;
import io.github.arthursouto.claraapi.application.port.out.MessageSender;
import io.github.arthursouto.claraapi.application.usecase.ReplyToMessageService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UseCaseConfig {

    @Bean
    ReplyToMessageUseCase replyToMessageUseCase(MessageSender messageSender) {
        return new ReplyToMessageService(messageSender);
    }
}
