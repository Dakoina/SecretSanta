import { TestBed } from '@angular/core/testing';
import { TestMail } from './test-mail';

describe('TestMail', () => {
  it('only submits a single valid address, then clears it on close', async () => {
    const fixture = TestBed.createComponent(TestMail);
    const received: string[] = [];
    fixture.componentRef.setInput('preview', false);
    fixture.componentRef.setInput('send', async (address: string) => {
      received.push(address);
      return { sent: true, preview: false };
    });
    await fixture.whenStable();
    const page: HTMLElement = fixture.nativeElement;
    const enter = async (value: string) => {
      const field = page.querySelector('input')!;
      field.value = value;
      field.dispatchEvent(new Event('input'));
      await fixture.whenStable();
      page.querySelector('form')!.dispatchEvent(new Event('submit', { cancelable: true }));
      await fixture.whenStable();
    };
    await enter('first@example.org,second@example.org');
    expect(received).toEqual([]);
    await enter('first@example.org');
    expect(received).toEqual(['first@example.org']);
    expect(page.textContent).toContain('Testmail verstuurd');
    page.querySelector('dialog')!.dispatchEvent(new Event('close'));
    await fixture.whenStable();
    expect(page.querySelector('input')!.value).toBe('');
  });
});
