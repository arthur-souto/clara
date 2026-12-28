import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { CurrentUser } from '../../core/current-user';
import { UserPage } from './user';

describe('UserPage', () => {
  it('really sends the removal of the photo', async () => {
    TestBed.configureTestingModule({
      imports: [UserPage],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting(), CurrentUser],
    });
    const fixture = TestBed.createComponent(UserPage);
    TestBed.tick();
    const http = TestBed.inject(HttpTestingController);

    const removal = (fixture.componentInstance as unknown as { removePhoto(): Promise<void> }).removePhoto();

    http.expectOne({ method: 'DELETE', url: '/api/me/photo' }).flush(null);
    await removal;
  });
});
