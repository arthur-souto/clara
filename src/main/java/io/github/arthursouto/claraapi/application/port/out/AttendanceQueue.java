package io.github.arthursouto.claraapi.application.port.out;

import io.github.arthursouto.claraapi.domain.model.Attendance;
import io.github.arthursouto.claraapi.domain.model.AttendanceContact;
import io.github.arthursouto.claraapi.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.domain.model.PageQuery;
import io.github.arthursouto.claraapi.domain.model.PageResult;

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
