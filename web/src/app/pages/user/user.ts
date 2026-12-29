import '@fluentui/web-components/button/define.js';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, CUSTOM_ELEMENTS_SCHEMA, effect, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { firstValueFrom, Observable } from 'rxjs';
import { Auth } from '../../core/auth';
import { CurrentUser, User } from '../../core/current-user';
import { errorMessage } from '../../core/error-message';
import { Icon } from '../../shared/icon/icon';
import { squareImage } from '../../shared/resize-image';

const KNOWN_ERRORS: Record<string, string> = {
  'The current password is incorrect': 'Senha atual incorreta.',
  'The new password must be different from the current one': 'A senha nova precisa ser diferente da atual.',
  'This e-mail is already in use': 'Este e-mail já está em uso.',
  'The image storage is not available': 'O armazenamento de imagens está indisponível.',
};

@Component({
  selector: 'app-user',
  imports: [Icon, ReactiveFormsModule],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  templateUrl: './user.html',
  styleUrl: './user.css',
})
export class UserPage {
  private readonly auth = inject(Auth);
  private readonly http = inject(HttpClient);
  protected readonly user = inject(CurrentUser);

  protected readonly form = inject(NonNullableFormBuilder).group({
    name: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(120)]],
    email: ['', [Validators.required, Validators.email]],
    currentPassword: [''],
  });
  private readonly typed = toSignal(this.form.controls.email.valueChanges, { initialValue: '' });

  protected readonly passwordForm = inject(NonNullableFormBuilder).group({
    current: ['', [Validators.required]],
    next: ['', [Validators.required, Validators.minLength(12), Validators.maxLength(72)]],
    repeat: ['', [Validators.required]],
  });

  protected readonly busy = signal(false);
  protected readonly message = signal('');
  protected readonly error = signal('');
  private filled = false;

  constructor() {
    // Preenche uma vez: um recarregamento não pode apagar o que está sendo digitado.
    effect(() => {
      const me = this.user.value();
      if (me && !this.filled) {
        this.filled = true;
        this.form.patchValue({ name: me.name, email: me.email });
      }
    });
  }

  protected emailChanged(): boolean {
    const me = this.user.value();
    return !!me && this.typed().trim().toLowerCase() !== me.email;
  }

  protected invalid(name: 'name' | 'email'): boolean {
    const control = this.form.controls[name];
    return control.invalid && control.touched;
  }

  protected async save(): Promise<void> {
    this.form.markAllAsTouched();
    const { name, email, currentPassword } = this.form.getRawValue();
    const needsPassword = this.emailChanged();
    if (this.form.invalid || this.busy()) {
      return;
    }
    if (needsPassword && !currentPassword) {
      this.fail('Informe a senha atual para trocar o e-mail.');
      return;
    }
    const body = { name, email, currentPassword: needsPassword ? currentPassword : null };
    await this.run(this.http.put<User>('/api/me', body), 'Dados salvos.', (me) => {
      this.form.reset({ name: me.name, email: me.email, currentPassword: '' });
    });
  }

  protected invalidPassword(name: 'current' | 'next'): boolean {
    const control = this.passwordForm.controls[name];
    return control.invalid && control.touched;
  }

  protected async changePassword(): Promise<void> {
    this.passwordForm.markAllAsTouched();
    const me = this.user.value();
    const { current, next, repeat } = this.passwordForm.getRawValue();
    if (!me || this.passwordForm.invalid || this.busy()) {
      return;
    }
    if (next !== repeat) {
      this.fail('A confirmação é diferente da senha nova.');
      return;
    }
    const body = { currentPassword: current, newPassword: next };
    await this.run(this.http.put<void>('/api/me/password', body), 'Senha alterada. As outras sessões foram encerradas.', () => {
      this.passwordForm.reset();
      // A troca encerra todas as sessões: entra de novo para esta continuar. Se falhar, a tela de login aparece.
      void this.auth.login(me.email, next).catch(() => this.auth.expired());
    });
  }

  protected async choose(event: Event): Promise<void> {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (!file || this.busy()) {
      return;
    }
    let image: Blob;
    try {
      image = await squareImage(file);
    } catch {
      this.fail('Não foi possível ler esta imagem. Use um arquivo PNG, JPEG ou WebP.');
      return;
    }
    await this.run(this.http.put<void>('/api/me/photo', image), 'Foto atualizada.');
  }

  protected async removePhoto(): Promise<void> {
    await this.run(this.http.delete<void>('/api/me/photo'), 'Foto removida.');
  }

  protected logout(): void {
    void this.auth.logout();
  }

  private async run<T>(request: Observable<T>, done: string, then?: (result: T) => void): Promise<void> {
    this.busy.set(true);
    this.message.set('');
    this.error.set('');
    try {
      // Em uma linha à parte: dentro de `then?.(...)` o pedido não seria feito quando não há `then`.
      const result = await firstValueFrom(request, { defaultValue: undefined as T });
      then?.(result);
      this.message.set(done);
      this.user.reload();
    } catch (error) {
      const failure = error as HttpErrorResponse;
      this.fail(
        failure.status === 429
          ? 'Muitas tentativas. Aguarde alguns minutos e tente de novo.'
          : (KNOWN_ERRORS[failure.error?.detail] ?? (await errorMessage(failure))),
      );
    } finally {
      this.busy.set(false);
    }
  }

  private fail(message: string): void {
    this.message.set('');
    this.error.set(message);
  }
}
