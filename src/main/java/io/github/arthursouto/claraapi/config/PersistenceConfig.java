package io.github.arthursouto.claraapi.config;

import io.github.arthursouto.claraapi.customers.infrastructure.adapter.out.persistence.JdbcAddressReviews;
import io.github.arthursouto.claraapi.customers.application.port.out.AddressReviews;
import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.socket.NotifyingConversationArchive;
import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.socket.PanelEvents;
import io.github.arthursouto.claraapi.messaging.application.port.out.AttendanceQueue;
import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.persistence.JdbcAttendanceQueue;
import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.persistence.JdbcConversationArchive;
import io.github.arthursouto.claraapi.messaging.application.port.out.ConversationArchive;
import io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.out.persistence.JdbcPhotoReviews;
import io.github.arthursouto.claraapi.scheduling.application.port.out.PhotoReviews;
import io.github.arthursouto.claraapi.scheduling.application.port.out.VisitLedger;
import io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.out.persistence.JdbcVisitLedger;
import io.github.arthursouto.claraapi.messaging.application.port.out.ConfirmationSchedule;
import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.persistence.JdbcConfirmationSchedule;
import io.github.arthursouto.claraapi.customers.application.port.out.CustomerAdministration;
import io.github.arthursouto.claraapi.customers.infrastructure.adapter.out.persistence.JdbcCustomerAdministration;
import io.github.arthursouto.claraapi.identity.application.port.out.UserAdministration;
import io.github.arthursouto.claraapi.identity.infrastructure.adapter.out.persistence.JdbcUserAdministration;
import io.github.arthursouto.claraapi.customers.application.port.out.CustomerDirectory;
import io.github.arthursouto.claraapi.customers.infrastructure.adapter.out.persistence.JdbcCustomerDirectory;
import io.github.arthursouto.claraapi.scheduling.application.port.out.ReportSource;
import io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.out.persistence.JdbcReportSource;
import io.github.arthursouto.claraapi.messaging.application.port.out.CustomerContacts;
import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.persistence.JdbcCustomerContacts;
import io.github.arthursouto.claraapi.messaging.application.port.out.ProcessedMessages;
import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.persistence.JdbcProcessedMessages;
import org.springframework.jdbc.core.simple.JdbcClient;
import io.github.arthursouto.claraapi.scheduling.application.port.out.InstallationRegistry;
import io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.out.persistence.JpaInstallationRegistry;
import io.github.arthursouto.claraapi.scheduling.application.port.out.InstallationRepository;
import io.github.arthursouto.claraapi.shared.application.port.out.TransactionRunner;
import io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.out.persistence.JpaInstallationRepository;
import io.github.arthursouto.claraapi.shared.infrastructure.adapter.out.persistence.SpringTransactionRunner;
import io.github.arthursouto.claraapi.customers.infrastructure.adapter.out.persistence.repository.CustomerJpaRepository;
import io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.out.persistence.repository.InstallationJpaRepository;
import io.github.arthursouto.claraapi.reporting.application.port.out.ActivitySource;
import io.github.arthursouto.claraapi.reporting.infrastructure.adapter.out.persistence.JdbcActivitySource;
import io.github.arthursouto.claraapi.messaging.application.port.out.InvitationSource;
import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.persistence.JdbcInvitationSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration
public class PersistenceConfig {

    @Bean
    InstallationRepository installationRepository(
            InstallationJpaRepository installations, CustomerJpaRepository customers, JdbcClient jdbc) {
        return new JpaInstallationRepository(installations, customers, jdbc);
    }

    @Bean
    TransactionRunner transactionRunner(TransactionTemplate transactionTemplate) {
        return new SpringTransactionRunner(transactionTemplate);
    }

    @Bean
    InstallationRegistry installationRegistry(
            InstallationJpaRepository installations, CustomerJpaRepository customers) {
        return new JpaInstallationRegistry(installations, customers);
    }

    @Bean
    CustomerContacts customerContacts(JdbcClient jdbc) {
        return new JdbcCustomerContacts(jdbc);
    }

    @Bean
    ProcessedMessages processedMessages(JdbcClient jdbc) {
        return new JdbcProcessedMessages(jdbc);
    }

    @Bean
    ConfirmationSchedule confirmationSchedule(JdbcClient jdbc) {
        return new JdbcConfirmationSchedule(jdbc);
    }

    @Bean
    ActivitySource activitySource(JdbcClient jdbc) {
        return new JdbcActivitySource(jdbc);
    }

    @Bean
    InvitationSource invitationSource(JdbcClient jdbc) {
        return new JdbcInvitationSource(jdbc);
    }

    @Bean
    JdbcReportSource reportSource(JdbcClient jdbc) {
        return new JdbcReportSource(jdbc);
    }

    @Bean
    CustomerDirectory customerDirectory(JdbcClient jdbc) {
        return new JdbcCustomerDirectory(jdbc);
    }

    @Bean
    UserAdministration userAdministration(JdbcClient jdbc) {
        return new JdbcUserAdministration(jdbc);
    }

    @Bean
    CustomerAdministration customerAdministration(JdbcClient jdbc) {
        return new JdbcCustomerAdministration(jdbc);
    }

    @Bean
    VisitLedger visitLedger(JdbcClient jdbc) {
        return new JdbcVisitLedger(jdbc);
    }

    @Bean
    AttendanceQueue attendanceQueue(JdbcClient jdbc) {
        return new JdbcAttendanceQueue(jdbc);
    }

    @Bean
    PhotoReviews photoReviews(JdbcClient jdbc) {
        return new JdbcPhotoReviews(jdbc);
    }

    @Bean
    ConversationArchive conversationArchive(JdbcClient jdbc, PanelEvents events) {
        return new NotifyingConversationArchive(new JdbcConversationArchive(jdbc), events);
    }

    @Bean
    AddressReviews addressReviews(JdbcClient jdbc) {
        return new JdbcAddressReviews(jdbc);
    }
}
