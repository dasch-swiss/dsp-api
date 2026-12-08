import { Constants } from '@dasch-swiss/dsp-js';
import { cardProperties, droppedOrder } from './class-card-description';
import { CardProperty } from './class-card-property.component';

const property = (id: string): CardProperty => ({ id, label: id, type: 'Text', multiple: false, required: false });
const ids = (rows: CardProperty[]) => rows.map(row => row.id);

describe('card rows with the built-in description', () => {
  const list = [property('a'), property('b'), property('c')];

  it('lists the description first when the class offers it', () => {
    expect(ids(cardProperties(list, undefined, true, 'Description'))).toEqual([
      Constants.HasDescription,
      'a',
      'b',
      'c',
    ]);
  });

  it('marks the description optional and repeatable, as dsp-api declares it', () => {
    const [row] = cardProperties(list, undefined, true, 'Description');
    expect(row).toMatchObject({ multiple: true, required: false });
  });

  it('lists none when the project switched it off, or the class has a subproperty of it', () => {
    expect(ids(cardProperties(list, undefined, false, 'Description'))).toEqual(['a', 'b', 'c']);
  });

  it('keeps it first after a drag', () => {
    expect(ids(cardProperties(list, ['c', 'a', 'b'], true, 'Description'))).toEqual([
      Constants.HasDescription,
      'c',
      'a',
      'b',
    ]);
  });

  it('leaves it out of the order a drop emits, even a drop above it', () => {
    const shown = cardProperties(list, undefined, true, 'Description');

    expect(droppedOrder(shown, 2, 0)).toEqual(['b', 'a', 'c']);
    expect(droppedOrder(shown, 3, 1)).toEqual(['c', 'a', 'b']);
  });
});
