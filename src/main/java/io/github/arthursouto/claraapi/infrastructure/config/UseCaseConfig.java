package io.github.arthursouto.claraapi.infrastructure.config;

import io.github.arthursouto.claraapi.application.port.in.RegisterInstallationUseCase;
import io.github.arthursouto.claraapi.application.port.out.InstallationRegistry;
import io.github.arthursouto.claraapi.application.usecase.RegisterInstallationService;
import io.github.arthursouto.claraapi.application.port.in.ReplyToMessageUseCase;
import io.github.arthursouto.claraapi.application.port.in.StartConversationUseCase;
import io.github.arthursouto.claraapi.application.port.out.InstallationRepository;
import io.github.arthursouto.claraapi.application.port.out.MessageSender;
import io.github.arthursouto.claraapi.application.port.out.TransactionRunner;
import io.github.arthursouto.claraapi.application.usecase.StartConversationService;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import io.github.arthursouto.claraapi.application.usecase.ReplyToMessageService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(ClaraProperties.class)
public class UseCaseConfig {

    @Bean
    ReplyToMessageUseCase replyToMessageUseCase(MessageSender messageSender) {
        return new ReplyToMessageService(messageSender);
    }

    @Bean
    StartConversationUseCase startConversationUseCase(
            InstallationRepository installations,
            TransactionRunner transaction,
            MessageSender messageSender,
            ClaraProperties properties) {
        return new StartConversationService(installations, transaction, messageSender, properties.companyName());
    }

    @Bean
    RegisterInstallationUseCase registerInstallationUseCase(
            InstallationRegistry registry, TransactionRunner transaction) {
        return new RegisterInstallationService(registry, transaction);
    }
}
