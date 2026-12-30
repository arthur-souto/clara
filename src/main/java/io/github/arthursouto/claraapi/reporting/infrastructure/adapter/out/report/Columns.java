package io.github.arthursouto.claraapi.reporting.infrastructure.adapter.out.report;

import io.github.arthursouto.claraapi.scheduling.domain.model.Place;
import io.github.arthursouto.claraapi.scheduling.domain.model.Dispatch;
import io.github.arthursouto.claraapi.scheduling.domain.model.FollowUp;
import io.github.arthursouto.claraapi.scheduling.domain.model.ReportEntry;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;

/** The columns of the tables. */
final class Columns {

    enum Kind { NUMBER, TEXT, LONG_TEXT, CENTERED, PRIORITY, DATE, DATE_TIME }

    record Column(String title, int width, Kind kind, Function<ReportEntry, Object> value) {
    }

    private static final Column NUMBER = new Column("Nº", 8, Kind.NUMBER, ReportEntry::number);
    private static final Column NAME = new Column("Cliente", 28, Kind.TEXT, ReportEntry::customerName);
    private static final Column PHONE = new Column("Telefone", 18, Kind.TEXT, ReportEntry::phone);
    private static final Column ADDRESS = new Column("Endereço", 40, Kind.LONG_TEXT, ReportEntry::address);
    private static final Column DATE = new Column("Data", 13, Kind.DATE, ReportEntry::date);
    private static final Column SHIFT = new Column("Turno", 11, Kind.CENTERED, entry -> Labels.of(entry.shift()));
    private static final Column OUTCOME =
            new Column("Situação", 23, Kind.TEXT, entry -> Labels.of(entry.outcome()));
    private static final Column NEW_DATE = new Column("Novo dia", 13, Kind.DATE, ReportEntry::newDate);
    private static final Column NEW_SHIFT =
            new Column("Novo turno", 14, Kind.CENTERED, entry -> Labels.of(entry.newShift()));
    private static final Column REASON =
            new Column("Motivo", 44, Kind.LONG_TEXT, ReportEntry::reason);
    private static final Column ANSWERED =
            new Column("Respondido em", 18, Kind.DATE_TIME, ReportEntry::answeredAt);

    // The summary formulas point at columns by letter, so new ones go at the end.
    private static final Column FROM =
            new Column("Reagendado de (Nº)", 20, Kind.NUMBER, entry -> entry.tracking().rescheduledFrom());
    private static final Column TO =
            new Column("Reagendado para (Nº)", 22, Kind.NUMBER, entry -> entry.tracking().rescheduledTo());
    private static final Column ASKED =
            new Column("Confirmação enviada em", 25, Kind.DATE_TIME, entry -> entry.tracking().confirmationSentAt());
    private static final Column REMINDED =
            new Column("Lembrete enviado em", 23, Kind.DATE_TIME, entry -> entry.tracking().reminderSentAt());
    private static final Column DISPATCH =
            new Column("Despacho", 14, Kind.CENTERED, entry -> Labels.of(Dispatch.of(entry.outcome(), entry.tracking().checklist().blocked())));
    private static final Column LINKED =
            new Column("Canal vinculado", 18, Kind.CENTERED, entry -> Labels.yesNo(entry.tracking().chatLinked()));
    private static final Column TEST =
            new Column("Cliente de teste", 18, Kind.CENTERED, entry -> Labels.yesNo(entry.tracking().testCustomer()));
    private static final Column COUNTED =
            new Column("Conta nas taxas", 18, Kind.CENTERED, entry -> Labels.yesNo(!entry.replaced()));

    private static final Column VISIT =
            new Column("Visita", 30, Kind.TEXT, entry -> Labels.of(entry.tracking().visit()));

    private static final Column LANDMARK = new Column("Ponto de referência", 36, Kind.LONG_TEXT,
            entry -> entry.tracking().place() == null ? null : entry.tracking().place().landmark());
    private static final Column MAP =
            new Column("Localização (mapa)", 52, Kind.TEXT, entry -> map(entry.tracking().place()));

    private static String map(Place place) {
        return place == null || place.latitude() == null ? null
                : "https://www.google.com/maps?q=" + place.latitude() + "," + place.longitude();
    }

    private static final Column ADULT = new Column("Adulto presente", 18, Kind.CENTERED,
            entry -> Labels.answered(entry.tracking().checklist().adultPresent()));
    private static final Column POWER = new Column("Ponto de energia", 19, Kind.CENTERED,
            entry -> Labels.answered(entry.tracking().checklist().powerOutlet()));
    private static final Column ADDRESS_RIGHT = new Column("Endereço confirmado", 20, Kind.CENTERED,
            entry -> Labels.answered(entry.tracking().checklist().addressRight()));
    private static final Column NEW_ADDRESS = new Column("Endereço informado", 40, Kind.TEXT,
            entry -> entry.tracking().checklist().newAddress());
    private static final Column ACCESS = new Column("Acesso liberado", 18, Kind.CENTERED,
            entry -> Labels.answered(entry.tracking().checklist().access()));
    private static final Column PHOTO =
            new Column("Foto", 22, Kind.TEXT, entry -> Labels.of(entry.tracking().checklist().photo()));

    private static final Column CHANGED = new Column("Mudou após confirmar", 24, Kind.CENTERED,
            entry -> entry.tracking().checklist().changeRequested()
                    ? "Não terminou"
                    : Labels.yesNo(entry.tracking().changedAfterConfirmation()));

    private static final Column ATTENDED = new Column("Atendimento concluído em", 27, Kind.DATE_TIME,
            entry -> entry.tracking().attendedAt());

    static final List<Column> ALL = List.of(
            NUMBER, NAME, PHONE, ADDRESS, DATE, SHIFT, OUTCOME, NEW_DATE, NEW_SHIFT, REASON, ANSWERED,
            FROM, TO, ASKED, REMINDED, DISPATCH, LINKED, TEST, COUNTED, VISIT,
            LANDMARK, MAP, ADULT, POWER, ACCESS, ADDRESS_RIGHT, NEW_ADDRESS, PHOTO, CHANGED, ATTENDED);

    private Columns() {
    }

    /** The columns of the list of things to do; only for appointments that have a follow-up. */
    static List<Column> followUps(LocalDate today) {
        Function<ReportEntry, FollowUp> followUp =
                entry -> entry.followUp(today).orElseThrow();
        return List.of(
                new Column("Prioridade", 13, Kind.PRIORITY, entry -> followUp.apply(entry).priority()),
                new Column("O que fazer", 44, Kind.TEXT, entry -> Labels.of(followUp.apply(entry))),
                NAME, PHONE, DATE, SHIFT, ADDRESS, OUTCOME, REASON, NUMBER);
    }
}
