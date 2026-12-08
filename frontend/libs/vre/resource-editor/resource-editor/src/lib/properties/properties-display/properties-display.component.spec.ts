import { CUSTOM_ELEMENTS_SCHEMA } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Constants } from '@dasch-swiss/dsp-js';
import { ApiConstants } from '@dasch-swiss/vre/core/config';
import { DspResource, PropertyInfoValues } from '@dasch-swiss/vre/shared/app-common';
import { provideTranslateService } from '@ngx-translate/core';
import { NEVER, Observable, of, Subject } from 'rxjs';
import { ResourceFetcherService } from '../../representation/resource-fetcher.service';
import { PropertiesDisplayComponent } from './properties-display.component';

const prop = (id: string, values: unknown[]) =>
  ({
    propDef: { id, isEditable: true, subPropertyOf: [], labels: [], comments: [] },
    guiDef: {},
    values,
  }) as unknown as PropertyInfoValues;

const makeResource = (descriptionValues: unknown[]) =>
  ({
    res: { type: `${ApiConstants.apiKnoraOntologyUrl}#Thing` },
    resProps: [prop(Constants.HasDescription, descriptionValues), prop('http://example.org#hasTitle', ['t'])],
  }) as unknown as DspResource;

describe('PropertiesDisplayComponent', () => {
  let fixture: ComponentFixture<PropertiesDisplayComponent>;

  const render = (descriptionsEnabled$: Observable<boolean>, resource: DspResource) => {
    TestBed.configureTestingModule({
      imports: [PropertiesDisplayComponent],
      schemas: [CUSTOM_ELEMENTS_SCHEMA],
      providers: [provideTranslateService(), { provide: ResourceFetcherService, useValue: { descriptionsEnabled$ } }],
    });
    TestBed.overrideComponent(PropertiesDisplayComponent, { set: { template: '' } });
    fixture = TestBed.createComponent(PropertiesDisplayComponent);
    fixture.componentRef.setInput('resource', resource);
    fixture.detectChanges();
  };

  const ids = () => fixture.componentInstance.editableProperties().map(p => p.propDef.id);

  it('keeps the empty description row when descriptions are switched on', () => {
    render(of(true), makeResource([]));
    expect(ids()).toContain(Constants.HasDescription);
  });

  it('drops the empty description row when descriptions are switched off', () => {
    render(of(false), makeResource([]));
    expect(ids()).not.toContain(Constants.HasDescription);
  });

  it('drops the empty description row until the project has loaded', () => {
    render(NEVER, makeResource([]));
    expect(ids()).not.toContain(Constants.HasDescription);
  });

  it.each([true, false])('keeps a description with values when switched on = %s', enabled => {
    render(of(enabled), makeResource(['text']));
    expect(ids()).toContain(Constants.HasDescription);
  });

  it('shows a description with values while the project has not emitted', () => {
    render(new Subject<boolean>(), makeResource(['text']));
    expect(ids()).toContain(Constants.HasDescription);
  });
});
