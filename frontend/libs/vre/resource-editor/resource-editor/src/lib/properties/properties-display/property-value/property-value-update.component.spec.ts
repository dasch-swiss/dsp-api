import { CUSTOM_ELEMENTS_SCHEMA } from '@angular/core';
import { ComponentFixture, fakeAsync, flush, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { Constants, ReadIntValue } from '@dasch-swiss/dsp-js';
import { DspApiConnectionToken } from '@dasch-swiss/vre/core/config';
import { ResourceService } from '@dasch-swiss/vre/shared/app-common';
import { provideTranslateService } from '@ngx-translate/core';
import { config, of, Subject } from 'rxjs';
import { ResourceFetcherService } from '../../../representation/resource-fetcher.service';
import { TemplateEditorSwitcherComponent } from '../template-switcher/template-editor-switcher.component';
import { PropertyValueBasicCommentComponent } from './property-value-basic-comment.component';
import { PropertyValueEditComponent } from './property-value-edit.component';
import { PropertyValueUpdateComponent } from './property-value-update.component';
import { PropertyValueService } from './property-value.service';

describe('PropertyValueUpdateComponent', () => {
  let fixture: ComponentFixture<PropertyValueUpdateComponent>;
  let response: Subject<unknown>;
  let updateValue: jest.Mock;
  let toggleOpenedValue: jest.Mock;
  let unhandledError: jest.Mock;
  const previousOnUnhandledError = config.onUnhandledError;

  const readValue = Object.assign(new ReadIntValue(), { id: 'http://rdfh.ch/res/value', int: 1 });

  const editor = (): PropertyValueEditComponent =>
    fixture.debugElement.query(By.directive(PropertyValueEditComponent)).componentInstance;
  const saveButton = (): HTMLButtonElement => fixture.nativeElement.querySelector('[data-cy="save-button"]');

  /** Types a new value and clicks save, as the user does. */
  const editAndSave = () => {
    editor().group.controls.item.setValue(42);
    fixture.detectChanges();
    saveButton().focus();
    saveButton().click();
    fixture.detectChanges();
  };

  beforeEach(async () => {
    response = new Subject();
    updateValue = jest.fn(() => response);
    toggleOpenedValue = jest.fn();
    // The component rethrows a failed update for the global error handler; keep it out of the test run.
    unhandledError = jest.fn();
    config.onUnhandledError = unhandledError;

    await TestBed.configureTestingModule({
      imports: [PropertyValueUpdateComponent],
      providers: [
        provideTranslateService(),
        { provide: DspApiConnectionToken, useValue: { v2: { values: { updateValue } } } },
        { provide: ResourceFetcherService, useValue: { reload: jest.fn(), descriptionsEnabled$: of(false) } },
        { provide: ResourceService, useValue: { getProjectShortcode: () => '0000' } },
        {
          provide: PropertyValueService,
          useValue: {
            propertyDefinition: { objectType: Constants.IntValue, id: 'http://example.org/prop' },
            editModeData: {
              resource: { id: 'http://rdfh.ch/res', type: 'Thing', attachedToProject: 'p' },
              values: [readValue],
            },
            toggleOpenedValue,
          },
        },
      ],
    })
      .overrideComponent(PropertyValueEditComponent, {
        remove: { imports: [TemplateEditorSwitcherComponent, PropertyValueBasicCommentComponent] },
        add: { schemas: [CUSTOM_ELEMENTS_SCHEMA] },
      })
      .compileComponents();

    fixture = TestBed.createComponent(PropertyValueUpdateComponent);
    fixture.componentInstance.index = 0;
    fixture.detectChanges();
  });

  afterEach(() => {
    config.onUnhandledError = previousOnUnhandledError;
  });

  it('sends no second request when save is clicked again while the update runs, and keeps the focus', () => {
    editAndSave();
    saveButton().click();

    expect(updateValue).toHaveBeenCalledTimes(1);
    expect(saveButton().getAttribute('aria-disabled')).toBe('true');
    expect(saveButton().getAttribute('aria-busy')).toBe('true');
    expect(saveButton().disabled).toBe(false);
    expect(document.activeElement).toBe(saveButton());
  });

  it("leaves the editor open with the user's value when the update fails", fakeAsync(() => {
    editAndSave();

    response.error(new Error('503'));
    flush();
    fixture.detectChanges();

    expect(toggleOpenedValue).not.toHaveBeenCalled();
    expect(editor().group.controls.item.value).toBe(42);
    expect(saveButton().getAttribute('aria-disabled')).toBeNull();
    expect(unhandledError).toHaveBeenCalled();
  }));

  it('closes the editor once the update succeeds', () => {
    editAndSave();

    response.next({});
    response.complete();

    expect(toggleOpenedValue).toHaveBeenCalledWith(0);
  });
});
