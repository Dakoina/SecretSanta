import { computed, DestroyRef, inject, Service, signal } from '@angular/core';

type Preference = 'auto' | 'day' | 'night';
const storageKey = 'secret-santa-theme';
const dayMs = 86_400_000;
const rad = Math.PI / 180;
const latitude = 50.85 * rad;
const longitude = 4.35 * rad;
const clock = new Intl.DateTimeFormat('nl-BE', {
  timeZone: 'Europe/Brussels',
  hour: '2-digit',
  minute: '2-digit',
});

// Both events in Brussels fall within the same UTC date. Estimate the solar
// coordinates at noon, then refine at the event itself. https://aa.usno.navy.mil/faq/sun_approx
function solarEvent(midnight: number, direction: -1 | 1) {
  let estimate = midnight + dayMs / 2;
  for (let step = 0; step < 2; step++) {
    const days = (estimate - Date.UTC(2000, 0, 1, 12)) / dayMs;
    const anomaly = (357.529 + 0.98560028 * days) * rad;
    const mean = (280.459 + 0.98564736 * days) * rad;
    const sun = mean + rad * (1.915 * Math.sin(anomaly) + 0.02 * Math.sin(2 * anomaly));
    const tilt = (23.439 - 0.00000036 * days) * rad;
    const declination = Math.asin(Math.sin(tilt) * Math.sin(sun));
    const rightAscension = Math.atan2(Math.cos(tilt) * Math.sin(sun), Math.cos(sun));
    const correction = Math.atan2(Math.sin(mean - rightAscension), Math.cos(mean - rightAscension));
    const angle = Math.acos(
      (Math.sin((-50 / 60) * rad) - Math.sin(latitude) * Math.sin(declination)) /
        (Math.cos(latitude) * Math.cos(declination)),
    );
    estimate =
      midnight + dayMs * (0.5 + (direction * angle - longitude - correction) / (2 * Math.PI));
  }
  return Math.round(estimate / 60000) * 60000;
}

export function daylight(now: number) {
  const today = Math.floor(now / dayMs) * dayMs;
  const sunrise = solarEvent(today, -1);
  if (now < sunrise) return { night: true, next: sunrise };
  const sunset = solarEvent(today, 1);
  if (now < sunset) return { night: false, next: sunset };
  return { night: true, next: solarEvent(today + dayMs, -1) };
}

function preference(): Preference {
  try {
    const stored = localStorage.getItem(storageKey);
    if (stored === 'night' || stored === 'day') return stored;
  } catch {
    /* Storage is optional. */
  }
  return 'auto';
}

@Service()
export class Theme {
  private timer?: ReturnType<typeof setTimeout>;
  private readonly choice = signal(preference());
  private readonly sun = signal(daylight(Date.now()));
  readonly auto = computed(() => this.choice() === 'auto');
  readonly night = computed(() => (this.auto() ? this.sun().night : this.choice() === 'night'));
  readonly hint = computed(() =>
    this.auto()
      ? (this.night() ? 'Zonsopgang' : 'Zonsondergang') +
        ' om ' +
        clock.format(this.sun().next) +
        ' in Brussel. Klik om deze weergave te behouden.'
      : 'Automatisch wisselen bij zonsopgang en zonsondergang in Brussel',
  );

  constructor() {
    this.refresh();
    inject(DestroyRef).onDestroy(() => clearTimeout(this.timer));
  }

  toggle() {
    this.select(this.night() ? 'day' : 'night');
  }
  toggleAuto() {
    this.select(this.auto() ? (this.night() ? 'night' : 'day') : 'auto');
  }

  refresh() {
    clearTimeout(this.timer);
    if (!this.auto()) return;
    const now = Date.now();
    const sun = daylight(now);
    this.sun.set(sun);
    this.timer = setTimeout(() => this.refresh(), sun.next - now);
  }

  synchronize(event: StorageEvent) {
    if (event.key !== storageKey && event.key !== null) return;
    this.choice.set(preference());
    this.refresh();
  }

  private select(choice: Preference) {
    this.choice.set(choice);
    try {
      localStorage.setItem(storageKey, choice);
    } catch {
      /* In-memory fallback. */
    }
    this.refresh();
  }
}
