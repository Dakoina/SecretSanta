import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FestiveScene } from './festive-scene';

describe('FestiveScene', () => {
  let component: FestiveScene;
  let fixture: ComponentFixture<FestiveScene>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [FestiveScene],
    }).compileComponents();

    fixture = TestBed.createComponent(FestiveScene);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
