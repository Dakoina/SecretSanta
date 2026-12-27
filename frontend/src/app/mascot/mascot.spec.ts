import { TestBed } from '@angular/core/testing';
import { Mascot } from './mascot';

describe('Mascot', () => {
  function render() {
    const fixture = TestBed.createComponent(Mascot);
    fixture.detectChanges();
    const page: HTMLElement = fixture.nativeElement;
    const button = page.querySelector('button')!;
    const press = (count: number) => {
      for (let i = 0; i < count; i++) button.click();
      fixture.detectChanges();
    };
    return { fixture, page, button, press };
  }

  it('only counts consecutive presses and stops laughing after a pause', () => {
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] });
    try {
      const { fixture, page, press } = render();
      press(4);
      expect(page.querySelector('.laugh')).toBeTruthy();
      expect(page.querySelector('app-coast')).toBeNull();
      vi.advanceTimersByTime(700);
      fixture.detectChanges();
      expect(page.querySelector('.laugh')).toBeNull();
      press(1);
      expect(page.querySelector('app-coast')).toBeNull();
      fixture.destroy();
      expect(vi.getTimerCount()).toBe(0);
    } finally {
      vi.useRealTimers();
    }
  });

  it('changes the scenery in both directions without replacing the button', () => {
    const { page, button, press } = render();
    button.focus();
    press(5);
    expect(page.querySelector('app-coast')).toBeTruthy();
    expect(page.querySelector('app-deck-chair')).toBeTruthy();
    expect(document.activeElement).toBe(button);
    press(5);
    expect(page.querySelector('app-coast')).toBeNull();
    expect(page.querySelector('img')).toBeTruthy();
    expect(document.activeElement).toBe(button);
  });
});
