import { TestBed } from '@angular/core/testing';
import { HttpErrorResponse } from '@angular/common/http';
import { SantaApi } from '../santa-api';
import { Invitation } from './invitation';

const ticket = {
  title: 'Samen',
  name: 'Lies',
  recipient: 'Jan',
  wishes: 'Boek',
  recipientWishes: '',
  budget: 25,
  exchangeDate: '2030-12-24',
  expires: Date.now() + 600000,
};

describe('Invitation', () => {
  async function render(api: Partial<SantaApi>) {
    TestBed.configureTestingModule({ providers: [{ provide: SantaApi, useValue: api }] });
    const fixture = TestBed.createComponent(Invitation);
    fixture.componentRef.setInput('token', 'example');
    await fixture.whenStable();
    return fixture;
  }

  it('edits only your own wishes and refreshes the other list safely', async () => {
    const save = vi.fn().mockResolvedValue({ ...ticket, wishes: 'Een pet' });
    const fixture = await render({
      ticket: vi
        .fn()
        .mockResolvedValueOnce(ticket)
        .mockResolvedValueOnce({ ...ticket, recipientWishes: 'Een tas' }),
      save,
    });
    const page: HTMLElement = fixture.nativeElement;
    expect(page.querySelector('h1')?.textContent).toBe('Jan');
    expect(page.textContent).toContain('24 december 2030');
    const field = page.querySelector('textarea')!;
    expect(field.value).toBe('Boek');
    field.value = 'Een pet';
    field.dispatchEvent(new Event('input'));
    await fixture.whenStable();
    page.querySelector<HTMLButtonElement>('section button')!.click();
    await fixture.whenStable();
    expect(page.textContent).toContain('Een tas');
    expect(field.value).toBe('Een pet');
    page.querySelector<HTMLButtonElement>('form button')!.click();
    await fixture.whenStable();
    expect(save).toHaveBeenCalledWith('example', 'Een pet');
    expect(page.textContent).toContain('Je wensen zijn bewaard');
  });

  it('preserves unsaved wishes and never submits the form during a change of scenery', async () => {
    const save = vi.fn();
    const ticketRequest = vi.fn().mockResolvedValue(ticket);
    const fixture = await render({ ticket: ticketRequest, save });
    const page: HTMLElement = fixture.nativeElement;
    const field = page.querySelector('textarea')!;
    field.value = 'Een verrassing';
    field.dispatchEvent(new Event('input'));
    const mascot = page.querySelector<HTMLButtonElement>('app-mascot button')!;
    for (let i = 0; i < 5; i++) mascot.click();
    await fixture.whenStable();
    expect(page.querySelector('app-coast')).toBeTruthy();
    expect(page.querySelector('textarea')?.value).toBe('Een verrassing');
    expect(page.querySelector('h1')?.textContent).toBe('Jan');
    expect(ticketRequest).toHaveBeenCalledTimes(1);
    expect(save).not.toHaveBeenCalled();
  });

  it('offers no edit option for an expired link', async () => {
    const fixture = await render({
      ticket: vi.fn().mockRejectedValue(new HttpErrorResponse({ status: 401 })),
    });
    expect(fixture.nativeElement.textContent).toContain('Deze link werkt niet meer');
    expect(fixture.nativeElement.querySelector('textarea')).toBeNull();
    expect(fixture.nativeElement.querySelector('app-mascot')).toBeNull();
  });

  it('keeps tickets open beyond the browser timeout limit, then expires them', async () => {
    const lifetime = 42 * 24 * 60 * 60 * 1000;
    vi.useFakeTimers({ toFake: ['Date', 'setTimeout', 'clearTimeout'] });
    try {
      const response = Promise.resolve({ ...ticket, expires: Date.now() + lifetime });
      TestBed.configureTestingModule({
        providers: [{ provide: SantaApi, useValue: { ticket: () => response } }],
      });
      const fixture = TestBed.createComponent(Invitation);
      fixture.componentRef.setInput('token', 'example');
      fixture.detectChanges();
      await response;
      vi.advanceTimersByTime(lifetime - 1);
      fixture.detectChanges();
      expect(fixture.nativeElement.querySelector('textarea')).toBeTruthy();
      vi.advanceTimersByTime(1);
      fixture.detectChanges();
      expect(fixture.nativeElement.textContent).toContain('Deze link werkt niet meer');
      expect(fixture.nativeElement.querySelector('textarea')).toBeNull();
    } finally {
      vi.useRealTimers();
    }
  });
});
