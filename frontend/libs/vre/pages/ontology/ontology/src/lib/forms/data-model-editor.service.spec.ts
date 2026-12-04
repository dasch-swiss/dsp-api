import { TestBed } from '@angular/core/testing';
import { MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import {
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
import { BehaviorSubject, firstValueFrom, NEVER, of } from 'rxjs';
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
  return Object.assign(new ReadOntology(), {
    id: ONTO,
    lastModificationDate: '2026-12-01T10:00:00Z',
    classes: { [BOOK]: book },
    properties: {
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

  beforeEach(() => {
    api = new KnoraApiConnection(new KnoraApiConfig('http', 'localhost', 3333));
    // The client still builds the request; only sending it is stubbed.
    httpPut = jest.spyOn(api.v2.onto as any, 'httpPut').mockReturnValue(of({ response: {} }));
    openDialog = jest.fn(() => ({ backdropClick: () => NEVER, afterClosed: () => of(undefined) }));
    TestBed.configureTestingModule({
      providers: [
        DataModelEditorService,
        { provide: MatDialog, useValue: { open: openDialog } },
        { provide: MatSnackBar, useValue: {} },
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

  it('opens the edit dialog of a list property with the list it uses selected', async () => {
    const service = TestBed.inject(DataModelEditorService);

    await firstValueFrom(service.editProperty(LANGUAGE));

    // The list select's options carry bare list IRIs, not the stored `hlist=<iri>`.
    expect(openDialog.mock.calls[0][1].data.guiAttribute).toBe(LANGUAGE_LIST);
  });
});
