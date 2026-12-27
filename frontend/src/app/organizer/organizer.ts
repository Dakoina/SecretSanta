import { Component, computed, inject, output, signal } from '@angular/core';
import { form, FormField, required } from '@angular/forms/signals';
import { SantaApi, Overview, Project, formatGiftDate, euros, problem } from '../santa-api';
import { DrawForm } from './draw-form/draw-form';
import { TestMail } from './test-mail/test-mail';

@Component({
  selector: 'app-organizer',
  imports: [FormField, DrawForm, TestMail],
  templateUrl: './organizer.html',
  styleUrl: './organizer.css',
})
export class Organizer {
  private readonly api = inject(SantaApi);
  private readonly credentials = signal({ key: '' });
  readonly leave = output<void>();
  protected readonly loginForm = form(this.credentials, (s) => required(s.key));
  protected readonly sendTest = (email: string) =>
    this.api.testMail(this.credentials().key.trim(), email);
  protected readonly overview = signal<Overview | undefined>(undefined);
  protected readonly price = computed(() => euros(this.overview()?.budget ?? 0));
  protected readonly formatGiftDate = formatGiftDate;
  protected readonly busy = signal(false);
  protected readonly error = signal('');
  protected readonly confirmingClose = signal(false);
  protected readonly preparingNext = signal(false);
  protected readonly note = signal('');
  protected readonly sent = computed(
    () => this.overview()?.deliveries.filter((d) => d.sent).length ?? 0,
  );

  protected login() {
    return this.run((key) => this.api.status(key));
  }
  protected async start(project: Project, version: number) {
    await this.run((key) => this.api.start(key, project, version));
    if (!this.error()) this.preparingNext.set(false);
  }
  protected async close(version: number) {
    await this.run((key) => this.api.close(key, version));
    this.confirmingClose.set(false);
  }
  protected async resend(i: number, version: number) {
    await this.run((key) => this.api.resend(key, i, version));
    if (this.error()) return;
    const delivery = this.overview()?.deliveries[i];
    if (delivery?.sent)
      this.note.set(
        'Nieuwe link aangemaakt voor ' + delivery.name + '. De vorige link is vervallen.',
      );
    else this.error.set('Opnieuw versturen mislukt. Controleer de mailinstellingen.');
  }

  private async run(request: (key: string) => Promise<Overview>) {
    if (this.busy()) return;
    this.busy.set(true);
    this.error.set('');
    this.note.set('');
    try {
      this.overview.set(await request(this.credentials().key.trim()));
    } catch (e) {
      this.error.set(problem(e));
    } finally {
      this.busy.set(false);
    }
  }
}
