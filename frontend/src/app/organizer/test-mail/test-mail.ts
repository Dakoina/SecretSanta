import { Component, input, signal } from '@angular/core';
import { form, FormField, required, email, maxLength } from '@angular/forms/signals';
import { problem } from '../../santa-api';

@Component({
  imports: [FormField],
  selector: 'app-test-mail',
  styleUrl: './test-mail.css',
  templateUrl: './test-mail.html',
})
export class TestMail {
  readonly send = input.required<(email: string) => Promise<{ sent: boolean; preview: boolean }>>();
  readonly preview = input.required<boolean>();
  readonly disabled = input(false);
  protected readonly model = signal({ address: '' });
  protected readonly fields = form(this.model, (s) => {
    required(s.address);
    email(s.address);
    maxLength(s.address, 254);
  });
  protected readonly busy = signal(false);
  protected readonly error = signal('');
  protected readonly success = signal('');

  protected reset() {
    this.fields().reset({ address: '' });
    this.error.set('');
    this.success.set('');
  }

  protected async submit() {
    if (this.busy() || this.disabled() || this.success()) return;
    if (this.fields().invalid()) {
      this.error.set('Vul één geldig e-mailadres in.');
      return;
    }
    const address = this.model().address.trim();
    this.busy.set(true);
    this.error.set('');
    try {
      const result = await this.send()(address);
      if (!result.sent) {
        this.error.set(
          result.preview
            ? 'Controleer de schrijfrechten van het postvak.'
            : 'Versturen mislukt. Controleer het adres en de mailinstellingen.',
        );
        return;
      }
      this.success.set(
        result.preview
          ? 'De testmail staat in het lokale postvak als testmail.html en testmail.txt.'
          : 'Testmail verstuurd naar ' + address + '. Kijk ook even in je spamfolder.',
      );
    } catch (e) {
      this.error.set(problem(e));
    } finally {
      this.busy.set(false);
    }
  }
}
