import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormControl } from '@angular/forms';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { provideTranslateService } from '@ngx-translate/core';
import { CRS_84, CRS_LV95, GeolocationFormValue } from './geolocation-crs';
import { GeolocationValueComponent } from './geolocation-value.component';

describe('GeolocationValueComponent', () => {
  let fixture: ComponentFixture<GeolocationValueComponent>;
  let control: FormControl<GeolocationFormValue | null>;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [GeolocationValueComponent],
      providers: [provideTranslateService(), provideNoopAnimations()],
    });
    control = new FormControl<GeolocationFormValue | null>({ crs: CRS_84.iri, x: '8.5', y: '47.3', z: '' });
    fixture = TestBed.createComponent(GeolocationValueComponent);
    fixture.componentRef.setInput('control', control);
    fixture.detectChanges();
  });

  it('syncs parent control changes into the coordinate controls', () => {
    control.setValue({ crs: CRS_84.iri, x: '7.4', y: '46.9', z: '' });

    expect(fixture.componentInstance.xControl.value).toBe('7.4');
    expect(fixture.componentInstance.yControl.value).toBe('46.9');
  });

  it('stops listening to the parent control once destroyed', () => {
    const component = fixture.componentInstance;
    fixture.destroy();

    control.setValue({ crs: CRS_84.iri, x: '7.4', y: '46.9', z: '' });

    expect(component.xControl.value).toBe('8.5');
    expect(component.yControl.value).toBe('47.3');
  });

  it('syncs the elevation between the parent control and the z control', () => {
    control.setValue({ crs: CRS_84.iri, x: '8.5', y: '47.3', z: '412.50' });
    expect(fixture.componentInstance.zControl.value).toBe('412.50');

    fixture.componentInstance.zControl.setValue('1000');
    expect(control.value).toEqual({ crs: CRS_84.iri, x: '8.5', y: '47.3', z: '1000' });
  });

  it('keeps the elevation when x is edited', () => {
    control.setValue({ crs: CRS_84.iri, x: '8.5', y: '47.3', z: '412.50' });

    fixture.componentInstance.xControl.setValue('8.6');

    expect(control.value).toEqual({ crs: CRS_84.iri, x: '8.6', y: '47.3', z: '412.50' });
  });

  it('keeps the elevation when the CRS changes', () => {
    control.setValue({ crs: CRS_84.iri, x: '8.5', y: '47.3', z: '412.50' });

    fixture.componentInstance.crsControl.setValue(CRS_LV95.iri);

    expect(control.value?.z).toBe('412.50');
  });

  it('ignores the elevation when deciding whether the CRS changed without the coordinates', () => {
    const component = fixture.componentInstance;

    component.zControl.setValue('5');
    expect(component.crsChangedWithoutCoordinates).toBe(false);

    component.crsControl.setValue(CRS_LV95.iri);
    expect(component.crsChangedWithoutCoordinates).toBe(true);

    component.zControl.setValue('6');
    expect(component.crsChangedWithoutCoordinates).toBe(true);
  });

  it('does not carry a stale elevation into a new point after the value is cleared', () => {
    const component = fixture.componentInstance;
    control.setValue({ crs: CRS_84.iri, x: '8.5', y: '47.3', z: '412.50' });

    control.setValue(null);
    expect(component.zControl.value).toBe('');

    component.xControl.setValue('7.4');
    component.yControl.setValue('46.9');
    expect(control.value?.z).toBe('');
  });

  it.each(['9000.01', 'abc'])('marks the parent control invalid for the elevation %s', raw => {
    fixture.componentInstance.zControl.setValue(raw);

    expect(control.invalid).toBe(true);
  });

  it('yields an empty elevation once it is cleared', () => {
    fixture.componentInstance.zControl.setValue('412.50');
    fixture.componentInstance.zControl.setValue('');

    expect(control.value).toEqual({ crs: CRS_84.iri, x: '8.5', y: '47.3', z: '' });
  });
});
