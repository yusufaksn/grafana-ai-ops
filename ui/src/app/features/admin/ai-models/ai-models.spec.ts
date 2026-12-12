import { ComponentFixture, TestBed } from '@angular/core/testing';
import { AiModels } from './ai-models';

describe('AiModels', () => {
  let component: AiModels;
  let fixture: ComponentFixture<AiModels>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AiModels],
    }).compileComponents();

    fixture = TestBed.createComponent(AiModels);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
