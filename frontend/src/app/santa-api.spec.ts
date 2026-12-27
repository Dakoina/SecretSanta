import { TestBed } from '@angular/core/testing';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { SantaApi } from './santa-api';

describe('SantaApi', () => {
  it('sends the mode shown to the organizer with the test address', async () => {
    TestBed.configureTestingModule({ providers: [provideHttpClientTesting()] });
    const api = TestBed.inject(SantaApi);
    const http = TestBed.inject(HttpTestingController);
    const login = api.status('example');
    http.expectOne('/api/admin').flush({ preview: true });
    await login;
    const pending = api.testMail('example', 'me@example.org');
    const request = http.expectOne('/api/admin/test-mail');
    expect(request.request.headers.get('Authorization')).toBe('Bearer example');
    expect(request.request.headers.get('X-Preview')).toBe('true');
    expect(request.request.body).toEqual({ email: 'me@example.org' });
    request.flush({ preview: true, sent: true });
    await pending;
    http.verify();
  });
  it('only closes the round the organizer is viewing', async () => {
    TestBed.configureTestingModule({ providers: [provideHttpClientTesting()] });
    const api = TestBed.inject(SantaApi);
    const http = TestBed.inject(HttpTestingController);
    const pending = api.close('example', 3);
    const request = http.expectOne('/api/admin');
    expect(request.request.method).toBe('DELETE');
    expect(request.request.headers.get('X-Draw-Version')).toBe('3');
    request.flush({});
    await pending;
    http.verify();
  });

  it('sends access in a header and never lets callers select another participant when saving', async () => {
    TestBed.configureTestingModule({ providers: [provideHttpClientTesting()] });
    const api = TestBed.inject(SantaApi);
    const http = TestBed.inject(HttpTestingController);
    const pending = api.save('example', 'Boek');
    const request = http.expectOne('/api/ticket');
    expect(request.request.method).toBe('PUT');
    expect(request.request.headers.get('Authorization')).toBe('Bearer example');
    expect(request.request.body).toEqual({ wishes: 'Boek' });
    request.flush({});
    await pending;
    http.verify();
  });
});
