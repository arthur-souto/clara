import '@fluentui/web-components/button/define.js';
import '@fluentui/web-components/checkbox/define.js';
import { DatePipe } from '@angular/common';
import { HttpErrorResponse, httpResource } from '@angular/common/http';
import { Component, computed, CUSTOM_ELEMENTS_SCHEMA, ElementRef, inject, linkedSignal, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { debounceTime, firstValueFrom } from 'rxjs';
import { CustomerAccount, CustomersApi } from '../../core/customers-api';
import { errorMessage } from '../../core/error-message';
import { Page } from '../../core/page';
import { ImportProblem } from '../../core/users-api';
import { Icon } from '../../shared/icon/icon';
import { Pager } from '../../shared/pager/pager';

const KNOWN_ERRORS: Record<string, string> = {
  'This phone is already in use': 'Este telefone já é de outro cliente.',
  'Only administrators can do this': 'Só administradores podem fazer isso.',
  INVALID_NAME: 'Informe o nome, com até 120 caracteres.',
  INVALID_PHONE: 'Informe o telefone, com até 20 caracteres.',
  INVALID_ADDRESS: 'Informe o endereço, com até 255 caracteres.',
  DUPLICATE_PHONE: 'Telefone repetido na planilha.',
  INVALID_FLAG: 'Em Teste e Não contatar, use Sim ou Não.',
  MISSING_COLUMNS: 'A planilha precisa das colunas Nome, Telefone e Endereço.',
  UNREADABLE_FILE: 'Não foi possível ler o arquivo. Envie um .xlsx.',
  FILE_TOO_LARGE: 'O arquivo passa de 1 MB.',
  TOO_MANY_ROWS: 'A planilha passa de 2000 linhas.',
};

type Flag = 'testCustomer' | 'doNotContact';

const notBlank = Validators.pattern(/\S/);

@Component({
  selector: 'app-customers',
  imports: [DatePipe, Icon, Pager, ReactiveFormsModule],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  templateUrl: './customers.html',
  styleUrl: '../admin/admin.css',
})
export class CustomersPage {
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);
  private readonly api = inject(CustomersApi);
  protected readonly search = signal('');
  protected readonly onlyMessaged = signal(false);
  protected readonly onlyTest = signal(false);
  /** Espera a digitação parar antes de consultar o servidor. */
  private readonly text = toSignal(toObservable(this.search).pipe(debounceTime(300)), { initialValue: '' });
  /** Volta à primeira página quando um filtro muda. */
  protected readonly page = linkedSignal(() => {
    this.text();
    this.onlyMessaged();
    this.onlyTest();
    return 0;
  });
  protected readonly customers = httpResource<Page<CustomerAccount>>(() => ({
    url: '/api/admin/customers',
    params: {
      q: this.text().trim(),
      onlyMessaged: this.onlyMessaged(),
      onlyTest: this.onlyTest(),
      page: this.page(),
    },
  }));
  protected readonly rows = computed(() => (this.customers.hasValue() ? this.customers.value().items : []));

  protected readonly flags: { name: Flag; label: string }[] = [
    { name: 'testCustomer', label: 'Cliente de teste' },
    { name: 'doNotContact', label: 'Não contatar' },
  ];

  protected readonly form = inject(NonNullableFormBuilder).group({
    name: ['', [Validators.required, notBlank, Validators.maxLength(120)]],
    phone: ['', [Validators.required, notBlank, Validators.maxLength(20)]],
    address: ['', [Validators.required, notBlank, Validators.maxLength(255)]],
    testCustomer: false,
    doNotContact: false,
  });

  /** `null`: formulário fechado; `'new'`: cadastro; senão, o cliente em edição. */
  protected readonly editing = signal<CustomerAccount | 'new' | null>(null);
  protected readonly removing = signal(0);
  protected readonly busy = signal(false);
  protected readonly message = signal('');
  protected readonly error = signal('');
  protected readonly problems = signal<string[]>([]);

  protected open(customer: CustomerAccount | 'new'): void {
    this.clear();
    this.removing.set(0);
    // O formulário abre no topo: leva a tela até ele, mesmo editando uma linha lá embaixo.
    this.host.nativeElement.querySelector('.head')?.scrollIntoView?.({ block: 'start' });
    this.editing.set(customer);
    this.form.reset(
      customer === 'new'
        ? { name: '', phone: '', address: '', testCustomer: false, doNotContact: false }
        : {
            name: customer.name,
            phone: customer.phone,
            address: customer.address,
            testCustomer: customer.testCustomer,
            doNotContact: customer.doNotContact,
          },
    );
  }

  protected invalid(name: 'name' | 'phone' | 'address'): boolean {
    const control = this.form.controls[name];
    return control.invalid && control.touched;
  }

  protected toggle(name: Flag, checked: boolean): void {
    this.form.controls[name].setValue(checked);
  }

  protected async save(): Promise<void> {
    const target = this.editing();
    this.form.markAllAsTouched();
    if (!target || this.form.invalid) {
      return;
    }
    const data = this.form.getRawValue();
    await this.run(async () => {
      await firstValueFrom(target === 'new' ? this.api.create(data) : this.api.update(target.id, data));
      this.editing.set(null);
      this.message.set(target === 'new' ? 'Cliente cadastrado.' : 'Cliente atualizado.');
    });
  }

  protected async remove(customer: CustomerAccount): Promise<void> {
    await this.run(async () => {
      await firstValueFrom(this.api.delete(customer.id), { defaultValue: undefined });
      this.removing.set(0);
      this.message.set(`${customer.name} foi excluído.`);
    });
  }

  protected async download(): Promise<void> {
    await this.run(async () => {
      const url = URL.createObjectURL(await firstValueFrom(this.api.export()));
      const link = document.createElement('a');
      link.href = url;
      link.download = 'clientes.xlsx';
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
      this.message.set(`Importação concluída: ${result.created} novos, ${result.updated} atualizados.`);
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
      this.customers.reload();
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
  }
}
