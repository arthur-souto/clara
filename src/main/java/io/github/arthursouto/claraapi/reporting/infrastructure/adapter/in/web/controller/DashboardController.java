package io.github.arthursouto.claraapi.reporting.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.claraapi.shared.domain.model.PageResult;
import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.reporting.application.port.in.ListActivitiesUseCase;
import io.github.arthursouto.claraapi.reporting.domain.model.Activity;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;


/** Read endpoints behind the front end. They expose customer data and must be authenticated before production. */
@RestController
@RequestMapping("/api")
public class DashboardController {

    private final ListActivitiesUseCase listActivities;

    public DashboardController(ListActivitiesUseCase listActivities) {
        this.listActivities = listActivities;
    }

    @GetMapping("/activities")
    public ResponseEntity<PageResult<Activity>> activities(
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "15") int size) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(listActivities.recent(new PageQuery(page, size)));
    }
}
