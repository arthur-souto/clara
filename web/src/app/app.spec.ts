import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { App } from './app';

describe('App', () => {
  it('renders the shell with the brand name', async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();

    expect(fixture.nativeElement.querySelector('header').textContent).toContain('Clara');
  });

  it.each([true, false])('shows the registration link only in dev (%s)', async (devEndpoints) => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    const fixture = TestBed.createComponent(App);

    TestBed.inject(HttpTestingController).expectOne('/api/features').flush({ devEndpoints });
    await fixture.whenStable();

    expect(fixture.nativeElement.querySelector('nav').textContent.includes('Nova instalação')).toBe(devEndpoints);
  });
});
