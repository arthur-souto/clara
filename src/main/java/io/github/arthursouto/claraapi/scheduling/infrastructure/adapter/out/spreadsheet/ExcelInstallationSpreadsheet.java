package io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.out.spreadsheet;

import io.github.arthursouto.claraapi.shared.infrastructure.adapter.out.spreadsheet.Sheets;
import io.github.arthursouto.claraapi.scheduling.application.port.out.InstallationSpreadsheet;
import io.github.arthursouto.claraapi.scheduling.domain.model.InstallationRow;
import io.github.arthursouto.claraapi.messaging.domain.model.PendingInvitation;
import io.github.arthursouto.claraapi.scheduling.domain.model.Shift;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Function;

public class ExcelInstallationSpreadsheet implements InstallationSpreadsheet {

    private static final String NAME = "Nome";
    private static final String PHONE = "Telefone";
    private static final String ADDRESS = "Endereço";
    private static final String DATE = "Data";
    private static final String SHIFT = "Turno";
    private static final List<String> HEADERS = List.of(NAME, PHONE, ADDRESS, DATE, SHIFT);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Override
    public byte[] template() {
        return Sheets.write("Instalações", HEADERS, List.of());
    }

    @Override
    public List<InstallationRow> read(byte[] file) {
        return Sheets.read(file, HEADERS, HEADERS).stream()
                .map(line -> new InstallationRow(line.number(), line.value().apply(NAME),
                        line.value().apply(PHONE), line.value().apply(ADDRESS), line.value().apply(DATE),
                        line.value().apply(SHIFT)))
                .toList();
    }

    @Override
    public byte[] writeInvitations(List<PendingInvitation> invitations, Function<PendingInvitation, String> link) {
        return Sheets.write("Convites", List.of(NAME, PHONE, "Link", DATE, SHIFT, "Já vinculado"), invitations.stream()
                .map(pending -> List.of(pending.customerName(), pending.phone(), link.apply(pending),
                        DAY.format(pending.date()), pending.shift() == Shift.MORNING ? "Manhã" : "Tarde",
                        Sheets.answer(pending.linked())))
                .toList());
    }
}
