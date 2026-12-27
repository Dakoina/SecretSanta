import { Component, output } from '@angular/core';
import { NgOptimizedImage } from '@angular/common';
import { DrawInfo } from '../draw-info/draw-info';

@Component({
  selector: 'app-welcome',
  imports: [NgOptimizedImage, DrawInfo],
  templateUrl: './welcome.html',
  styleUrl: './welcome.css',
})
export class Welcome {
  readonly manage = output<void>();
}
