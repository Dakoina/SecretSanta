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

  it('alternates sounds between bursts without autoplay or overlapping playback', () => {
    const { page, press } = render();
    const [deep, chuckle] = Array.from(page.querySelectorAll('audio'));
    for (const clip of [deep, chuckle]) {
      expect(clip.autoplay).toBe(false);
      vi.spyOn(clip, 'canPlayType').mockReturnValue('probably');
      vi.spyOn(clip, 'play').mockResolvedValue();
    }
    const paused = vi.spyOn(deep, 'paused', 'get').mockReturnValue(true);
    press(5);
    expect(deep.play).toHaveBeenCalledTimes(1);
    expect(chuckle.play).not.toHaveBeenCalled();
    paused.mockReturnValue(false);
    press(5);
    expect(chuckle.play).not.toHaveBeenCalled();
    paused.mockReturnValue(true);
    press(1);
    expect(page.querySelector('.laugh')?.textContent).toBe('Hi hi!');
    expect(chuckle.play).toHaveBeenCalledTimes(1);
    press(4);
    press(1);
    expect(page.querySelector('.laugh')?.textContent).toBe('Ho ho ho!');
    expect(deep.play).toHaveBeenCalledTimes(2);
  });

  it('still changes scenery when playback is blocked', async () => {
    const { page, press } = render();
    const deep = page.querySelector('audio')!;
    vi.spyOn(deep, 'canPlayType').mockReturnValue('probably');
    vi.spyOn(deep, 'play').mockRejectedValue(new Error('Muted'));
    press(5);
    await Promise.resolve();
    expect(page.querySelector('app-coast')).toBeTruthy();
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
