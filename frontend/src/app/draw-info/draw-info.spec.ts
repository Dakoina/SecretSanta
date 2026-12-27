import { TestBed } from '@angular/core/testing';
import { DrawInfo } from './draw-info';

describe('DrawInfo', () => {
  it('explains the fixed guest list, email invitations and expiry', async () => {
    const fixture = TestBed.createComponent(DrawInfo);
    await fixture.whenStable();
    const page: HTMLElement = fixture.nativeElement;
    const dialog = page.querySelector('dialog')!;
    expect(dialog.open).toBe(false);
    expect(page.querySelector('[aria-haspopup="dialog"]')).toBeTruthy();
    expect(dialog.textContent).toContain('niemand meer toevoegen');
    expect(dialog.textContent).toContain('automatisch een mail');
    expect(dialog.textContent).toContain('7 dagen');
    expect(dialog.textContent).toContain('beheersleutel');
    expect(dialog.textContent).toContain('Nieuwe trekking');
  });
});
