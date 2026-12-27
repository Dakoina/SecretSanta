import { TestBed } from '@angular/core/testing';
import { App } from './app';

describe('Secret Santa', () => {
  it('only shows public information until the organizer logs in', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const page: HTMLElement = fixture.nativeElement;
    expect(page.querySelector('h1')?.textContent).toContain('Secret Santa');
    expect(page.querySelector('input')).toBeNull();
    page.querySelector('button')!.click();
    await fixture.whenStable();
    expect(page.querySelector('input[type=password]')).toBeTruthy();
    expect(page.querySelector('input[type=email]')).toBeNull();
  });
});
