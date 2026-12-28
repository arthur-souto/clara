import '@fluentui/web-components/button/define.js';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, CUSTOM_ELEMENTS_SCHEMA, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { catchError, debounceTime, of, Subject, switchMap } from 'rxjs';
import { ClaraApi, Customer, Shift } from '../../core/clara-api';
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

  protected readonly suggestions = signal<Customer[]>([]);
  protected readonly active = signal(-1);
  private readonly typed = new Subject<string>();

  constructor() {
    this.typed
      .pipe(
        debounceTime(250),
        // Só a resposta do texto mais recente interessa; uma falha apenas não sugere nada.
        switchMap((text) =>
          text.trim().length < 2 ? of([]) : this.api.searchCustomers(text.trim()).pipe(catchError(() => of([]))),
        ),
        takeUntilDestroyed(),
      )
      .subscribe((customers) => this.show(customers));
  }

  protected search(text: string): void {
    this.show([]);
    this.typed.next(text);
  }

  protected choose(customer: Customer): void {
    this.form.patchValue({ customerName: customer.name, phone: customer.phone, address: customer.address });
    this.close();
  }

  protected close(): void {
    this.show([]);
    // Cancela também uma busca que ainda esteja a caminho.
    this.typed.next('');
  }

  protected navigate(event: KeyboardEvent): void {
    const count = this.suggestions().length;
    if (!count) {
      return;
    }
    if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
      const step = event.key === 'ArrowDown' ? 1 : -1;
      this.active.update((index) => (index < 0 && step < 0 ? count - 1 : (index + step + count) % count));
    } else if (event.key === 'Enter' && this.active() >= 0) {
      this.choose(this.suggestions()[this.active()]);
    } else if (event.key === 'Escape') {
      this.close();
    } else {
      return;
    }
    // Com uma sugestão marcada, o Enter a escolhe em vez de enviar o formulário.
    event.preventDefault();
  }

  private show(customers: Customer[]): void {
    this.suggestions.set(customers);
    this.active.set(-1);
  }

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
