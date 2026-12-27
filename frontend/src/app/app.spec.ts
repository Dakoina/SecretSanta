import { TestBed } from '@angular/core/testing';
import { App } from './app';
import { version } from '../../package.json';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';

describe('Secret Santa', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClientTesting()] });
  });

  it('only hides the mail warning in confirmed production mode', async () => {
    const fixture = TestBed.createComponent(App);
    TestBed.inject(HttpTestingController).expectOne('/api/mode').flush({ preview: false });
    await fixture.whenStable();
    expect(fixture.nativeElement.querySelector('.mode')).toBeNull();
    expect(fixture.nativeElement.querySelector('footer small')?.textContent).toBe('v' + version);
  });

  it('warns if the delivery mode cannot be read', async () => {
    const fixture = TestBed.createComponent(App);
    TestBed.inject(HttpTestingController)
      .expectOne('/api/mode')
      .flush({}, { status: 503, statusText: 'Offline' });
    await fixture.whenStable();
    expect(fixture.nativeElement.textContent).toContain('Mailmodus onbekend');
  });

  it('only shows public information until the organizer logs in', async () => {
    const fixture = TestBed.createComponent(App);
    TestBed.inject(HttpTestingController).expectOne('/api/mode').flush({ preview: true });
    await fixture.whenStable();
    const page: HTMLElement = fixture.nativeElement;
    expect(page.textContent).toContain('Testmodus · Geen echte mails');
    expect(page.querySelector('h1')?.textContent).toContain('Secret Santa');
    expect(page.querySelector('input')).toBeNull();
    const mascot = page.querySelector<HTMLButtonElement>('app-mascot button')!;
    for (let i = 0; i < 5; i++) mascot.click();
    await fixture.whenStable();
    expect(page.querySelector('app-coast')).toBeTruthy();
    page.querySelector<HTMLButtonElement>('app-welcome .primary')!.click();
    await fixture.whenStable();
    expect(page.querySelector('app-mascot')).toBeNull();
    expect(page.querySelector('input[type=password]')).toBeTruthy();
    expect(page.querySelector('input[type=email]')).toBeNull();
  });
});
