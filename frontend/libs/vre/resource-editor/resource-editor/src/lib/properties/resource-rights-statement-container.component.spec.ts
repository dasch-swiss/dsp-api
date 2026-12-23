import { HttpErrorResponse } from '@angular/common/http';
import { ErrorHandler } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ResourceLegalV2ApiService } from '@dasch-swiss/vre/3rd-party-services/api';
import { UserService } from '@dasch-swiss/vre/core/session';
import { DspResource } from '@dasch-swiss/vre/shared/app-common';
import { ProjectDataRightsService } from '@dasch-swiss/vre/shared/app-helper-services';
import { NotificationService } from '@dasch-swiss/vre/ui/notification';
import { TranslateService } from '@ngx-translate/core';
import { throwError } from 'rxjs';
import { ResourceFetcherService } from '../representation/resource-fetcher.service';
import { ResourceRightsStatementContainerComponent } from './resource-rights-statement-container.component';

describe('ResourceRightsStatementContainerComponent', () => {
  const handleError = jest.fn();
  const openSnackBar = jest.fn();
  const updateResourceAuthorship = jest.fn();
  const resource = { res: { id: 'http://rdfh.ch/0001/resource-1', type: 'anything:Thing' } } as DspResource;
  let component: ResourceRightsStatementContainerComponent;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [ResourceRightsStatementContainerComponent],
      providers: [
        { provide: ResourceLegalV2ApiService, useValue: { updateResourceAuthorship } },
        { provide: NotificationService, useValue: { openSnackBar } },
        { provide: TranslateService, useValue: { instant: (key: string) => key } },
        { provide: ErrorHandler, useValue: { handleError } },
        { provide: ProjectDataRightsService, useValue: {} },
        { provide: ResourceFetcherService, useValue: {} },
        { provide: UserService, useValue: {} },
      ],
    });
    component = TestBed.createComponent(ResourceRightsStatementContainerComponent).componentInstance;
    component.resource = resource;
  });

  afterEach(() => jest.clearAllMocks());

  it('leaves the message to the ErrorHandler when the outcome of a save is unknown', () => {
    const error = new HttpErrorResponse({
      status: 504,
      error: { errors: [{ code: 'write_outcome_unknown', message: 'Check before repeating it.' }] },
    });
    updateResourceAuthorship.mockReturnValue(throwError(() => error));

    component.onSaveAuthorship(['Alice']);

    expect(handleError).toHaveBeenCalledWith(error);
    expect(openSnackBar).not.toHaveBeenCalled();
  });

  it('shows its own message for any other error', () => {
    updateResourceAuthorship.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 500 })));

    component.onSaveAuthorship(['Alice']);

    expect(openSnackBar).toHaveBeenCalledWith('legal.dataSide.settings.saveError');
    expect(handleError).not.toHaveBeenCalled();
  });
});
