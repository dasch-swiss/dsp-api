import { moveItemInArray } from '@angular/cdk/drag-drop';
import { Constants } from '@dasch-swiss/dsp-js';
import { CardProperty } from './class-card-property.component';

/** The built-in description as a card row: optional and repeatable, as dsp-api declares it on every resource. */
const descriptionRow = (label: string): CardProperty => ({
  id: Constants.HasDescription,
  label,
  type: 'Text',
  multiple: true,
  required: false,
});

/** Whether the row is the built-in description. */
export const isBuiltInDescription = (property: Pick<CardProperty, 'id'>): boolean =>
  property.id === Constants.HasDescription;

/**
 * A class's rows in the order shown: its properties in their form order, or in `dragged` order until the data model
 * is read again, with the built-in description first when `offersDescription` holds.
 */
export function cardProperties(
  propertyList: CardProperty[],
  dragged: readonly string[] | undefined,
  offersDescription: boolean,
  label: string
): CardProperty[] {
  const ordered = dragged
    ? [...propertyList].sort((a, b) => dragged.indexOf(a.id) - dragged.indexOf(b.id))
    : propertyList;
  return offersDescription ? [descriptionRow(label), ...ordered] : ordered;
}

/** The order a drop gives the shown rows, without the built-in description, which is no part of the form order. */
export function droppedOrder(shown: readonly CardProperty[], previousIndex: number, currentIndex: number): string[] {
  const order = shown.map(property => property.id);
  moveItemInArray(order, previousIndex, currentIndex);
  return order.filter(id => id !== Constants.HasDescription);
}
