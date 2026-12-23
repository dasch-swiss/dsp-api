import {
  Cardinality,
  Constants,
  IHasPropertyWithPropertyDefinition,
  ReadResource,
  ReadTextValueAsString,
  ResourceClassAndPropertyDefinitions,
  ResourceClassDefinitionWithPropertyDefinition,
  ResourcePropertyDefinition,
  StringLiteralV2,
  SystemPropertyDefinition,
} from '@dasch-swiss/dsp-js';
import { NEVER, of } from 'rxjs';

export const DEFAULT_HAS_PERMISSIONS =
  'CR knora-base:ProjectAdmin|M knora-base:ProjectMember|V knora-base:KnownUser|RV knora-base:UnknownUser';

const STUB_RESOURCE = {
  res: { attachedToUser: 'http://rdfh.ch/users/test-user' },
} as any;

export const resourceFetcherServiceStub = (shortcode = '0001') => ({
  resource$: of(STUB_RESOURCE),
  userCanEdit$: of(false),
  userCanDelete$: of(false),
  projectShortcode$: of(shortcode),
  descriptionsEnabled$: of(false),
  attachedUser$: of(null),
  scrollToTop$: NEVER,
  incomingResourceGone$: NEVER,
  scrollToTop: () => {},
  reload: () => {},
});

export const makeTextPropDef = (id: string, label: string): ResourcePropertyDefinition => {
  const def = new ResourcePropertyDefinition();
  def.id = id;
  def.label = label;
  def.objectType = Constants.TextValue;
  def.subPropertyOf = [];
  def.isLinkProperty = false;
  def.isEditable = true;
  return def;
};

export const makePropEntry = (
  propDef: ResourcePropertyDefinition,
  guiOrder: number
): IHasPropertyWithPropertyDefinition => ({
  propertyIndex: propDef.id,
  cardinality: 1 as any,
  guiOrder,
  isInherited: false,
  propertyDefinition: propDef,
});

export const makeTextValue = (id: string, text: string, userHasPermission = 'RV'): ReadTextValueAsString => {
  const v = new ReadTextValueAsString();
  v.id = id;
  v.text = text;
  v.type = Constants.TextValue;
  v.userHasPermission = userHasPermission;
  v.valueCreationDate = '2024-03-15T10:30:00Z';
  return v;
};

/**
 * `classLabels` mirrors what the ontology cache really holds: it fetches with
 * `allLanguages=true`, so a class carries one `rdfs:label` per language the project
 * authored. Components display it through `appStringifyStringLiteral`, which reads the
 * array — not the single-language `label`. It defaults to an English literal built from
 * `classLabel` so existing fixtures keep rendering; pass it explicitly to exercise a
 * project ontology authored in another language, or `[]` for a class with no label at all.
 */
export const makeEntityInfo = (
  resourceType: string,
  propEntries: IHasPropertyWithPropertyDefinition[] = [],
  classLabel = 'Thing',
  classLabels: StringLiteralV2[] = [{ language: 'en', value: classLabel } as StringLiteralV2]
): ResourceClassAndPropertyDefinitions => {
  const classStub = {
    label: classLabel,
    labels: classLabels,
    getResourcePropertiesList: () => propEntries,
    propertiesList: propEntries,
  } as unknown as ResourceClassDefinitionWithPropertyDefinition;
  return new ResourceClassAndPropertyDefinitions({ [resourceType]: classStub }, {});
};

/**
 * Cardinality entry for a file-value property, e.g. `Constants.HasMovingImageFileValue`.
 *
 * Real representation classes always declare one of these, whether or not the file value itself
 * is readable, which is what lets `getResourceType()` classify a withheld representation.
 */
export const makeFilePropEntry = (filePropertyIri: string): IHasPropertyWithPropertyDefinition => {
  const def = new SystemPropertyDefinition();
  def.id = filePropertyIri;
  def.subPropertyOf = [];
  return {
    propertyIndex: filePropertyIri,
    cardinality: Cardinality._0_1,
    guiOrder: 0,
    isInherited: false,
    propertyDefinition: def,
  };
};

/**
 * Turns a resource fixture into the withheld-file-value case (DEV-7072): the file value is
 * removed from `properties`, as dsp-api omits values the user may not read, while the class
 * keeps declaring the file-value cardinality. `userHasPermission` stays `V` — the resource
 * itself is still viewable, only its file value is not.
 */
export const withheldFileValue = (res: ReadResource, filePropertyIri: string): ReadResource => {
  const existingProps = res.entityInfo?.classes?.[res.type]?.propertiesList ?? [];
  res.userHasPermission = 'V';
  delete res.properties[filePropertyIri];
  res.entityInfo = makeEntityInfo(res.type, [...existingProps, makeFilePropEntry(filePropertyIri)], res.label);
  return res;
};

const makeDescriptionProperty = (userHasPermission = 'RV') => {
  const descPropId = 'http://0.0.0.0:3333/ontology/0001/example/v2#hasDescription';
  const def = makeTextPropDef(descPropId, 'Description');
  const entry = makePropEntry(def, 0);
  const value = makeTextValue(
    'http://rdfh.ch/value/desc-1',
    'A sample resource for Storybook previews.',
    userHasPermission
  );
  return { id: descPropId, def, entry, value };
};

export const addDescriptionToResource = (res: ReadResource, userHasPermission = 'RV'): ReadResource => {
  const { id, entry, value } = makeDescriptionProperty(userHasPermission);
  res.entityInfo = makeEntityInfo(res.type, [entry], res.label);
  res.properties = { ...res.properties, [id]: [value] };
  return res;
};

export const dspApiConnectionStub = {
  v2: {
    search: {
      doSearchIncomingLinks: () => of({ resources: [], mayHaveMoreResults: false }),
      doExtendedSearch: () => NEVER,
      doSearchIncomingRegions: () => of({ resources: [], mayHaveMoreResults: false }),
    },
  },
};
