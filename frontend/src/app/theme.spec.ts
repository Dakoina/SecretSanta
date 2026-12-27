import { TestBed } from '@angular/core/testing';
import { daylight, Theme } from './theme';

describe('Brussels daylight', () => {
  afterEach(() => {
    localStorage.removeItem('secret-santa-theme');
    vi.useRealTimers();
  });

  it('switches at the two solar events, including across UTC midnight', () => {
    for (const date of ['2026-06-21', '2026-12-21']) {
      const midnight = Date.parse(date + 'T00:00:00Z');
      const morning = daylight(midnight);
      const evening = daylight(morning.next);
      expect(morning.night).toBe(true);
      expect(evening.night).toBe(false);
      expect(daylight(evening.next - 1).night).toBe(false);
      expect(daylight(evening.next)).toEqual(daylight(midnight + 86400000));
    }
    const summer = daylight(Date.parse('2026-06-21T18:00:00Z'));
    const winter = daylight(Date.parse('2026-12-21T18:00:00Z'));
    expect(summer.night).toBe(false);
    expect(winter.night).toBe(true);
  });

  it('updates while open, remembers manual mode and returns to auto', () => {
    vi.useFakeTimers();
    const now = Date.parse('2026-12-21T12:00:00Z');
    vi.setSystemTime(now);
    const theme = TestBed.inject(Theme);
    expect(theme.auto()).toBe(true);
    expect(theme.night()).toBe(false);
    vi.advanceTimersByTime(daylight(now).next - now);
    expect(theme.night()).toBe(true);
    theme.toggle();
    expect(theme.auto()).toBe(false);
    expect(localStorage.getItem('secret-santa-theme')).toBe('day');
    theme.refresh();
    expect(theme.night()).toBe(false);
    theme.toggleAuto();
    expect(theme.night()).toBe(true);
  });
});
