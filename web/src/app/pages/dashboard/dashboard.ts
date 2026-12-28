import '@fluentui/web-components/button/define.js';
import { DatePipe } from '@angular/common';
import { httpResource } from '@angular/common/http';
import { Component, computed, CUSTOM_ELEMENTS_SCHEMA } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Activity, Appointment, formatDay, MOVEMENT_LABELS, OUTCOME_LABELS } from '../../core/appointments';
import { NEEDS_ATTENTION, summarize, today, WAITING } from '../../core/summary';
import { Icon } from '../../shared/icon/icon';

@Component({
  selector: 'app-dashboard',
  imports: [DatePipe, Icon, RouterLink],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.css',
})
export class Dashboard {
  protected readonly appointments = httpResource<Appointment[]>(() => '/api/appointments');
  protected readonly activities = httpResource<Activity[]>(() => '/api/activities?limit=10');

  protected readonly summary = computed(() =>
    this.appointments.hasValue() ? summarize(this.appointments.value(), today()) : null,
  );

  protected readonly filters = {
    confirmed: { situacao: 'CONFIRMED' },
    waiting: { situacao: WAITING.join() },
    attention: { situacao: NEEDS_ATTENTION.join() },
  };

  protected readonly formatDay = formatDay;
  protected readonly outcomeLabels = OUTCOME_LABELS;
  protected readonly movementLabels = MOVEMENT_LABELS;

  protected reload(): void {
    this.appointments.reload();
    this.activities.reload();
  }
}
