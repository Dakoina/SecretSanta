import {
  afterNextRender,
  Component,
  computed,
  ElementRef,
  inject,
  Injector,
  input,
  output,
  signal,
  viewChildren,
} from '@angular/core';
import {
  applyEach,
  email,
  form,
  FormField,
  maxLength,
  pattern,
  required,
} from '@angular/forms/signals';
import { Project, formatGiftDate, todayInBrussels, euros } from '../../santa-api';

@Component({
  selector: 'app-draw-form',
  imports: [FormField],
  templateUrl: './draw-form.html',
  styleUrl: './draw-form.css',
})
export class DrawForm {
  private readonly injector = inject(Injector);
  private readonly names = viewChildren<ElementRef<HTMLInputElement>>('guestName');
  protected readonly minimum = 3;
  protected readonly today = todayInBrussels();
  protected readonly formatGiftDate = formatGiftDate;
  readonly preview = input(false);
  readonly busy = input(false);
  readonly start = output<Project>();
  protected readonly model = signal({
    title: 'Kerst met de familie',
    budget: '20',
    exchangeDate: '',
    guests: Array.from({ length: 5 }, () => ({ name: '', email: '' })),
  });
  protected readonly fields = form(this.model, (s) => {
    required(s.title);
    pattern(s.title, /\S/);
    maxLength(s.title, 60);
    required(s.budget);
    required(s.exchangeDate);
    pattern(s.budget, /^\d{1,4}([.,]\d{1,2})?$/);
    applyEach(s.guests, (g) => {
      required(g.name);
      pattern(g.name, /\S/);
      maxLength(g.name, 40);
      required(g.email);
      email(g.email);
      maxLength(g.email, 254);
    });
  });
  protected readonly reviewing = signal(false);
  protected readonly error = signal('');
  protected readonly amount = computed(() => Number(this.model().budget.replace(',', '.')));
  protected readonly price = computed(() => euros(this.amount()));
  protected readonly count = computed(() => this.model().guests.length);

  protected addGuest() {
    this.error.set('');
    this.model.update((data) => ({ ...data, guests: [...data.guests, { name: '', email: '' }] }));
    this.focusName(this.count() - 1);
  }

  protected removeGuest(index: number) {
    if (this.count() <= this.minimum) return;
    this.error.set('');
    this.model.update((data) => ({ ...data, guests: data.guests.filter((_, i) => i !== index) }));
    this.focusName(Math.min(index, this.count() - 1));
  }

  private focusName(index: number) {
    afterNextRender(() => this.names()[index]?.nativeElement.focus(), { injector: this.injector });
  }

  protected review() {
    this.error.set('');
    const { guests } = this.model();
    if (this.fields.title().invalid()) this.error.set('Geef je trekking een naam.');
    else if (this.fields.budget().invalid() || this.amount() <= 0 || this.amount() > 9999)
      this.error.set('Kies een richtprijs tussen € 0,01 en € 9.999 met maximaal twee decimalen.');
    else if (this.fields.exchangeDate().invalid() || this.model().exchangeDate < todayInBrussels())
      this.error.set('Kies vandaag of een latere datum voor de cadeau-uitwisseling.');
    else if (this.fields().invalid())
      this.error.set(
        'Vul voor iedereen een naam en geldig e-mailadres in of verwijder de lege rij.',
      );
    else if (new Set(guests.map((g) => g.name.trim().toLowerCase())).size !== guests.length)
      this.error.set('Geef iedereen een unieke naam. Voeg eventueel een initiaal toe.');
    else if (new Set(guests.map((g) => g.email.trim().toLowerCase())).size !== guests.length)
      this.error.set('Iedereen heeft een eigen e-mailadres nodig.');
    else this.reviewing.set(true);
  }

  protected confirm() {
    this.start.emit({ ...this.model(), budget: this.amount() });
  }
}
