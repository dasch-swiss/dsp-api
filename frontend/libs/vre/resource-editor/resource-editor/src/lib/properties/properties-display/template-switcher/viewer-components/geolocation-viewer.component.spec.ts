import { TestBed } from '@angular/core/testing';
import { ReadGeolocationValue } from '@dasch-swiss/dsp-js';
import { provideTranslateService } from '@ngx-translate/core';
import { CRS_84 } from '../value-components/geolocation-crs';
import { GeolocationViewerComponent } from './geolocation-viewer.component';

describe('GeolocationViewerComponent', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [GeolocationViewerComponent],
      providers: [provideTranslateService()],
    }).compileComponents();
  });

  it('separates the elevation from the CRS label with a space', () => {
    const fixture = TestBed.createComponent(GeolocationViewerComponent);
    fixture.componentRef.setInput('value', {
      geolocation: `<${CRS_84.iri}> POINT Z (8.55 47.37 412.50)`,
      crs: CRS_84.iri,
      shape: 'PointZ',
      coordinates: '8.55 47.37 412.50',
    } as ReadGeolocationValue);
    fixture.detectChanges();

    const element: HTMLElement = fixture.nativeElement;
    const elevation = element.querySelector('[data-cy=geolocation-elevation]')!.textContent!.trim();
    expect(element.textContent).toMatch(new RegExp(`${elevation}\\s+\\(`));
  });
});
