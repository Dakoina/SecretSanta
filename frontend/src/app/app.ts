import { Component, inject, signal } from '@angular/core';
import { version } from '../../package.json';
import { Theme } from './theme';
import { SantaApi } from './santa-api';
import { Invitation } from './invitation/invitation';
import { Organizer } from './organizer/organizer';
import { Welcome } from './welcome/welcome';
import { FestiveScene } from './festive-scene/festive-scene';

@Component({
  selector: 'app-root',
  imports: [Welcome, Organizer, Invitation, FestiveScene],
  templateUrl: './app.html',
  styleUrl: './app.css',
  host: {
    '(window:hashchange)': 'openLink()',
    '(window:storage)': 'theme.synchronize($event)',
    '(document:visibilitychange)': 'theme.refresh()',
    '(window:pageshow)': 'theme.refresh()',
    '[class.paused]': 'paused()',
    '[class.night]': 'theme.night()',
  },
})
export class App {
  protected readonly release = version;
  private readonly api = inject(SantaApi);
  protected readonly mode = signal<'checking' | 'preview' | 'live' | 'unknown'>('checking');
  protected readonly theme = inject(Theme);
  protected readonly paused = signal(false);
  protected readonly page = signal<'welcome' | 'organizer' | 'invitation'>('welcome');
  protected readonly key = signal('');

  constructor() {
    this.openLink();
    void this.checkMode();
  }

  private async checkMode() {
    try {
      const { preview } = await this.api.mode();
      this.mode.set(preview === true ? 'preview' : preview === false ? 'live' : 'unknown');
    } catch {
      this.mode.set('unknown');
    }
  }

  protected openLink() {
    const hash = location.hash;
    if (hash.startsWith('#lootje=')) {
      history.replaceState(null, '', location.pathname);
      const value = hash.slice(8);
      this.key.set(/^[a-zA-Z0-9_-]{43}$/.test(value) ? value : 'invalid');
      try {
        sessionStorage.setItem('lootje', this.key());
      } catch {
        /* private browsing */
      }
    } else {
      try {
        this.key.set(sessionStorage.getItem('lootje') ?? '');
      } catch {
        /* memory only */
      }
    }
    this.page.set(this.key() ? 'invitation' : 'welcome');
  }

  protected leave() {
    try {
      sessionStorage.removeItem('lootje');
    } catch {
      /* memory only */
    }
    this.key.set('');
    this.page.set('welcome');
    window.scrollTo(0, 0);
  }
}
