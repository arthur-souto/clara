package io.github.arthursouto.claraapi.infrastructure.config;

import io.github.arthursouto.claraapi.application.port.in.ExportAppointmentsUseCase;
import io.github.arthursouto.claraapi.application.port.out.ReportSource;
import io.github.arthursouto.claraapi.application.port.out.ReportWriter;
import io.github.arthursouto.claraapi.application.usecase.ExportAppointmentsService;
import io.github.arthursouto.claraapi.infrastructure.adapter.out.report.ExcelReportWriter;
import java.time.Clock;
import io.github.arthursouto.claraapi.application.port.out.ProcessedMessages;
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
    ReplyToMessageUseCase replyToMessageUseCase(
            InstallationRepository installations,
            TransactionRunner transaction,
            MessageSender messageSender,
            ProcessedMessages processed,
            ClaraProperties properties) {
        return new ReplyToMessageService(
                installations,
                transaction,
                messageSender,
                processed,
                properties.companyName(),
                Clock.system(properties.timeZone()));
    }

    @Bean
    StartConversationUseCase startConversationUseCase(
            InstallationRepository installations,
            TransactionRunner transaction,
            MessageSender messageSender,
            ProcessedMessages processed,
            ClaraProperties properties) {
        return new StartConversationService(
                installations, transaction, messageSender, processed, properties.companyName());
    }

    @Bean
    RegisterInstallationUseCase registerInstallationUseCase(
            InstallationRegistry registry, TransactionRunner transaction) {
        return new RegisterInstallationService(registry, transaction);
    }

    @Bean
    ExportAppointmentsUseCase exportAppointmentsUseCase(ReportSource source, ClaraProperties properties) {
        ReportWriter writer = new ExcelReportWriter(properties.companyName(), Clock.system(properties.timeZone()));
        return new ExportAppointmentsService(source, writer);
    }
}
