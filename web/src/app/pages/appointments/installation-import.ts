import '@fluentui/web-components/button/define.js';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, CUSTOM_ELEMENTS_SCHEMA, inject, output, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { errorMessage } from '../../core/error-message';
import { ImportProblem, XLSX } from '../../core/users-api';
import { Icon } from '../../shared/icon/icon';

const KNOWN_ERRORS: Record<string, string> = {
  'Only administrators can do this': 'Só administradores podem fazer isso.',
  'TELEGRAM_BOT_USERNAME must be set to return the url': 'Defina TELEGRAM_BOT_USERNAME para gerar os links.',
  INVALID_NAME: 'Informe o nome, com até 120 caracteres.',
  INVALID_PHONE: 'Informe o telefone, com até 20 caracteres.',
  INVALID_ADDRESS: 'Informe o endereço, com até 255 caracteres.',
  INVALID_DATE: 'Data inválida. Use dia/mês/ano.',
  PAST_DATE: 'A data já passou.',
  INVALID_SHIFT: 'Em Turno, use Manhã ou Tarde.',
  DUPLICATE_ROW: 'Instalação repetida na planilha.',
  CONFLICTING_CUSTOMER: 'O mesmo telefone aparece com outro nome ou endereço.',
  EMPTY_FILE: 'A planilha não tem nenhuma instalação.',
  MISSING_COLUMNS: 'A planilha precisa das colunas Nome, Telefone, Endereço, Data e Turno.',
  UNREADABLE_FILE: 'Não foi possível ler o arquivo. Envie um .xlsx.',
  FILE_TOO_LARGE: 'O arquivo passa de 1 MB.',
  TOO_MANY_ROWS: 'A planilha passa de 500 linhas.',
};

@Component({
  selector: 'app-installation-import',
  imports: [Icon],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  styleUrl: '../admin/admin.css',
  template: `
    <section class="card">
      <h2>Importar instalações</h2>
      <p class="note">
        Preencha o modelo com uma instalação por linha. O telefone identifica o cliente. O que já está cadastrado para o
        mesmo telefone, dia e turno é ignorado. Depois, envie a cada cliente o link de convite.
      </p>
      <div class="tools">
        <fluent-button (click)="download('template.xlsx', 'instalacoes.xlsx')" [attr.disabled]="busy() ? '' : null">
          <app-icon slot="start" name="download" />Baixar modelo
        </fluent-button>
        <input #file type="file" accept=".xlsx" hidden (change)="upload($event)" />
        <fluent-button appearance="primary" (click)="file.click()" [attr.disabled]="busy() ? '' : null">
          <app-icon slot="start" name="upload" />Importar Excel
        </fluent-button>
        <fluent-button (click)="download('invitations.xlsx', 'convites.xlsx')" [attr.disabled]="busy() ? '' : null">
          <app-icon slot="start" name="link" />Baixar links de convite
        </fluent-button>
      </div>
      @if (message()) {
        <p role="status">{{ message() }}</p>
      }
      @if (error()) {
        <div class="alert" role="alert">
          {{ error() }}
          @if (problems().length) {
            <ul>
              @for (problem of problems(); track $index) {
                <li>{{ problem }}</li>
              }
            </ul>
          }
        </div>
      }
    </section>
  `,
})
export class InstallationImport {
  private readonly http = inject(HttpClient);
  readonly imported = output<void>();
  protected readonly busy = signal(false);
  protected readonly message = signal('');
  protected readonly error = signal('');
  protected readonly problems = signal<string[]>([]);

  protected async download(path: string, name: string): Promise<void> {
    await this.run(async () => {
      const file = await firstValueFrom(this.http.get(`/api/admin/installations/${path}`, { responseType: 'blob' }));
      const url = URL.createObjectURL(file);
      const link = document.createElement('a');
      link.href = url;
      link.download = name;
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
      const result = await firstValueFrom(
        this.http.post<{ created: number; ignored: number }>('/api/admin/installations/import', file, {
          headers: { 'Content-Type': XLSX },
        }),
      );
      this.message.set(`Importação concluída: ${result.created} novas, ${result.ignored} já cadastradas.`);
      this.imported.emit();
    });
  }

  private async run(work: () => Promise<void>): Promise<void> {
    if (this.busy()) {
      return;
    }
    this.busy.set(true);
    this.message.set('');
    this.error.set('');
    this.problems.set([]);
    try {
      await work();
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
}
