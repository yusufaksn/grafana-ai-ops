import { ComponentFixture, TestBed } from '@angular/core/testing';
import { AiProviders } from './ai-providers';

describe('AiProviders', () => {
  let component: AiProviders;
  let fixture: ComponentFixture<AiProviders>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AiProviders],
    }).compileComponents();

    fixture = TestBed.createComponent(AiProviders);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
