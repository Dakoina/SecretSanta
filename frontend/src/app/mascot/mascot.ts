import { NgOptimizedImage } from '@angular/common';
import { Component, DestroyRef, inject, signal } from '@angular/core';
import { Coast } from '../coast/coast';
import { DeckChair } from '../deck-chair/deck-chair';

@Component({
  selector: 'app-mascot',
  imports: [NgOptimizedImage, Coast, DeckChair],
  styleUrl: './mascot.css',
  templateUrl: './mascot.html',
})
export class Mascot {
  protected readonly holiday = signal(false);
  protected readonly taps = signal(0);
  private reset?: ReturnType<typeof setTimeout>;

  constructor() {
    inject(DestroyRef).onDestroy(() => clearTimeout(this.reset));
  }

  protected tickle() {
    clearTimeout(this.reset);
    if (this.taps() === 4) {
      this.taps.set(0);
      this.holiday.update((active) => !active);
      return;
    }
    this.taps.update((count) => count + 1);
    this.reset = setTimeout(() => this.taps.set(0), 680);
  }
}
