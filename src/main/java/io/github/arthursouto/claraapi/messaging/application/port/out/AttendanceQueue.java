package io.github.arthursouto.claraapi.messaging.application.port.out;

import io.github.arthursouto.claraapi.messaging.domain.model.Attendance;
import io.github.arthursouto.claraapi.messaging.domain.model.AttendanceContact;
import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.shared.domain.model.PageResult;

import java.util.Optional;

public interface AttendanceQueue {

    /** Who is waiting for a person, the nearest visit first. */
    PageResult<Attendance> waiting(PageQuery page);

    /** The installation of a number still waiting, locked until the transaction ends. */
    Optional<InvitationCode> lockWaiting(long number);

    /** Empty when nobody is waiting with this number or they never wrote. */
    Optional<AttendanceContact> contact(long number);

    void markReplied(long number);
}
