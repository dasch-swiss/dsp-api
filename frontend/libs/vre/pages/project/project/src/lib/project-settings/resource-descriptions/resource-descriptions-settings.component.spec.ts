import { ErrorHandler } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NoopAnimationsModule } from '@angular/platform-browser/animations';
import { ReadProject } from '@dasch-swiss/dsp-js';
import { AdminAPIApiService } from '@dasch-swiss/vre/3rd-party-services/open-api';
import { provideTranslateService } from '@ngx-translate/core';
import { NEVER, Observable, of, Subject, throwError } from 'rxjs';
import { ProjectPageService } from '../../project-page.service';
import { ResourceDescriptionsSettingsComponent } from './resource-descriptions-settings.component';

describe('ResourceDescriptionsSettingsComponent', () => {
  const projectIri = 'http://rdfh.ch/projects/0001';

  let fixture: ComponentFixture<ResourceDescriptionsSettingsComponent>;
  let adminApi: jest.Mocked<Pick<AdminAPIApiService, 'putAdminProjectsIriProjectiriResourceDescriptions'>>;
  let projectPage: { currentProject$: Observable<ReadProject>; reloadProject: jest.Mock };
  let handleError: jest.Mock;

  const toggle = () => fixture.nativeElement.querySelector('button[role="switch"]') as HTMLButtonElement | null;

  const load = (enabled: boolean | undefined) => {
    projectPage.currentProject$ = of({ id: projectIri, resourceDescriptionsEnabled: enabled } as ReadProject);
    fixture.detectChanges();
  };

  beforeEach(async () => {
    adminApi = { putAdminProjectsIriProjectiriResourceDescriptions: jest.fn() };
    projectPage = { currentProject$: NEVER, reloadProject: jest.fn() };
    handleError = jest.fn();

    await TestBed.configureTestingModule({
      imports: [ResourceDescriptionsSettingsComponent, NoopAnimationsModule],
      providers: [
        provideTranslateService(),
        { provide: AdminAPIApiService, useValue: adminApi },
        { provide: ErrorHandler, useValue: { handleError } },
        { provide: ProjectPageService, useValue: projectPage },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(ResourceDescriptionsSettingsComponent);
  });

  it('shows the toggle on when the project has descriptions enabled', () => {
    load(true);

    expect(toggle()?.getAttribute('aria-checked')).toBe('true');
    expect(toggle()?.disabled).toBe(false);
  });

  it('shows the toggle off when the project has descriptions disabled', () => {
    load(false);

    expect(toggle()?.getAttribute('aria-checked')).toBe('false');
  });

  it('shows the toggle off when the project does not state the setting', () => {
    load(undefined);

    expect(toggle()?.getAttribute('aria-checked')).toBe('false');
  });

  it('shows an error and no toggle when the project cannot be read', () => {
    projectPage.currentProject$ = throwError(() => new Error('boom'));
    fixture.detectChanges();

    expect(toggle()).toBeNull();
    expect(fixture.nativeElement.querySelector('[data-cy="resource-descriptions-load-error"]')).not.toBeNull();
  });

  it('saves the new value as soon as the toggle is switched', () => {
    load(false);
    adminApi.putAdminProjectsIriProjectiriResourceDescriptions.mockReturnValue(of({} as never));

    toggle()!.click();
    fixture.detectChanges();

    expect(adminApi.putAdminProjectsIriProjectiriResourceDescriptions).toHaveBeenCalledWith(projectIri, {
      enabled: true,
    });
    expect(toggle()?.getAttribute('aria-checked')).toBe('true');
  });

  it('reloads the project after a successful save, and not after a failed one', () => {
    load(false);
    adminApi.putAdminProjectsIriProjectiriResourceDescriptions.mockReturnValueOnce(throwError(() => new Error('boom')));
    toggle()!.click();
    fixture.detectChanges();
    expect(projectPage.reloadProject).not.toHaveBeenCalled();

    adminApi.putAdminProjectsIriProjectiriResourceDescriptions.mockReturnValue(of({} as never));
    toggle()!.click();
    fixture.detectChanges();

    expect(projectPage.reloadProject).toHaveBeenCalledTimes(1);
  });

  it('shows the value the reloaded project carries', () => {
    const project$ = new Subject<ReadProject>();
    projectPage.currentProject$ = project$;
    fixture.detectChanges();
    project$.next({ id: projectIri, resourceDescriptionsEnabled: false } as ReadProject);
    fixture.detectChanges();

    project$.next({ id: projectIri, resourceDescriptionsEnabled: true } as ReadProject);
    fixture.detectChanges();

    expect(toggle()?.getAttribute('aria-checked')).toBe('true');
  });

  it('keeps the toggle focusable but inert while saving', () => {
    load(false);
    adminApi.putAdminProjectsIriProjectiriResourceDescriptions.mockReturnValue(NEVER);

    toggle()!.click();
    fixture.detectChanges();

    expect(toggle()?.disabled).toBe(false);
    expect(toggle()?.getAttribute('aria-disabled')).toBe('true');

    toggle()!.click();
    fixture.detectChanges();

    expect(adminApi.putAdminProjectsIriProjectiriResourceDescriptions).toHaveBeenCalledTimes(1);
  });

  it('reverts the toggle and reports the error when saving fails', () => {
    load(false);
    const error = new Error('boom');
    adminApi.putAdminProjectsIriProjectiriResourceDescriptions.mockReturnValue(throwError(() => error));

    toggle()!.click();
    fixture.detectChanges();

    expect(toggle()?.getAttribute('aria-checked')).toBe('false');
    expect(toggle()?.disabled).toBe(false);
    expect(handleError).toHaveBeenCalledWith(error);
  });
});
