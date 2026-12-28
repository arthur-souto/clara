import '@fluentui/web-components/button/define.js';
import '@fluentui/web-components/checkbox/define.js';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, CUSTOM_ELEMENTS_SCHEMA, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { Auth } from '../../core/auth';
import { errorMessage } from '../../core/error-message';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  templateUrl: './login.html',
  styleUrl: './login.css',
})
export class LoginPage {
  private readonly auth = inject(Auth);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  protected readonly form = inject(NonNullableFormBuilder).group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', Validators.required],
  });

  protected readonly sending = signal(false);
  protected readonly showPassword = signal(false);
  protected readonly error = signal('');

  constructor() {
    if (this.auth.signedIn()) {
      void this.router.navigateByUrl('/');
    }
  }

  protected invalid(name: keyof typeof this.form.controls): boolean {
    const control = this.form.controls[name];
    return control.invalid && control.touched;
  }

  protected async submit(): Promise<void> {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.sending()) {
      return;
    }
    this.sending.set(true);
    this.error.set('');

    const { email, password } = this.form.getRawValue();
    try {
      await this.auth.login(email, password);
      await this.router.navigateByUrl(this.route.snapshot.queryParamMap.get('voltar') ?? '/');
    } catch (error) {
      const failure = error as HttpErrorResponse;
      const known: Record<number, string> = {
        401: 'E-mail ou senha incorretos.',
        429: 'Muitas tentativas. Aguarde alguns minutos e tente de novo.',
      };
      this.error.set(known[failure.status] ?? (await errorMessage(failure)));
      this.sending.set(false);
    }
  }
}
