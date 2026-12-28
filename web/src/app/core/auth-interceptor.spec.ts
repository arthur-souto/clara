import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { REFRESH_KEY } from './auth';
import { authInterceptor } from './auth-interceptor';

const settle = () => new Promise((resolve) => setTimeout(resolve));
const unauthorized = { status: 401, statusText: 'Unauthorized' };

describe('authInterceptor', () => {
  let client: HttpClient;
  let http: HttpTestingController;

  beforeEach(() => {
    localStorage.setItem(REFRESH_KEY, 'r1');
    TestBed.configureTestingModule({
      providers: [provideRouter([{ path: 'login', children: [] }]), provideHttpClient(withInterceptors([authInterceptor])), provideHttpClientTesting()],
    });
    client = TestBed.inject(HttpClient);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    http.verify();
    localStorage.clear();
  });

  it('renews only once for calls made at the same time and sends the new token', async () => {
    client.get('/api/appointments').subscribe();
    client.get('/api/activities').subscribe();
    await settle();

    http.expectOne('/auth/refresh').flush({ accessToken: 'a1', refreshToken: 'r2' });
    await settle();

    for (const url of ['/api/appointments', '/api/activities']) {
      const request = http.expectOne(url);
      expect(request.request.headers.get('Authorization')).toBe('Bearer a1');
      request.flush([]);
    }
    expect(localStorage.getItem(REFRESH_KEY)).toBe('r2');
  });

  it('renews an expired token and repeats the call', async () => {
    client.get('/api/me').subscribe();
    await settle();
    http.expectOne('/auth/refresh').flush({ accessToken: 'a1', refreshToken: 'r2' });
    await settle();
    http.expectOne('/api/me').flush(null, unauthorized);
    await settle();

    const renewal = http.expectOne('/auth/refresh');
    expect(renewal.request.body).toEqual({ refreshToken: 'r2' });
    renewal.flush({ accessToken: 'a2', refreshToken: 'r3' });
    await settle();

    const retry = http.expectOne('/api/me');
    expect(retry.request.headers.get('Authorization')).toBe('Bearer a2');
    retry.flush({});
  });

  it('forgets the session when the renewal is refused', async () => {
    client.get('/api/me').subscribe({ error: () => undefined });
    await settle();
    http.expectOne('/auth/refresh').flush(null, unauthorized);
    await settle();
    http.expectOne('/api/me').flush(null, unauthorized);
    await settle();

    expect(localStorage.getItem(REFRESH_KEY)).toBeNull();
  });

  it('does not send a token to other addresses', () => {
    client.get('https://exemplo.com/api/x').subscribe();

    const request = http.expectOne('https://exemplo.com/api/x');
    expect(request.request.headers.has('Authorization')).toBe(false);
    request.flush({});
  });
});
