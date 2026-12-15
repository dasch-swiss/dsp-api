import { HttpErrorResponse } from '@angular/common/http';
import { ErrorHandler } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { MatDialog } from '@angular/material/dialog';
import {
  ApiResponseError,
  Cardinality,
  Constants,
  IHasProperty,
  KnoraApiConfig,
  KnoraApiConnection,
  ReadOntology,
  ResourceClassDefinitionWithAllLanguages,
  ResourcePropertyDefinitionWithAllLanguages,
  UpdateOntology,
  UpdateResourceClassCardinality,
} from '@dasch-swiss/dsp-js';
import { ListApiService } from '@dasch-swiss/vre/3rd-party-services/api';
import { DspApiConnectionToken } from '@dasch-swiss/vre/core/config';
import { ProjectPageService } from '@dasch-swiss/vre/pages/project/project';
import { LocalizationService, OntologyService } from '@dasch-swiss/vre/shared/app-helper-services';
import { NotificationService } from '@dasch-swiss/vre/ui/notification';
import { DialogService } from '@dasch-swiss/vre/ui/ui';
import { TranslateService } from '@ngx-translate/core';
import { BehaviorSubject, firstValueFrom, NEVER, of, throwError } from 'rxjs';
import { DataModelEditorService } from './data-model-editor.service';

const ONTO = 'http://api.test.dasch.swiss/ontology/0810/test/v2';
const BOOK = `${ONTO}#Book`;
const TITLE = `${ONTO}#title`;
const AUTHOR = `${ONTO}#hasAuthor`;
const AUTHOR_VALUE = `${ONTO}#hasAuthorValue`;
const PAGES = `${ONTO}#pages`;
/** From the class's superclass in the data model. */
const NOTE = `${ONTO}#note`;
const LANGUAGE = `${ONTO}#language`;
const LANGUAGE_LIST = 'http://rdfh.ch/lists/0810/language';
/** Another ontology the project's classes use properties of. */
const SHARED = 'http://api.test.dasch.swiss/ontology/0810/shared/v2';
const ARTICLE = `${ONTO}#Article`;
const CITES = `${SHARED}#cites`;
const CITES_VALUE = `${SHARED}#citesValue`;

const has = (propertyIndex: string, guiOrder?: number, isInherited = false): IHasProperty => ({
  propertyIndex,
  cardinality: Cardinality._0_1,
  ...(guiOrder === undefined ? {} : { guiOrder }),
  isInherited,
});

/** A class as the API gives it: knora-api's properties and the superclass's inherited, a link with its link value. */
function ontology(): ReadOntology {
  const book = Object.assign(new ResourceClassDefinitionWithAllLanguages(), {
    id: BOOK,
    propertiesList: [
      has(`${Constants.KnoraApiV2}${Constants.HashDelimiter}arkUrl`, undefined, true),
      has(Constants.Label, undefined, true),
      has(NOTE, 1, true),
      has(TITLE, 1),
      has(AUTHOR, 2),
      has(AUTHOR_VALUE, 2),
      has(PAGES, 3),
    ],
  });
  // A link property of another ontology: neither it nor its link value is defined in this one.
  const article = Object.assign(new ResourceClassDefinitionWithAllLanguages(), {
    id: ARTICLE,
    propertiesList: [has(TITLE, 1), has(CITES, 2), has(CITES_VALUE, 2)],
  });
  return Object.assign(new ReadOntology(), {
    id: ONTO,
    lastModificationDate: '2026-12-01T10:00:00Z',
    classes: { [BOOK]: book, [ARTICLE]: article },
    properties: {
      [AUTHOR]: Object.assign(new ResourcePropertyDefinitionWithAllLanguages(), {
        id: AUTHOR,
        isLinkProperty: true,
      }),
      [AUTHOR_VALUE]: Object.assign(new ResourcePropertyDefinitionWithAllLanguages(), {
        id: AUTHOR_VALUE,
        isLinkValueProperty: true,
      }),
      [LANGUAGE]: Object.assign(new ResourcePropertyDefinitionWithAllLanguages(), {
        id: LANGUAGE,
        objectType: Constants.ListValue,
        guiElement: Constants.GuiList,
        guiAttributes: [`hlist=<${LANGUAGE_LIST}>`],
        labels: [],
        comments: [],
      }),
    },
  });
}

describe('DataModelEditorService', () => {
  let api: KnoraApiConnection;
  let httpPut: jest.SpyInstance;
  let openDialog: jest.Mock;
  let errorHandler: { handleError: jest.Mock };

  beforeEach(() => {
    errorHandler = { handleError: jest.fn() };
    api = new KnoraApiConnection(new KnoraApiConfig('http', 'localhost', 3333));
    // The client still builds the request; only sending it is stubbed.
    httpPut = jest.spyOn(api.v2.onto as any, 'httpPut').mockReturnValue(of({ response: {} }));
    openDialog = jest.fn(() => ({ backdropClick: () => NEVER, afterClosed: () => of(undefined) }));
    TestBed.configureTestingModule({
      providers: [
        DataModelEditorService,
        { provide: MatDialog, useValue: { open: openDialog } },
        { provide: ErrorHandler, useValue: errorHandler },
        { provide: DialogService, useValue: {} },
        { provide: TranslateService, useValue: { instant: (key: string) => key } },
        { provide: NotificationService, useValue: { openSnackBar: jest.fn() } },
        {
          provide: OntologyService,
          useValue: { getDefaultProperty: () => ({ objectType: Constants.ListValue, guiElement: Constants.GuiList }) },
        },
        {
          provide: LocalizationService,
          useValue: { currentLanguage: 'en', currentLanguage$: new BehaviorSubject('en') },
        },
        { provide: ListApiService, useValue: { listInProject: () => of({ lists: [] }) } },
        {
          provide: ProjectPageService,
          useValue: { currentProject$: of({ id: 'project' }), ontologies$: of([ontology()]) },
        },
        { provide: DspApiConnectionToken, useValue: api },
      ],
    });
  });

  it('sends the dragged order of the class’s own properties', async () => {
    const replaceGuiOrder = jest.spyOn(api.v2.onto, 'replaceGuiOrderOfCardinalities');
    const service = TestBed.inject(DataModelEditorService);

    // As a card lists them, inherited one first: Pages dragged above Title.
    await firstValueFrom(service.reorderProperties(BOOK, [NOTE, PAGES, TITLE, AUTHOR]));

    expect(httpPut).toHaveBeenCalledTimes(1);
    const sent = replaceGuiOrder.mock.calls[0][0] as UpdateOntology<UpdateResourceClassCardinality>;
    const order = new Map(sent.entity.cardinalities.map(({ propertyIndex, guiOrder }) => [propertyIndex, guiOrder!]));
    // Only the class's own; the API gives a link value its link's place.
    expect([...order.keys()].sort()).toEqual([AUTHOR, AUTHOR_VALUE, PAGES, TITLE].sort());
    expect(order.get(PAGES)).toBeLessThan(order.get(TITLE)!);
    expect(order.get(TITLE)).toBeLessThan(order.get(AUTHOR)!);
  });

  it('does not save an order of inherited properties only', async () => {
    const service = TestBed.inject(DataModelEditorService);

    const saved = await firstValueFrom(service.reorderProperties(BOOK, [NOTE]));

    expect(saved).toBe(false);
    expect(httpPut).not.toHaveBeenCalled();
  });

  it('changes a link property’s cardinality without sending its link value, which the API refuses here', async () => {
    const replaceCardinalities = jest
      .spyOn(api.v2.onto, 'replaceCardinalityOfResourceClass')
      .mockReturnValue(of(new ResourceClassDefinitionWithAllLanguages()));
    openDialog.mockReturnValue({ backdropClick: () => NEVER, afterClosed: () => of(true) });
    const service = TestBed.inject(DataModelEditorService);

    const saved = await firstValueFrom(service.setCardinality(BOOK, AUTHOR, Cardinality._0_n));

    expect(saved).toBe(true);
    const sent = replaceCardinalities.mock.calls[0][0] as UpdateOntology<UpdateResourceClassCardinality>;
    // The API gives the link value its link's new cardinality.
    expect(sent.entity.cardinalities.map(({ propertyIndex, cardinality }) => [propertyIndex, cardinality])).toEqual([
      [TITLE, Cardinality._0_1],
      [AUTHOR, Cardinality._0_n],
      [PAGES, Cardinality._0_1],
    ]);
  });

  it('saves a cardinality without a snackbar', async () => {
    jest
      .spyOn(api.v2.onto, 'replaceCardinalityOfResourceClass')
      .mockReturnValue(of(new ResourceClassDefinitionWithAllLanguages()));
    openDialog.mockReturnValue({ backdropClick: () => NEVER, afterClosed: () => of(true) });
    const service = TestBed.inject(DataModelEditorService);

    await firstValueFrom(service.setCardinality(BOOK, AUTHOR, Cardinality._0_n));

    expect(TestBed.inject(NotificationService).openSnackBar).not.toHaveBeenCalled();
  });

  it('leaves out the link value of a link property from another ontology, read from that ontology', async () => {
    const shared = Object.assign(new ReadOntology(), {
      id: SHARED,
      properties: {
        [CITES]: Object.assign(new ResourcePropertyDefinitionWithAllLanguages(), { id: CITES, isLinkProperty: true }),
        [CITES_VALUE]: Object.assign(new ResourcePropertyDefinitionWithAllLanguages(), {
          id: CITES_VALUE,
          isLinkValueProperty: true,
        }),
      },
    });
    const getOntology = jest.spyOn(api.v2.onto, 'getOntology').mockReturnValue(of(shared));
    const replaceCardinalities = jest
      .spyOn(api.v2.onto, 'replaceCardinalityOfResourceClass')
      .mockReturnValue(of(new ResourceClassDefinitionWithAllLanguages()));
    openDialog.mockReturnValue({ backdropClick: () => NEVER, afterClosed: () => of(true) });
    const service = TestBed.inject(DataModelEditorService);

    const saved = await firstValueFrom(service.setCardinality(ARTICLE, TITLE, Cardinality._0_n));

    expect(saved).toBe(true);
    expect(getOntology).toHaveBeenCalledWith(SHARED, true);
    const sent = replaceCardinalities.mock.calls[0][0] as UpdateOntology<UpdateResourceClassCardinality>;
    expect(sent.entity.cardinalities.map(({ propertyIndex, cardinality }) => [propertyIndex, cardinality])).toEqual([
      [TITLE, Cardinality._0_n],
      [CITES, Cardinality._0_1],
    ]);
  });

  it('names a property of another of the project’s data models by its label in the cardinality dialog', async () => {
    const shared = Object.assign(new ReadOntology(), {
      id: SHARED,
      properties: {
        [CITES]: Object.assign(new ResourcePropertyDefinitionWithAllLanguages(), {
          id: CITES,
          labels: [{ language: 'en', value: 'Cites' }],
          comments: [],
        }),
      },
    });
    TestBed.overrideProvider(ProjectPageService, {
      useValue: { currentProject$: of({ id: 'project' }), ontologies$: of([ontology(), shared]) },
    });
    const service = TestBed.inject(DataModelEditorService);

    await firstValueFrom(service.setCardinality(ARTICLE, CITES, Cardinality._0_n));

    expect(openDialog.mock.calls[0][1].data.propertyLabel).toBe('Cites');
  });

  it('hands a refused cardinality change to the error handler, which shows the API’s reason', async () => {
    const refusal = Object.create(ApiResponseError.prototype) as ApiResponseError;
    jest.spyOn(api.v2.onto, 'replaceCardinalityOfResourceClass').mockReturnValue(throwError(() => refusal));
    openDialog.mockReturnValue({ backdropClick: () => NEVER, afterClosed: () => of(true) });
    const service = TestBed.inject(DataModelEditorService);

    const saved = await firstValueFrom(service.setCardinality(BOOK, TITLE, Cardinality._0_n));

    expect(saved).toBe(false);
    expect(errorHandler.handleError).toHaveBeenCalledWith(refusal);
  });

  it('opens the edit dialog of a list property with the list it uses selected', async () => {
    const service = TestBed.inject(DataModelEditorService);

    await firstValueFrom(service.editProperty(LANGUAGE));

    // The list select's options carry bare list IRIs, not the stored `hlist=<iri>`.
    expect(openDialog.mock.calls[0][1].data.guiAttribute).toBe(LANGUAGE_LIST);
  });

  it('names the value, not its IRI, when the API refuses to delete it because it is in use', async () => {
    const iri = 'http://rdfh.ch/lists/0810/pCY4BDJgSuuFcsGMWRe4HA';
    const refusal = new HttpErrorResponse({
      status: 400,
      error: { message: `Node ${iri} cannot be deleted, because it is in use.` },
    });
    TestBed.overrideProvider(DialogService, { useValue: { afterConfirmation: () => of(true) } });
    TestBed.overrideProvider(ListApiService, { useValue: { deleteListNode: () => throwError(() => refusal) } });
    const notification = TestBed.inject(NotificationService);
    const instant = jest.spyOn(TestBed.inject(TranslateService), 'instant');
    const service = TestBed.inject(DataModelEditorService);

    const deleted = await firstValueFrom(service.deleteVocabularyValue({ id: iri, labels: [{ value: 'C' }] }));

    expect(deleted).toBe(false);
    expect(notification.openSnackBar).toHaveBeenCalledWith('pages.dataModels.cannotDeleteInUse', 'error');
    expect(instant).toHaveBeenCalledWith('pages.dataModels.cannotDeleteInUse', { value: 'C' });
  });
});
