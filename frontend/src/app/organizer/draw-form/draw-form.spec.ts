import { TestBed } from '@angular/core/testing';
import { DrawForm } from './draw-form';

describe('DrawForm', () => {
  it('starts at €20, supports extra rows and removes only the chosen guest', async () => {
    const fixture = TestBed.createComponent(DrawForm);
    await fixture.whenStable();
    const page: HTMLElement = fixture.nativeElement;
    const names = () => [...page.querySelectorAll<HTMLInputElement>('[placeholder="Naam"]')];
    const remove = (number: number) =>
      page.querySelector<HTMLButtonElement>('[aria-label="Deelnemer ' + number + ' verwijderen"]')!;
    expect(page.querySelector<HTMLInputElement>('[inputmode=decimal]')!.value).toBe('20');
    const date = page.querySelector<HTMLInputElement>('[type=date]')!;
    expect(date.value).toBe('');
    expect(date.min).toMatch(/^\d{4}-\d{2}-\d{2}$/);
    expect(names()).toHaveLength(5);
    page.querySelector<HTMLButtonElement>('.add')!.click();
    await fixture.whenStable();
    expect(names()).toHaveLength(6);
    expect(document.activeElement).toBe(names()[5]);
    names()[5].value = 'Nieuwe deelnemer';
    names()[5].dispatchEvent(new Event('input'));
    for (let count = 5; count >= 3; count--) {
      remove(2).click();
      await fixture.whenStable();
      expect(names()).toHaveLength(count);
      expect(names().at(-1)?.value).toBe('Nieuwe deelnemer');
    }
    expect(remove(1).disabled).toBe(true);
  });

  it('checks duplicate addresses and requires confirmation before drawing', async () => {
    const fixture = TestBed.createComponent(DrawForm);
    await fixture.whenStable();
    const page: HTMLElement = fixture.nativeElement;
    const start = vi.fn();
    fixture.componentInstance.start.subscribe(start);
    const fill = (selector: string, value: string) => {
      const field = page.querySelector<HTMLInputElement>(selector)!;
      field.value = value;
      field.dispatchEvent(new Event('input'));
    };
    fill('[inputmode=decimal]', '20,50');
    fill('[type=date]', '2099-12-24');
    for (let i = 1; i <= 5; i++) {
      fill('[aria-label="Naam ' + i + '"]', 'Gast ' + i);
      fill('[aria-label="E-mailadres ' + i + '"]', 'test' + i + '@example.org');
    }
    fill('[aria-label="E-mailadres 5"]', 'TEST1@example.org');
    await fixture.whenStable();
    page.querySelector<HTMLButtonElement>('button[type=submit]')!.click();
    await fixture.whenStable();
    expect(page.textContent).toContain('eigen e-mailadres');
    fill('[aria-label="E-mailadres 5"]', 'test5@example.org');
    await fixture.whenStable();
    page.querySelector<HTMLButtonElement>('button[type=submit]')!.click();
    await fixture.whenStable();
    expect(page.textContent).toContain('Klopt alles?');
    expect(page.textContent).toContain('24 december 2099');
    expect(start).not.toHaveBeenCalled();
    page.querySelector<HTMLButtonElement>('.primary')!.click();
    expect(start).toHaveBeenCalledWith(
      expect.objectContaining({ budget: 20.5, exchangeDate: '2099-12-24' }),
    );
  });
});
