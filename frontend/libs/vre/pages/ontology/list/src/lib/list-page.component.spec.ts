import { TestBed } from '@angular/core/testing';
import { MatDialog } from '@angular/material/dialog';
import { ActivatedRoute, convertToParamMap, Router } from '@angular/router';
import { ReadOntology, ResourcePropertyDefinitionWithAllLanguages } from '@dasch-swiss/dsp-js';
import { ListApiService } from '@dasch-swiss/vre/3rd-party-services/api';
import { RouteConstants } from '@dasch-swiss/vre/core/config';
import { ProjectPageService } from '@dasch-swiss/vre/pages/project/project';
import { LocalizationService } from '@dasch-swiss/vre/shared/app-helper-services';
import { NotificationService } from '@dasch-swiss/vre/ui/notification';
import { DialogService } from '@dasch-swiss/vre/ui/ui';
import { TranslateService } from '@ngx-translate/core';
import { firstValueFrom, Observable, of, skip, throwError } from 'rxjs';
import { ListItemService } from './list-item/list-item.service';
import { ListPageComponent } from './list-page.component';

const LIST = 'http://rdfh.ch/lists/0810/language';

/** A data model with one list property, taking its values from `listIri`. */
function ontologyWithListProperty(listIri: string): ReadOntology {
  const property = Object.assign(new ResourcePropertyDefinitionWithAllLanguages(), {
    id: 'http://api.test.dasch.swiss/ontology/0810/test/v2#language',
    guiAttributes: [`hlist=<${listIri}>`],
  });
  return Object.assign(new ReadOntology(), { properties: { [property.id]: property } });
}

describe('ListPageComponent', () => {
  function page(ontologies: Observable<ReadOntology[]>, canDelete: Observable<{ canDeleteList: boolean }>) {
    const listApi = { get: () => of({ list: { listinfo: { id: LIST } } }), canDelete: () => canDelete };
    const projectPage = { currentProject$: of({ shortcode: '0810' }), ontologies$: ontologies };
    const route = { paramMap: of(convertToParamMap({ [RouteConstants.listParameter]: 'language' })) };
    TestBed.configureTestingModule({
      providers: [
        { provide: TranslateService, useValue: { instant: (key: string) => key } },
        { provide: NotificationService, useValue: { openSnackBar: jest.fn() } },
      ],
    });
    return TestBed.runInInjectionContext(
      () =>
        new ListPageComponent(
          {} as DialogService,
          new ListItemService(),
          {} as LocalizationService,
          {} as MatDialog,
          projectPage as unknown as ProjectPageService,
          route as unknown as ActivatedRoute,
          {} as Router,
          {} as never,
          listApi as unknown as ListApiService
        )
    );
  }

  const answer = (component: ListPageComponent) => firstValueFrom(component.canDeleteList$.pipe(skip(1)));

  it('knows nothing until the data models and the API answered', async () => {
    const component = page(of([]), of({ canDeleteList: true }));
    expect(await firstValueFrom(component.canDeleteList$)).toBeUndefined();
  });

  it('lets a vocabulary nothing uses be deleted', async () => {
    expect(
      await answer(page(of([ontologyWithListProperty('http://rdfh.ch/lists/0810/other')]), of({ canDeleteList: true })))
    ).toBe(true);
  });

  it('keeps a vocabulary a property takes its values from', async () => {
    expect(await answer(page(of([ontologyWithListProperty(LIST)]), of({ canDeleteList: true })))).toBe(false);
  });

  it('keeps a vocabulary resources use', async () => {
    expect(await answer(page(of([]), of({ canDeleteList: false })))).toBe(false);
  });

  it('leaves the decision to the API when the check fails', async () => {
    expect(
      await answer(
        page(
          of([]),
          throwError(() => new Error('offline'))
        )
      )
    ).toBeUndefined();
  });
});
