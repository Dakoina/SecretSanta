import { ComponentFixture, TestBed } from '@angular/core/testing';
import { WinterVillage } from './winter-village';

describe('WinterVillage', () => {
  let component: WinterVillage;
  let fixture: ComponentFixture<WinterVillage>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WinterVillage],
    }).compileComponents();

    fixture = TestBed.createComponent(WinterVillage);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
