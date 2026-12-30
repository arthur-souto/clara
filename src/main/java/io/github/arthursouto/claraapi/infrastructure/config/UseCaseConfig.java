package io.github.arthursouto.claraapi.infrastructure.config;

import io.github.arthursouto.claraapi.application.port.in.AttendanceUseCase;
import io.github.arthursouto.claraapi.application.port.out.AttendanceQueue;
import io.github.arthursouto.claraapi.application.usecase.AttendanceService;
import io.github.arthursouto.claraapi.application.port.out.CustomerContacts;
import io.github.arthursouto.claraapi.application.port.in.RecordDeliveryFailureUseCase;
import io.github.arthursouto.claraapi.application.usecase.CustomerRecognition;
import io.github.arthursouto.claraapi.application.usecase.RecordDeliveryFailureService;
import io.github.arthursouto.claraapi.application.port.in.ImportInstallationsUseCase;
import io.github.arthursouto.claraapi.application.usecase.ImportInstallationsService;
import io.github.arthursouto.claraapi.infrastructure.adapter.out.spreadsheet.ExcelInstallationSpreadsheet;
import io.github.arthursouto.claraapi.application.usecase.ReviewAddressService;
import io.github.arthursouto.claraapi.application.port.out.AddressReviews;
import io.github.arthursouto.claraapi.application.port.in.ReviewAddressUseCase;
import io.github.arthursouto.claraapi.infrastructure.adapter.out.image.PngConversationImage;
import io.github.arthursouto.claraapi.application.port.out.ConversationArchive;
import io.github.arthursouto.claraapi.application.port.in.ReadConversationUseCase;
import io.github.arthursouto.claraapi.application.usecase.ReadConversationService;
import io.github.arthursouto.claraapi.application.usecase.SessionRecorder;
import io.github.arthursouto.claraapi.application.port.out.PhotoSource;
import io.github.arthursouto.claraapi.application.port.out.PhotoReviews;
import io.github.arthursouto.claraapi.application.usecase.ReviewPhotoService;
import io.github.arthursouto.claraapi.application.port.in.ReviewPhotoUseCase;
import io.github.arthursouto.claraapi.application.port.out.VisitLedger;
import io.github.arthursouto.claraapi.application.usecase.VisitService;
import io.github.arthursouto.claraapi.application.port.in.SearchAppointmentsUseCase;
import io.github.arthursouto.claraapi.application.port.out.AppointmentSearchSource;
import io.github.arthursouto.claraapi.application.usecase.SearchAppointmentsService;
import io.github.arthursouto.claraapi.application.port.in.SendConfirmationsUseCase;
import io.github.arthursouto.claraapi.application.port.out.ConfirmationSchedule;
import io.github.arthursouto.claraapi.application.usecase.SendConfirmationsService;
import io.github.arthursouto.claraapi.application.port.in.ManageCustomersUseCase;
import io.github.arthursouto.claraapi.application.port.out.CustomerAdministration;
import io.github.arthursouto.claraapi.application.usecase.CustomerAdministrationService;
import io.github.arthursouto.claraapi.infrastructure.adapter.out.spreadsheet.ExcelCustomerSpreadsheet;
import io.github.arthursouto.claraapi.application.port.in.ManageUsersUseCase;
import io.github.arthursouto.claraapi.application.port.out.UserAdministration;
import io.github.arthursouto.claraapi.application.port.out.UserRepository;
import io.github.arthursouto.claraapi.application.port.out.PasswordHasher;
import io.github.arthursouto.claraapi.application.port.out.RefreshTokenStore;
import io.github.arthursouto.claraapi.application.port.out.PhotoStorage;
import io.github.arthursouto.claraapi.application.usecase.UserAdministrationService;
import io.github.arthursouto.claraapi.infrastructure.adapter.out.spreadsheet.ExcelUserSpreadsheet;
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
@EnableConfigurationProperties({ClaraProperties.class, ConfirmationProperties.class})
public class UseCaseConfig {

    @Bean
    ReplyToMessageUseCase replyToMessageUseCase(
            InstallationRepository installations,
            TransactionRunner transaction,
            MessageSender messageSender,
            ProcessedMessages processed,
            SessionRecorder recorder,
            CustomerContacts contacts,
            ClaraProperties properties) {
        return new ReplyToMessageService(
                installations,
                transaction,
                messageSender,
                processed,
                properties.companyName(),
                Clock.system(properties.timeZone()),
                recorder,
                new CustomerRecognition(contacts));
    }

    @Bean
    RecordDeliveryFailureUseCase recordDeliveryFailureUseCase(ConversationArchive archive) {
        return new RecordDeliveryFailureService(archive);
    }

    @Bean
    StartConversationUseCase startConversationUseCase(
            InstallationRepository installations,
            TransactionRunner transaction,
            MessageSender messageSender,
            ProcessedMessages processed,
            SessionRecorder recorder,
            ClaraProperties properties) {
        return new StartConversationService(
                installations, transaction, messageSender, processed, properties.companyName(), recorder);
    }

    @Bean
    VisitService visitService(VisitLedger ledger, UserRepository users, ClaraProperties properties) {
        return new VisitService(ledger, users, Clock.system(properties.timeZone()));
    }

    @Bean
    AttendanceUseCase attendanceUseCase(AttendanceQueue queue, InstallationRepository installations,
            TransactionRunner transaction, ClaraProperties properties, MessageSender sender,
            SessionRecorder recorder) {
        return new AttendanceService(
                queue, installations, transaction, Clock.system(properties.timeZone()), sender, recorder);
    }

    @Bean
    ReviewPhotoUseCase reviewPhotoUseCase(
            PhotoReviews reviews, PhotoSource source, ConversationArchive archive, UserRepository users) {
        return new ReviewPhotoService(reviews, source, archive, users);
    }

    @Bean
    SessionRecorder sessionRecorder(ConversationArchive archive, PhotoSource source, ClaraProperties properties) {
        return new SessionRecorder(archive, source, Clock.system(properties.timeZone()));
    }

    @Bean
    ReadConversationUseCase readConversationUseCase(ConversationArchive archive, ClaraProperties properties) {
        return new ReadConversationService(
                archive, new PngConversationImage(properties.companyName(), Clock.system(properties.timeZone())));
    }

    @Bean
    SearchAppointmentsUseCase searchAppointmentsUseCase(AppointmentSearchSource source) {
        return new SearchAppointmentsService(source);
    }

    @Bean
    SendConfirmationsUseCase sendConfirmationsUseCase(
            ConfirmationSchedule schedule,
            InstallationRepository installations,
            TransactionRunner transaction,
            MessageSender messageSender,
            ConfirmationProperties confirmations,
            SessionRecorder recorder,
            ClaraProperties properties) {
        var settings = new SendConfirmationsService.Settings(properties.companyName(),
                confirmations.reminderAfter(), confirmations.noAnswerAfter(),
                confirmations.from(), confirmations.until());
        return new SendConfirmationsService(schedule, installations, transaction, messageSender, settings,
                Clock.system(properties.timeZone()), recorder);
    }

    @Bean
    RegisterInstallationUseCase registerInstallationUseCase(
            InstallationRegistry registry, TransactionRunner transaction, ClaraProperties properties) {
        return new RegisterInstallationService(registry, transaction, Clock.system(properties.timeZone()));
    }

    @Bean
    ImportInstallationsUseCase importInstallationsUseCase(UserRepository users, InstallationRegistry registry,
            TransactionRunner transaction, ClaraProperties properties) {
        return new ImportInstallationsService(users, registry, new ExcelInstallationSpreadsheet(), transaction,
                Clock.system(properties.timeZone()));
    }

    @Bean
    FindInvitationUseCase findInvitationUseCase(InvitationSource source) {
        return new FindInvitationService(source);
    }

    @Bean
    ListActivitiesUseCase listActivitiesUseCase(ActivitySource source) {
        return new ListActivitiesService(source);
    }

    @Bean
    ExportAppointmentsService appointmentsService(ReportSource source, ClaraProperties properties) {
        ReportWriter writer = new ExcelReportWriter(properties.companyName(), Clock.system(properties.timeZone()));
        return new ExportAppointmentsService(source, writer);
    }

    @Bean
    SearchCustomersUseCase searchCustomersUseCase(CustomerDirectory customers) {
        return new SearchCustomersService(customers);
    }

    @Bean
    ManageUsersUseCase manageUsersUseCase(
            UserRepository users,
            UserAdministration administration,
            PasswordHasher hasher,
            RefreshTokenStore refreshTokens,
            PhotoStorage photos,
            TransactionRunner transaction) {
        return new UserAdministrationService(users, administration, new ExcelUserSpreadsheet(), hasher,
                refreshTokens, photos, transaction, Clock.systemUTC());
    }

    @Bean
    ManageCustomersUseCase manageCustomersUseCase(
            UserRepository users, CustomerAdministration customers, TransactionRunner transaction) {
        return new CustomerAdministrationService(users, customers, new ExcelCustomerSpreadsheet(), transaction);
    }

    @Bean
    ReviewAddressUseCase reviewAddressUseCase(
            AddressReviews reviews, TransactionRunner transaction, UserRepository users) {
        return new ReviewAddressService(reviews, transaction, users);
    }
}
