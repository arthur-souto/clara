import '@fluentui/web-components/button/define.js';
import '@fluentui/web-components/checkbox/define.js';
import { HttpErrorResponse, httpResource } from '@angular/common/http';
import { Component, computed, CUSTOM_ELEMENTS_SCHEMA, ElementRef, inject, linkedSignal, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { debounceTime, firstValueFrom } from 'rxjs';
import { CurrentUser } from '../../core/current-user';
import { errorMessage } from '../../core/error-message';
import { Page } from '../../core/page';
import { Account, ImportProblem, ImportResult, UsersApi } from '../../core/users-api';
import { Icon } from '../../shared/icon/icon';
import { Pager } from '../../shared/pager/pager';

const MIN_PASSWORD = 12;

const KNOWN_ERRORS: Record<string, string> = {
  'This e-mail is already in use': 'Este e-mail já está em uso.',
  'Only administrators can do this': 'Só administradores podem fazer isso.',
  INVALID_NAME: 'Informe o nome, com até 120 caracteres.',
  INVALID_EMAIL: 'E-mail inválido.',
  INVALID_PASSWORD: `A senha precisa de ${MIN_PASSWORD} a 72 caracteres.`,
  DUPLICATE_EMAIL: 'E-mail repetido na planilha.',
  INVALID_FLAG: 'Em Administrador, Teste e Ativo, use Sim ou Não.',
  MISSING_COLUMNS: 'A planilha precisa das colunas Nome e E-mail.',
  UNREADABLE_FILE: 'Não foi possível ler o arquivo. Envie um .xlsx.',
  FILE_TOO_LARGE: 'O arquivo passa de 1 MB.',
  TOO_MANY_ROWS: 'A planilha passa de 200 linhas.',
};

type Flag = 'admin' | 'testUser' | 'active';

@Component({
  selector: 'app-admin',
  imports: [Icon, Pager, ReactiveFormsModule],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  templateUrl: './admin.html',
  styleUrl: './admin.css',
})
export class AdminPage {
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);
  private readonly api = inject(UsersApi);
  protected readonly me = inject(CurrentUser);
  protected readonly search = signal('');
  protected readonly onlyTest = signal(false);
  /** Espera a digitação parar antes de consultar o servidor. */
  private readonly text = toSignal(toObservable(this.search).pipe(debounceTime(300)), { initialValue: '' });
  /** Volta à primeira página quando um filtro muda. */
  protected readonly page = linkedSignal(() => {
    this.text();
    this.onlyTest();
    return 0;
  });
  protected readonly users = httpResource<Page<Account>>(() => ({
    url: '/api/admin/users',
    params: { q: this.text().trim(), onlyTest: this.onlyTest(), page: this.page() },
  }));
  protected readonly rows = computed(() => (this.users.hasValue() ? this.users.value().items : []));

  protected readonly flags: { name: Flag; label: string }[] = [
    { name: 'admin', label: 'Administrador' },
    { name: 'testUser', label: 'Usuário de teste' },
    { name: 'active', label: 'Ativo' },
  ];

  protected readonly form = inject(NonNullableFormBuilder).group({
    name: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(120)]],
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.minLength(MIN_PASSWORD), Validators.maxLength(72)]],
    admin: false,
    testUser: false,
    active: true,
  });

  /** `null`: formulário fechado; `'new'`: cadastro; senão, o usuário em edição. */
  protected readonly editing = signal<Account | 'new' | null>(null);
  protected readonly removing = signal('');
  protected readonly busy = signal(false);
  protected readonly message = signal('');
  protected readonly error = signal('');
  protected readonly problems = signal<string[]>([]);
  protected readonly passwords = signal<ImportResult['passwords']>([]);

  protected open(user: Account | 'new'): void {
    this.clear();
    this.removing.set('');
    // O formulário abre no topo: leva a tela até ele, mesmo editando uma linha lá embaixo.
    this.host.nativeElement.querySelector('.head')?.scrollIntoView?.({ block: 'start' });
    this.editing.set(user);
    this.form.reset(
      user === 'new'
        ? { name: '', email: '', password: '', admin: false, testUser: false, active: true }
        : { name: user.name, email: user.email, password: '', admin: user.admin, testUser: user.testUser, active: user.active },
    );
  }

  protected invalid(name: 'name' | 'email' | 'password'): boolean {
    const control = this.form.controls[name];
    const missing = name === 'password' && this.editing() === 'new' && !control.value;
    return control.touched && (control.invalid || missing);
  }

  protected toggle(name: Flag, checked: boolean): void {
    this.form.controls[name].setValue(checked);
  }

  protected async save(): Promise<void> {
    const target = this.editing();
    this.form.markAllAsTouched();
    const value = this.form.getRawValue();
    if (!target || this.form.invalid || (target === 'new' && !value.password) || this.busy()) {
      return;
    }
    const data = { ...value, password: value.password || null };
    await this.run(async () => {
      await firstValueFrom(target === 'new' ? this.api.create(data) : this.api.update(target.id, data));
      this.editing.set(null);
      this.message.set(target === 'new' ? 'Usuário cadastrado.' : 'Usuário atualizado.');
    });
  }

  protected async remove(user: Account): Promise<void> {
    await this.run(async () => {
      await firstValueFrom(this.api.delete(user.id), { defaultValue: undefined });
      this.removing.set('');
      this.message.set(`${user.name} foi excluído.`);
    });
  }

  protected async download(): Promise<void> {
    await this.run(async () => {
      const url = URL.createObjectURL(await firstValueFrom(this.api.export()));
      const link = document.createElement('a');
      link.href = url;
      link.download = 'usuarios.xlsx';
      link.click();
      URL.revokeObjectURL(url);
    });
  }

  protected async upload(event: Event): Promise<void> {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (!file) {
      return;
    }
    await this.run(async () => {
      const result = await firstValueFrom(this.api.import(file));
      this.passwords.set(result.passwords);
      const skipped = result.ignored ? ' Sua própria conta não é alterada pela planilha.' : '';
      this.message.set(`Importação concluída: ${result.created} novos, ${result.updated} atualizados.${skipped}`);
    });
  }

  private async run(work: () => Promise<void>): Promise<void> {
    if (this.busy()) {
      return;
    }
    this.busy.set(true);
    this.clear();
    try {
      await work();
      this.users.reload();
    } catch (error) {
      const failure = error as HttpErrorResponse;
      const problems = failure.error?.problems as ImportProblem[] | undefined;
      if (problems?.length) {
        this.error.set('Nada foi importado. Corrija a planilha e envie de novo.');
        this.problems.set(
          problems.map(({ line, reason }) => `${line ? `Linha ${line}: ` : ''}${KNOWN_ERRORS[reason] ?? reason}`),
        );
      } else {
        this.error.set(KNOWN_ERRORS[failure.error?.detail] ?? (await errorMessage(failure)));
      }
    } finally {
      this.busy.set(false);
    }
  }

  private clear(): void {
    this.message.set('');
    this.error.set('');
    this.problems.set([]);
    this.passwords.set([]);
  }
}
