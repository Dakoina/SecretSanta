import { NgOptimizedImage } from '@angular/common';
import { Component, computed, DestroyRef, inject, signal } from '@angular/core';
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
  protected readonly caption = signal<'Ho ho ho!' | 'Hi hi!'>('Hi hi!');
  protected readonly playing = signal(false);
  private readonly taps = signal(0);
  protected readonly laughing = computed(() => this.playing() || this.taps() > 0);
  private sound?: HTMLAudioElement;
  private reset?: ReturnType<typeof setTimeout>;

  constructor() {
    inject(DestroyRef).onDestroy(() => {
      clearTimeout(this.reset);
      if (this.sound && !this.sound.paused) this.sound.pause();
    });
  }

  protected tickle(deep: HTMLAudioElement, chuckle: HTMLAudioElement) {
    // Count every tap, but only start a new sound between bursts.
    if (!this.taps() && deep.paused && chuckle.paused) {
      this.sound = this.sound === deep ? chuckle : deep;
      this.caption.set(this.sound === deep ? 'Ho ho ho!' : 'Hi hi!');
      if (this.sound.canPlayType('audio/mpeg')) {
        // The visual response also works if playback is blocked.
        void this.sound.play().catch(() => this.playing.set(false));
      }
    }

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
