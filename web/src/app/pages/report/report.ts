import '@fluentui/web-components/button/define.js';
import '@fluentui/web-components/checkbox/define.js';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, CUSTOM_ELEMENTS_SCHEMA, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { map } from 'rxjs';
import { NonNullableFormBuilder, ReactiveFormsModule } from '@angular/forms';
import { formatDay, OUTCOME_LABELS, OUTCOMES } from '../../core/appointments';
import { appointmentPage } from '../../core/appointment-search';
import { AppointmentOutcome, ClaraApi, Shift } from '../../core/clara-api';
import { errorMessage } from '../../core/error-message';
import { Icon } from '../../shared/icon/icon';

@Component({
  selector: 'app-report',
  imports: [Icon, ReactiveFormsModule],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  templateUrl: './report.html',
  styleUrls: ['./report.css', '../appointments/appointments.css'],
})
export class ReportPage {
  private readonly api = inject(ClaraApi);
  private readonly formBuilder = inject(NonNullableFormBuilder);

  protected readonly form = this.formBuilder.group({
    from: '',
    to: '',
    outcome: this.formBuilder.control<AppointmentOutcome[]>([]),
    shift: this.formBuilder.control<Shift | ''>(''),
    q: '',
    linked: this.formBuilder.control<'true' | 'false' | ''>(''),
    testCustomer: this.formBuilder.control<'true' | 'false' | ''>(''),
    hideReplaced: false,
  });

  protected readonly outcomes = OUTCOMES;
  protected readonly outcomeLabels = OUTCOME_LABELS;
  protected readonly formatDay = formatDay;
  protected readonly previewLimit = 20;

  private readonly filter = toSignal(this.form.valueChanges.pipe(map(() => this.form.getRawValue())), {
    initialValue: this.form.getRawValue(),
  });

  protected readonly invalidPeriod = computed(() => {
    const { from, to } = this.filter();
    return !!from && !!to && from > to;
  });

  /** Os mesmos filtros da planilha, para mostrar o que vai ser baixado. */
  protected readonly preview = appointmentPage(
    computed(() => {
      const { from, to, outcome, shift, q, linked, testCustomer, hideReplaced } = this.filter();
      if (this.invalidPeriod()) {
        return undefined;
      }
      const extra = Object.fromEntries(
        Object.entries({ shift, linked, testCustomer, hideReplaced: hideReplaced ? 'true' : '' }).filter(
          ([, value]) => value,
        ),
      ) as Record<string, string>;
      return { from, to, outcomes: outcome, q: q.trim(), extra, page: 0, size: this.previewLimit };
    }),
  );

  protected toggleOutcome(outcome: AppointmentOutcome, checked: boolean): void {
    const rest = this.form.controls.outcome.value.filter((item) => item !== outcome);
    this.form.controls.outcome.setValue(checked ? [...rest, outcome] : rest);
  }

  protected setHideReplaced(checked: boolean): void {
    this.form.controls.hideReplaced.setValue(checked);
  }

  protected clear(): void {
    this.form.reset();
  }

  protected readonly downloading = signal(false);
  protected readonly error = signal('');

  protected submit(): void {
    const filter = this.form.getRawValue();
    if (this.downloading()) {
      return;
    }
    if (this.invalidPeriod()) {
      return;
    }

    this.downloading.set(true);
    this.error.set('');

    this.api.exportAppointments(filter).subscribe({
      next: (file) => {
        this.save(file);
        this.downloading.set(false);
      },
      error: async (error: HttpErrorResponse) => {
        this.error.set(await errorMessage(error));
        this.downloading.set(false);
      },
    });
  }

  private save(file: Blob): void {
    const url = URL.createObjectURL(file);
    const link = document.createElement('a');
    link.href = url;
    link.download = 'agendamentos.xlsx';
    link.click();
    URL.revokeObjectURL(url);
  }
}
