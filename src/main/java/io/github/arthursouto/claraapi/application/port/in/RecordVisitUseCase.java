package io.github.arthursouto.claraapi.application.port.in;

import io.github.arthursouto.claraapi.domain.model.VisitResult;

import java.util.Set;

public interface RecordVisitUseCase {

    /** A null result takes back one recorded by mistake. */
    void record(long appointment, VisitResult result);

    /** The same result for several visits; all are recorded or none is. */
    void recordAll(Set<Long> appointments, VisitResult result);
}
