import '@fluentui/web-components/button/define.js';
import { Component, CUSTOM_ELEMENTS_SCHEMA, inject } from '@angular/core';
import { Auth } from '../../core/auth';
import { CurrentUser } from '../../core/current-user';
import { Icon } from '../../shared/icon/icon';

@Component({
  selector: 'app-user',
  imports: [Icon],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  templateUrl: './user.html',
  styleUrl: './user.css',
})
export class UserPage {
  private readonly auth = inject(Auth);
  protected readonly user = inject(CurrentUser);

  protected logout(): void {
    void this.auth.logout();
  }
}
