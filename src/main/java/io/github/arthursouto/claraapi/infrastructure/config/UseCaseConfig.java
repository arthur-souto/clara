package io.github.arthursouto.claraapi.infrastructure.config;

import io.github.arthursouto.claraapi.application.port.in.SearchCustomersUseCase;
import io.github.arthursouto.claraapi.application.port.out.CustomerDirectory;
import io.github.arthursouto.claraapi.application.usecase.SearchCustomersService;
import io.github.arthursouto.claraapi.application.port.in.ListActivitiesUseCase;
import io.github.arthursouto.claraapi.application.port.out.ActivitySource;
import io.github.arthursouto.claraapi.application.usecase.ListActivitiesService;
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
import io.github.arthursouto.claraapi.application.port.in.FindInvitationUseCase;
import io.github.arthursouto.claraapi.application.port.out.InvitationSource;
import io.github.arthursouto.claraapi.application.usecase.FindInvitationService;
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
            InstallationRegistry registry, TransactionRunner transaction, ClaraProperties properties) {
        return new RegisterInstallationService(registry, transaction, Clock.system(properties.timeZone()));
    }

    @Bean
    FindInvitationUseCase findInvitationUseCase(InvitationSource source) {
        return new FindInvitationService(source);
    }

    @Bean
    ListActivitiesUseCase listActivitiesUseCase(ActivitySource source) {
        return new ListActivitiesService(source);
    }

    /** One service for both ports, so the screen and the spreadsheet show the same appointments. */
    @Bean
    ExportAppointmentsService appointmentsService(ReportSource source, ClaraProperties properties) {
        ReportWriter writer = new ExcelReportWriter(properties.companyName(), Clock.system(properties.timeZone()));
        return new ExportAppointmentsService(source, writer);
    }

    @Bean
    SearchCustomersUseCase searchCustomersUseCase(CustomerDirectory customers) {
        return new SearchCustomersService(customers);
    }
}
