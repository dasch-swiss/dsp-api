import { TestBed } from '@angular/core/testing';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { provideRouter } from '@angular/router';
import { CanDoResponse, Cardinality, ReadOntology, ResourceClassDefinitionWithAllLanguages } from '@dasch-swiss/dsp-js';
import { DspApiConnectionToken } from '@dasch-swiss/vre/core/config';
import { ProjectPageService } from '@dasch-swiss/vre/pages/project/project';
import { LocalizationService } from '@dasch-swiss/vre/shared/app-helper-services';
import { createMockLocalizationService } from '@dasch-swiss/vre/shared/app-helper-services/testing';
import { provideTranslateService, TranslateService } from '@ngx-translate/core';
import { Observable, of, Subject } from 'rxjs';
import { CardinalityChangeData, CardinalityChangeDialogComponent } from './cardinality-change-dialog.component';

const ONTO = 'http://api.test.dasch.swiss/ontology/0862/gotthelf/v2';
const DOCUMENT = `${ONTO}#CommentaryDocument`;
const LETTER = `${ONTO}#CommentaryLetter`;
const SHARED = 'http://api.test.dasch.swiss/ontology/shared/0000/common/v2';
const THING = `${SHARED}#Thing`;

const data: CardinalityChangeData = {
  classIri: `${ONTO}#Commentary`,
  propertyIri: `${ONTO}#hasNote`,
  classLabel: 'Commentary',
  propertyLabel: 'Note',
  isBoolean: false,
  currentCardinality: Cardinality._0_1,
  targetCardinality: Cardinality._0_n,
};

type CheckFailure = NonNullable<CanDoResponse['cannotDoContext']>['canSetCardinalityCheckFailure'][number];

const failure = (superClasses: string[]) =>
  ({ canSetCardinalityOntologySuperClassCheckFailed: superClasses.map(id => ({ id })) }) as CheckFailure;

const subclassFailure = (subclasses: string[]) =>
  ({ canSetCardinalityOntologySubclassCheckFailed: subclasses.map(id => ({ id })) }) as CheckFailure;

/** A check of another kind, here of the class's own resources. */
const otherFailure = { canSetCardinalityPersistenceCheckFailed: [{ id: `${ONTO}#Commentary` }] } as CheckFailure;

const refusal = (...failures: CheckFailure[]) =>
  Object.assign(new CanDoResponse(), {
    canDo: false,
    cannotDoReason: 'The new cardinality is not included in the cardinality of a super-class.',
    cannotDoContext: { canSetCardinalityCheckFailure: failures },
  });

const gotthelf = Object.assign(new ReadOntology(), {
  id: ONTO,
  label: 'gotthelf-ontology',
  classes: {
    [DOCUMENT]: Object.assign(new ResourceClassDefinitionWithAllLanguages(), {
      id: DOCUMENT,
      label: 'Commentary Document',
      labels: [
        { language: 'en', value: 'Commentary Document' },
        { language: 'de', value: 'Kommentardokument' },
      ],
    }),
    [LETTER]: Object.assign(new ResourceClassDefinitionWithAllLanguages(), {
      id: LETTER,
      label: 'Commentary Letter',
      labels: [{ language: 'en', value: 'Commentary Letter' }],
    }),
  },
});

const readOntology = (iri: string): Observable<ReadOntology> => (iri === ONTO ? of(gotthelf) : of(new ReadOntology()));

function setup(response: CanDoResponse, language: 'en' | 'de' = 'en', getOntology = jest.fn(readOntology)) {
  TestBed.configureTestingModule({
    imports: [CardinalityChangeDialogComponent],
    providers: [
      provideRouter([]),
      provideTranslateService(),
      { provide: MAT_DIALOG_DATA, useValue: data },
      { provide: MatDialogRef, useValue: { close: jest.fn() } },
      { provide: LocalizationService, useValue: createMockLocalizationService(language).service },
      {
        provide: DspApiConnectionToken,
        useValue: {
          v2: { onto: { canReplaceCardinalityOfResourceClassWith: () => of(response), getOntology } },
        },
      },
      {
        provide: ProjectPageService,
        useValue: { currentProject$: of({ id: 'http://rdfh.ch/projects/abc-uuid', shortcode: '0862' }) },
      },
    ],
  });
  const translate = TestBed.inject(TranslateService);
  translate.setTranslation(language, {
    pages: { ontology: { cardinalityDialog: { classOf: '{{className}} of the data model' } } },
  });
  translate.use(language);
  const fixture = TestBed.createComponent(CardinalityChangeDialogComponent);
  fixture.detectChanges();
  return fixture;
}

describe('CardinalityChangeDialogComponent', () => {
  it('names a super-class in the way by its label in the app language, and links its data model', () => {
    const fixture = setup(refusal(failure([DOCUMENT])), 'de');

    expect(fixture.componentInstance.classesInTheWay()).toEqual([
      {
        kind: 'superClass',
        classes: [
          expect.objectContaining({
            iri: DOCUMENT,
            ontologyLabel: 'gotthelf-ontology',
            link: {
              path: ['/', 'project', 'abc-uuid', 'data-models', 'classes'],
              queryParams: { ontology: 'gotthelf' },
            },
          }),
        ],
      },
    ]);
    const list = fixture.nativeElement.querySelector('[data-kind="superClass"]') as HTMLElement;
    expect(list.textContent).toContain('Kommentardokument');
    expect(list.querySelector('a')?.textContent?.trim()).toBe('gotthelf-ontology');
    expect(fixture.nativeElement.textContent).not.toContain(DOCUMENT);
  });

  it('names a super-class of another project by its name, without a link', () => {
    const fixture = setup(refusal(failure([THING])));

    expect(fixture.componentInstance.classesInTheWay()).toEqual([
      {
        kind: 'superClass',
        classes: [expect.objectContaining({ iri: THING, name: 'Thing', ontologyLabel: 'common', link: undefined })],
      },
    ]);
  });

  it('names super-classes and subclasses in the way apart', () => {
    const fixture = setup(refusal(failure([DOCUMENT]), subclassFailure([LETTER])));

    expect(fixture.componentInstance.classesInTheWay()).toEqual([
      { kind: 'superClass', classes: [expect.objectContaining({ iri: DOCUMENT })] },
      { kind: 'subclass', classes: [expect.objectContaining({ iri: LETTER })] },
    ]);
    const subclasses = fixture.nativeElement.querySelector('[data-kind="subclass"]') as HTMLElement;
    expect(subclasses.textContent).toContain('Commentary Letter');
    expect(subclasses.querySelector('a')?.textContent?.trim()).toBe('gotthelf-ontology');
  });

  it('shows the refusal only once the classes are named', () => {
    const read = new Subject<ReadOntology>();
    const fixture = setup(
      refusal(failure([DOCUMENT])),
      'en',
      jest.fn(() => read)
    );

    expect(fixture.componentInstance.canDo()).toBeUndefined();

    read.next(gotthelf);
    read.complete();
    fixture.detectChanges();

    expect(fixture.componentInstance.canDo()).toBe(false);
    expect(fixture.componentInstance.classesInTheWay()).toHaveLength(1);
  });

  it('stays open where the data model link opens in another tab, and closes on a plain click', () => {
    const fixture = setup(refusal(failure([DOCUMENT])));
    const close = TestBed.inject(MatDialogRef).close as jest.Mock;

    fixture.componentInstance.closeOnPlainClick(new MouseEvent('click', { button: 0, metaKey: true }));
    fixture.componentInstance.closeOnPlainClick(new MouseEvent('click', { button: 1 }));
    expect(close).not.toHaveBeenCalled();

    fixture.componentInstance.closeOnPlainClick(new MouseEvent('click', { button: 0 }));
    expect(close).toHaveBeenCalledWith(false);
  });

  it("keeps the API's reason where other checks failed too", () => {
    const fixture = setup(refusal(failure([DOCUMENT]), otherFailure));

    expect(fixture.componentInstance.classesInTheWay()).toEqual([]);
    expect(fixture.componentInstance.reason().detail).toContain('super-class');
  });
});
