import {
  Constants,
  ReadLinkValue,
  ReadResource,
  ReadStillImageFileValue,
  ResourceClassDefinitionWithPropertyDefinition,
  ResourcePropertyDefinitionWithAllLanguages,
} from '@dasch-swiss/dsp-js';
import { ApiConstants } from '@dasch-swiss/vre/core/config';
import { PropertyInfoValues } from './property-info-values.interface';

/**
 * Contains every changes needed for displaying properties without bug.
 * It mainly removes unwanted property
 */
export class GenerateProperty {
  /** Lists the built-in description first, with or without values; `withDescriptionRule` decides whether it shows. */
  public static commonProperty(resource: ReadResource) {
    return this._descriptionFirst(this._commonFilter(this._initProps(resource)).map(this._displayExistingLinkedValues));
  }

  /** Audio and video segments always offer the built-in description. */
  public static isSegment(resourceType: string): boolean {
    return (
      resourceType === `${ApiConstants.apiKnoraOntologyUrl}#AudioSegment` ||
      resourceType === `${ApiConstants.apiKnoraOntologyUrl}#VideoSegment`
    );
  }

  /** Whether a class has a direct subproperty of `hasDescription`; takes each property's `subPropertyOf`. */
  public static hasOwnDescriptionSubproperty(subPropertyOfLists: readonly (readonly string[])[]): boolean {
    return subPropertyOfLists.some(subPropertyOf => subPropertyOf.includes(Constants.HasDescription));
  }

  /** A resource holds one description, which a segment does not: segments keep their cardinality. */
  public static isSingleDescription(propertyIri: string, resourceType: string): boolean {
    return propertyIri === Constants.HasDescription && !this.isSegment(resourceType);
  }

  /**
   * Whether the editor offers an empty built-in description row: always on segments, otherwise only when the
   * project switched descriptions on and the class has no direct subproperty of `hasDescription` of its own.
   */
  public static offersDescription(props: PropertyInfoValues[], resourceType: string, enabled: boolean): boolean {
    if (this.isSegment(resourceType)) {
      return true;
    }
    return enabled && !this.hasOwnDescriptionSubproperty(props.map(prop => prop.propDef.subPropertyOf));
  }

  /**
   * The properties the create form lists: the class's own, without those of knora-api, except the built-in
   * description, which leads them when `offersDescription` holds.
   */
  public static creatableProperties(
    classProps: PropertyInfoValues[],
    resourceClassIri: string,
    enabled: boolean
  ): PropertyInfoValues[] {
    const description = this.offersDescription(classProps, resourceClassIri, enabled)
      ? classProps.filter(prop => prop.propDef.id === Constants.HasDescription)
      : [];
    return [
      ...description,
      ...classProps.filter(prop => !prop.guiDef.propertyIndex.startsWith(ApiConstants.apiKnoraOntologyUrl)),
    ];
  }

  /** Drops the built-in description row when it has no values and `offersDescription` is false. */
  public static withDescriptionRule(
    props: PropertyInfoValues[],
    resourceType: string,
    enabled: boolean
  ): PropertyInfoValues[] {
    if (this.offersDescription(props, resourceType, enabled)) {
      return props;
    }
    return props.filter(prop => prop.propDef.id !== Constants.HasDescription || prop.values.length > 0);
  }

  /** The properties `commonProperty` lists for any resource of the class, without values. */
  public static classProperty(resClass: ResourceClassDefinitionWithPropertyDefinition) {
    const props = resClass.getResourcePropertiesList().map(prop => ({
      // Safe cast: see `_initProps`; class definitions come from OntologyCache too.
      propDef: prop.propertyDefinition as ResourcePropertyDefinitionWithAllLanguages,
      guiDef: prop,
      values: [],
    }));
    return this._commonFilter(this._sortByGuiOrder(props)).filter(prop => prop.propDef.id !== Constants.HasDescription);
  }

  private static _commonFilter(props: PropertyInfoValues[]) {
    return props
      .filter(prop => !prop.propDef.isLinkProperty)
      .filter(prop => !prop.propDef.subPropertyOf.includes(`${ApiConstants.apiKnoraOntologyUrl}#hasFileValue`));
  }

  private static _descriptionFirst(props: PropertyInfoValues[]) {
    return [
      ...props.filter(prop => prop.propDef.id === Constants.HasDescription),
      ...props.filter(prop => prop.propDef.id !== Constants.HasDescription),
    ];
  }

  public static incomingRessourceProperty(resource: ReadResource) {
    return this.commonProperty(resource).filter(
      v => v.propDef.id !== `${ApiConstants.apiKnoraOntologyUrl}#hasStillImageFileValue`
    );
  }

  public static regionProperty(resource: ReadResource) {
    return this.commonProperty(resource)
      .filter(v => v.propDef.objectType !== `${ApiConstants.apiKnoraOntologyUrl}#Representation`)
      .filter(v => v.propDef.id !== `${ApiConstants.apiKnoraOntologyUrl}#isRegionOfValue`);
  }

  public static segmentProperty(resource: ReadResource, type: 'VideoSegment' | 'AudioSegment') {
    return this.commonProperty(resource).filter(
      prop => prop.propDef.id !== `http://api.knora.org/ontology/knora-api/v2#is${type}OfValue`
    );
  }

  private static _initProps(resource: ReadResource): PropertyInfoValues[] {
    const props = resource.entityInfo.classes[resource.type].getResourcePropertiesList().map(prop => {
      // Safe cast: ReadResource.entityInfo is populated from OntologyCache, which always
      // requests allLanguages=true (see OntologyCache.requestItemFromKnora), so property
      // definitions are deserialized as the WithAllLanguages subclass at runtime.
      const propDef = prop.propertyDefinition as ResourcePropertyDefinitionWithAllLanguages;
      let propInfoAndValues: PropertyInfoValues;

      switch (propDef.objectType) {
        case Constants.StillImageFileValue:
          propInfoAndValues = {
            propDef,
            guiDef: prop,
            values: resource.getValuesAs(prop.propertyIndex, ReadStillImageFileValue),
          };
          break;

        default:
          // the object type is none from above
          propInfoAndValues = {
            propDef,
            guiDef: prop,
            values: resource.getValues(prop.propertyIndex),
          };
      }
      return propInfoAndValues;
    });

    return this._sortByGuiOrder(props);
  }

  private static _sortByGuiOrder(props: PropertyInfoValues[]): PropertyInfoValues[] {
    // sort properties by guiOrder
    return (
      props
        .filter(prop => prop.propDef.objectType !== Constants.GeomValue)
        .sort((a, b) => {
          const orderA = a.guiDef?.guiOrder ?? 0;
          const orderB = b.guiDef?.guiOrder ?? 0;
          return orderA - orderB;
        }) // to get equal results on all browser engines which implements sorting in different way
        // properties list has to be sorted again, pushing all "has..." properties to the bottom
        // TODO FOLLOWING LINE IS A BUG ARRAY-CALLBACK-RETURN SHOULDNT BE DISABLED
        // eslint-disable-next-line array-callback-return
        .sort(a => {
          if (a.guiDef.guiOrder === undefined) {
            return 1;
          } else {
            return 0;
          }
        })
    );
  }

  private static _displayExistingLinkedValues = (prop: PropertyInfoValues) => {
    if (prop.propDef.objectType === Constants.LinkValue) {
      prop.values = prop.values.filter(value => {
        return (value as ReadLinkValue).linkedResource !== undefined;
      });
    }
    return prop;
  };
}
