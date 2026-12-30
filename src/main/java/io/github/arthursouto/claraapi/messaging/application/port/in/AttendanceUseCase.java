package io.github.arthursouto.claraapi.messaging.application.port.in;

import io.github.arthursouto.claraapi.messaging.domain.model.Attendance;
import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.shared.domain.model.PageResult;
import io.github.arthursouto.claraapi.messaging.domain.model.Resolution;

public interface AttendanceUseCase {

    PageResult<Attendance> waiting(PageQuery page);

    /** Sends what a person wrote, through the number and the channel the customer used. */
    void reply(long number, String text);

    /** Records how the conversation ended and takes the customer off the queue. Nothing is sent to them. */
    void resolve(long number, Resolution resolution);
}
