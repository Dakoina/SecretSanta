import { Component, output } from '@angular/core';
import { Mascot } from '../mascot/mascot';
import { DrawInfo } from '../draw-info/draw-info';

@Component({
  selector: 'app-welcome',
  imports: [Mascot, DrawInfo],
  templateUrl: './welcome.html',
  styleUrl: './welcome.css',
})
export class Welcome {
  readonly manage = output<void>();
}
