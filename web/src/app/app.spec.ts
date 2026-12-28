import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Shell } from './layout/shell';

describe('Shell', () => {
  it('renders the shell with the brand name', async () => {
    await TestBed.configureTestingModule({
      imports: [Shell],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    const fixture = TestBed.createComponent(Shell);
    TestBed.tick();
    const http = TestBed.inject(HttpTestingController);
    http.expectOne('/api/features').flush({ devEndpoints: false });
    TestBed.inject(HttpTestingController).expectOne('/api/me').flush({ id: '0b7c2f4e-9a51-4d0e-8a3f-2f6f1c9d7a11', name: 'Ana Souza', email: 'ana@exemplo.com', hasPhoto: false, admin: false });
    await fixture.whenStable();

    const header = fixture.nativeElement.querySelector('header').textContent;
    for (const text of ['Ana Souza', 'ana@exemplo.com', 'AS']) {
      expect(header).toContain(text);
    }
    expect(fixture.nativeElement.querySelector('header img').alt).toBe('Clara');
  });

  it.each([true, false])('shows the registration link only in dev (%s)', async (devEndpoints) => {
    await TestBed.configureTestingModule({
      imports: [Shell],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    const fixture = TestBed.createComponent(Shell);

    TestBed.tick();
    TestBed.inject(HttpTestingController).expectOne('/api/features').flush({ devEndpoints });
    TestBed.inject(HttpTestingController).expectOne('/api/me').flush({ id: '0b7c2f4e-9a51-4d0e-8a3f-2f6f1c9d7a11', name: 'Ana Souza', email: 'ana@exemplo.com', hasPhoto: false, admin: false });
    await fixture.whenStable();

    expect(fixture.nativeElement.querySelector('nav').textContent.includes('Nova instalação')).toBe(devEndpoints);
  });

  it.each([true, false])('shows the administration link only to administrators (%s)', async (admin) => {
    await TestBed.configureTestingModule({
      imports: [Shell],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    const fixture = TestBed.createComponent(Shell);
    TestBed.tick();
    const http = TestBed.inject(HttpTestingController);
    http.expectOne('/api/features').flush({ devEndpoints: false });
    http.expectOne('/api/me').flush({ id: 'u1', name: 'Ana', email: 'ana@exemplo.com', hasPhoto: false, admin });
    await fixture.whenStable();

    expect(fixture.nativeElement.querySelector('nav').textContent.includes('Administrador')).toBe(admin);
  });
});
