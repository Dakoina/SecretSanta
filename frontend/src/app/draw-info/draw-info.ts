import { Component, input } from '@angular/core';
import { formatGiftDate } from '../santa-api';

@Component({
  imports: [],
  selector: 'app-draw-info',
  styleUrl: './draw-info.css',
  templateUrl: './draw-info.html',
})
export class DrawInfo {
  readonly exchangeDate = input<string | null>();
  protected readonly formatGiftDate = formatGiftDate;
}
