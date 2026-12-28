import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ClaraApi } from './clara-api';

describe('ClaraApi', () => {
  let api: ClaraApi;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    api = TestBed.inject(ClaraApi);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('asks for the invitation as a url', () => {
    api
      .registerInstallation({ customerName: 'A', phone: '1', address: 'B', date: '2027-01-10', shift: 'MORNING' })
      .subscribe();

    const request = http.expectOne('/dev/installations?asUrl=true');
    expect(request.request.method).toBe('POST');
    request.flush({ url: 'https://t.me/bot?start=x' });
  });

  it('sends only the filled report filters, one parameter per situation', () => {
    api
      .exportAppointments({
        from: '2027-01-01',
        to: '',
        outcome: ['PENDING', 'NO_ANSWER'],
        shift: '',
        q: '',
        linked: 'false',
        testCustomer: '',
        hideReplaced: false,
      })
      .subscribe();

    http
      .expectOne('/reports/appointments.xlsx?from=2027-01-01&outcome=PENDING&outcome=NO_ANSWER&linked=false')
      .flush(new Blob());
  });
});
