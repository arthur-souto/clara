package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.claraapi.messaging.application.port.in.AttendanceUseCase;
import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.request.AttendantMessageRequest;
import io.github.arthursouto.claraapi.messaging.domain.model.Attendance;
import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.shared.domain.model.PageResult;
import io.github.arthursouto.claraapi.messaging.domain.model.Resolution;
import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.request.ResolutionRequest;
import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.socket.PanelEvents;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AttendanceController {

    private final AttendanceUseCase attendance;

    private final PanelEvents events;

    public AttendanceController(AttendanceUseCase attendance, PanelEvents events) {
        this.events = events;
        this.attendance = attendance;
    }

    @GetMapping("/api/attendance")
    public ResponseEntity<PageResult<Attendance>> waiting(
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(attendance.waiting(new PageQuery(page, size)));
    }

    @PostMapping("/api/attendance/{number}/messages")
    public ResponseEntity<Void> reply(@PathVariable long number, @RequestBody AttendantMessageRequest request) {
        attendance.reply(number, request.text());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/api/attendance/{number}")
    public ResponseEntity<Void> resolve(@PathVariable long number, @RequestBody ResolutionRequest request) {
        attendance.resolve(number, new Resolution(
                request.resolution(), request.note(), request.newDate(), request.newShift()));
        // No message is kept here, and the other panels have to drop this customer from the queue.
        events.changed();
        return ResponseEntity.noContent().build();
    }
}
