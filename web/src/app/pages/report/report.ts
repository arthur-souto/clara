import '@fluentui/web-components/button/define.js';
import { HttpErrorResponse, httpResource } from '@angular/common/http';
import { Component, computed, CUSTOM_ELEMENTS_SCHEMA, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { map } from 'rxjs';
import { NonNullableFormBuilder, ReactiveFormsModule } from '@angular/forms';
import { Appointment, formatDay, OUTCOME_LABELS, OUTCOMES } from '../../core/appointments';
import { AppointmentOutcome, ClaraApi } from '../../core/clara-api';
import { errorMessage } from '../../core/error-message';
import { Icon } from '../../shared/icon/icon';

@Component({
  selector: 'app-report',
  imports: [Icon, ReactiveFormsModule],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  templateUrl: './report.html',
  styleUrl: './report.css',
})
export class ReportPage {
  private readonly api = inject(ClaraApi);
  private readonly formBuilder = inject(NonNullableFormBuilder);

  protected readonly form = this.formBuilder.group({
    from: '',
    to: '',
    outcome: this.formBuilder.control<AppointmentOutcome | ''>(''),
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
  protected readonly preview = httpResource<Appointment[]>(() => {
    if (this.invalidPeriod()) {
      return undefined;
    }
    const params = Object.fromEntries(Object.entries(this.filter()).filter(([, value]) => value));
    return { url: '/api/appointments', params };
  });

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
