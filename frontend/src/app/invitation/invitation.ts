import {
  Component,
  DestroyRef,
  inject,
  input,
  output,
  signal,
  computed,
  OnInit,
} from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { form, FormField, maxLength } from '@angular/forms/signals';
import { SantaApi, Ticket, deadline, formatGiftDate, euros, problem } from '../santa-api';
import { Mascot } from '../mascot/mascot';
import { DrawInfo } from '../draw-info/draw-info';

@Component({
  selector: 'app-invitation',
  imports: [FormField, DrawInfo, Mascot],
  templateUrl: './invitation.html',
  styleUrl: './invitation.css',
})
export class Invitation implements OnInit {
  readonly token = input.required<string>();
  readonly leave = output<void>();
  private readonly api = inject(SantaApi);
  private readonly lifetime = inject(DestroyRef);
  protected readonly ticket = signal<Ticket | undefined>(undefined);
  protected readonly draft = signal({ wishes: '' });
  protected readonly fields = form(this.draft, (s) => maxLength(s.wishes, 1000));
  protected readonly busy = signal(false);
  protected readonly error = signal('');
  protected readonly invalid = signal(false);
  protected readonly feedback = signal('');
  protected readonly price = computed(() => euros(this.ticket()?.budget ?? 0));
  protected readonly until = computed(() => deadline(this.ticket()?.expires ?? 0));
  protected readonly formatGiftDate = formatGiftDate;
  protected readonly changed = computed(() => this.ticket()?.wishes !== this.draft().wishes);

  ngOnInit() {
    void this.load();
  }

  protected async load(save = false) {
    if (this.busy()) return;
    this.busy.set(true);
    this.error.set('');
    this.feedback.set('');
    try {
      const first = !this.ticket();
      const result = save
        ? await this.api.save(this.token(), this.draft().wishes)
        : await this.api.ticket(this.token());
      if (this.lifetime.destroyed) return;
      if (first) this.scheduleExpiry(result.expires);
      if (this.invalid()) return;
      if (first || save || !this.changed()) this.draft.set({ wishes: result.wishes });
      this.ticket.set(result);
      if (save)
        this.feedback.set(result.wishes ? 'Je wensen zijn bewaard.' : 'Je lijstje is leeggemaakt.');
      else if (!first) this.feedback.set('Het lijstje is bijgewerkt.');
    } catch (e) {
      if (e instanceof HttpErrorResponse && e.status === 401) {
        this.ticket.set(undefined);
        this.invalid.set(true);
      }
      this.error.set(problem(e));
    } finally {
      this.busy.set(false);
    }
  }

  private scheduleExpiry(expires: number) {
    // Browser timers overflow after about 24.9 days. Recheck the deadline in shorter steps.
    let timer: ReturnType<typeof setTimeout>;
    const check = () => {
      const remaining = expires - Date.now();
      if (remaining > 0) {
        timer = setTimeout(check, Math.min(remaining, 7 * 24 * 60 * 60 * 1000));
      } else {
        this.ticket.set(undefined);
        this.invalid.set(true);
      }
    };
    check();
    this.lifetime.onDestroy(() => clearTimeout(timer));
  }
}
