package io.github.arthursouto.claraapi.application.port.in;

import io.github.arthursouto.claraapi.domain.model.Attendance;
import io.github.arthursouto.claraapi.domain.model.PageQuery;
import io.github.arthursouto.claraapi.domain.model.PageResult;
import io.github.arthursouto.claraapi.domain.model.Resolution;

public interface AttendanceUseCase {

    PageResult<Attendance> waiting(PageQuery page);

    /** Records how the conversation ended and takes the customer off the queue. Nothing is sent to them. */
    void resolve(long number, Resolution resolution);
}
