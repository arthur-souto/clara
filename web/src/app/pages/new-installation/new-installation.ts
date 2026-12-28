import '@fluentui/web-components/button/define.js';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, CUSTOM_ELEMENTS_SCHEMA, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ClaraApi, Shift } from '../../core/clara-api';
import { errorMessage } from '../../core/error-message';
import { today } from '../../core/summary';
import { Icon } from '../../shared/icon/icon';

const notBlank = Validators.pattern(/\S/);

@Component({
  selector: 'app-new-installation',
  imports: [Icon, ReactiveFormsModule],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  templateUrl: './new-installation.html',
  styleUrl: './new-installation.css',
})
export class NewInstallationPage {
  private readonly api = inject(ClaraApi);
  private readonly formBuilder = inject(NonNullableFormBuilder);

  protected readonly form = this.formBuilder.group({
    customerName: ['', [Validators.required, notBlank, Validators.maxLength(120)]],
    phone: ['', [Validators.required, notBlank, Validators.maxLength(20)]],
    address: ['', [Validators.required, notBlank, Validators.maxLength(255)]],
    date: ['', [Validators.required, (control) => (control.value && control.value < today() ? { past: true } : null)]],
    shift: this.formBuilder.control<Shift>('MORNING'),
  });

  protected readonly minDate = today();
  protected readonly sending = signal(false);
  protected readonly error = signal('');
  protected readonly inviteUrl = signal('');
  protected readonly copied = signal(false);

  protected invalid(name: keyof typeof this.form.controls): boolean {
    const control = this.form.controls[name];
    return control.invalid && control.touched;
  }

  protected submit(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.sending()) {
      return;
    }

    this.sending.set(true);
    this.error.set('');
    this.inviteUrl.set('');
    this.copied.set(false);

    this.api.registerInstallation(this.form.getRawValue()).subscribe({
      next: ({ url }) => {
        this.inviteUrl.set(url);
        this.form.reset();
        this.sending.set(false);
      },
      error: async (error: HttpErrorResponse) => {
        this.error.set(await errorMessage(error));
        this.sending.set(false);
      },
    });
  }

  protected async copy(): Promise<void> {
    await navigator.clipboard.writeText(this.inviteUrl());
    this.copied.set(true);
  }
}
