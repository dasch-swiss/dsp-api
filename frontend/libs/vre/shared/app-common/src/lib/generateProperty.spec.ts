import { Constants, ReadResource, ResourceClassDefinitionWithPropertyDefinition } from '@dasch-swiss/dsp-js';
import { ApiConstants } from '@dasch-swiss/vre/core/config';
import { GenerateProperty } from './generateProperty';
import { PropertyInfoValues } from './property-info-values.interface';

const KNORA = ApiConstants.apiKnoraOntologyUrl;
const TITLE = 'http://0.0.0.0:3333/ontology/0001/anything/v2#hasTitle';
const OWN_DESCRIPTION = 'http://0.0.0.0:3333/ontology/0001/anything/v2#hasOwnDescription';

const entry = (id: string, guiOrder: number | undefined, subPropertyOf: string[] = []) => ({
  propertyIndex: id,
  guiOrder,
  propertyDefinition: {
    id,
    subPropertyOf,
    isLinkProperty: false,
    objectType: Constants.TextValue,
  },
});

const makeResource = (type: string, entries: ReturnType<typeof entry>[]) =>
  ({
    type,
    entityInfo: { classes: { [type]: { getResourcePropertiesList: () => entries } } },
    getValues: () => [],
    getValuesAs: () => [],
  }) as unknown as ReadResource;

const props = (...subPropertyOf: string[][]) =>
  subPropertyOf.map(sub => ({ propDef: { subPropertyOf: sub } }) as unknown as PropertyInfoValues);

describe('GenerateProperty', () => {
  describe('commonProperty', () => {
    it('keeps the description and puts it first, keeping the order of the others', () => {
      const resource = makeResource(`${KNORA}#Thing`, [
        entry(TITLE, 1),
        entry('http://example.org#hasA', 2),
        entry(Constants.HasDescription, undefined),
      ]);

      const ids = GenerateProperty.commonProperty(resource).map(p => p.propDef.id);

      expect(ids).toEqual([Constants.HasDescription, TITLE, 'http://example.org#hasA']);
    });

    it('still drops file value properties', () => {
      const resource = makeResource(`${KNORA}#Thing`, [
        entry(TITLE, 1),
        entry(`${KNORA}#hasStillImageFileValue`, 2, [`${KNORA}#hasFileValue`]),
      ]);

      expect(GenerateProperty.commonProperty(resource).map(p => p.propDef.id)).toEqual([TITLE]);
    });
  });

  describe('classProperty', () => {
    it('excludes the description', () => {
      const entries = [entry(TITLE, 1), entry(Constants.HasDescription, 2)];
      const resClass = {
        id: 'http://example.org#Thing',
        getResourcePropertiesList: () => entries,
      } as unknown as ResourceClassDefinitionWithPropertyDefinition;

      expect(GenerateProperty.classProperty(resClass).map(p => p.propDef.id)).toEqual([TITLE]);
    });
  });

  describe('offersDescription', () => {
    const thing = `${KNORA}#Thing`;

    it.each(['AudioSegment', 'VideoSegment'])('is always true for %s', segment => {
      const type = `${KNORA}#${segment}`;
      expect(GenerateProperty.offersDescription([], type, false)).toBe(true);
      expect(GenerateProperty.offersDescription(props([Constants.HasDescription]), type, true)).toBe(true);
    });

    it('is true when switched on and the class has no description subproperty', () => {
      expect(GenerateProperty.offersDescription(props([]), thing, true)).toBe(true);
    });

    it('is false when switched off', () => {
      expect(GenerateProperty.offersDescription(props([]), thing, false)).toBe(false);
    });

    it('is false when switched on but the class has its own description subproperty', () => {
      expect(GenerateProperty.offersDescription(props([], [Constants.HasDescription]), thing, true)).toBe(false);
    });

    it('does not count a property that is not a direct subproperty', () => {
      expect(GenerateProperty.offersDescription(props([OWN_DESCRIPTION]), thing, true)).toBe(true);
    });
  });

  describe('withDescriptionRule', () => {
    const thing = `${KNORA}#Thing`;
    const row = (id: string, values: unknown[]) =>
      ({ propDef: { id, subPropertyOf: [] }, values }) as unknown as PropertyInfoValues;
    const ids = (enabled: boolean, descriptionValues: unknown[]) =>
      GenerateProperty.withDescriptionRule(
        [row(Constants.HasDescription, descriptionValues), row(TITLE, ['t'])],
        thing,
        enabled
      ).map(p => p.propDef.id);

    it.each([true, false])('keeps a description with values when switched on = %s', enabled => {
      expect(ids(enabled, ['text'])).toEqual([Constants.HasDescription, TITLE]);
    });

    it('drops an empty description when switched off', () => {
      expect(ids(false, [])).toEqual([TITLE]);
    });

    it('keeps an empty description when switched on', () => {
      expect(ids(true, [])).toEqual([Constants.HasDescription, TITLE]);
    });
  });

  describe('isSegment', () => {
    it.each(['AudioSegment', 'VideoSegment'])('is true for %s', segment => {
      expect(GenerateProperty.isSegment(`${KNORA}#${segment}`)).toBe(true);
    });

    it('is false for any other class', () => {
      expect(GenerateProperty.isSegment(`${KNORA}#Region`)).toBe(false);
      expect(GenerateProperty.isSegment('http://example.org#AudioSegment')).toBe(false);
    });
  });

  describe('hasOwnDescriptionSubproperty', () => {
    it('is true when a property is a direct subproperty of the description', () => {
      expect(GenerateProperty.hasOwnDescriptionSubproperty([[], [Constants.HasDescription]])).toBe(true);
    });

    it('is false without one, and for no properties', () => {
      expect(GenerateProperty.hasOwnDescriptionSubproperty([[OWN_DESCRIPTION], []])).toBe(false);
      expect(GenerateProperty.hasOwnDescriptionSubproperty([])).toBe(false);
    });
  });

  describe('isSingleDescription', () => {
    it('is true for the description of an ordinary resource', () => {
      expect(GenerateProperty.isSingleDescription(Constants.HasDescription, `${KNORA}#Thing`)).toBe(true);
    });

    it('is false on a segment', () => {
      expect(GenerateProperty.isSingleDescription(Constants.HasDescription, `${KNORA}#AudioSegment`)).toBe(false);
    });

    it('is false for another property', () => {
      expect(GenerateProperty.isSingleDescription(TITLE, `${KNORA}#Thing`)).toBe(false);
    });
  });

  describe('creatableProperties', () => {
    const thing = `${KNORA}#Thing`;
    const row = (id: string, subPropertyOf: string[] = []) =>
      ({ propDef: { id, subPropertyOf }, guiDef: { propertyIndex: id } }) as unknown as PropertyInfoValues;
    const ids = (enabled: boolean, type = thing, extra: PropertyInfoValues[] = []) =>
      GenerateProperty.creatableProperties(
        [row(TITLE), row(Constants.HasDescription), row(`${KNORA}#hasPermissions`), ...extra],
        type,
        enabled
      ).map(p => p.propDef.id);

    it('puts the description first and drops the other knora-api properties when switched on', () => {
      expect(ids(true)).toEqual([Constants.HasDescription, TITLE]);
    });

    it('drops the description when switched off', () => {
      expect(ids(false)).toEqual([TITLE]);
    });

    it('keeps the description on a segment whatever the setting', () => {
      expect(ids(false, `${KNORA}#VideoSegment`)).toEqual([Constants.HasDescription, TITLE]);
    });

    it('drops the description when the class has its own subproperty', () => {
      expect(ids(true, thing, [row(OWN_DESCRIPTION, [Constants.HasDescription])])).toEqual([TITLE, OWN_DESCRIPTION]);
    });
  });
});
