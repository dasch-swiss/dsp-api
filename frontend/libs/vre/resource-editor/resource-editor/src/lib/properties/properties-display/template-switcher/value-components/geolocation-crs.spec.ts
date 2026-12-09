import { ReadGeolocationValue } from '@dasch-swiss/dsp-js';
import { composeGeolocation, CRS_84, elevationOutOfRange, parseGeolocation } from './geolocation-crs';

const read = (fields: { geolocation: string; crs: string; shape: string; coordinates: string }) =>
  fields as ReadGeolocationValue;

describe('parseGeolocation', () => {
  it.each([
    ['412.50', '8.5 47.3 412.50'],
    ['0', '8.5 47.3 0'],
  ])('reads the elevation %s of a PointZ value as written', (z, coordinates) => {
    const value = read({
      geolocation: `<${CRS_84.iri}> POINT Z (${coordinates})`,
      crs: CRS_84.iri,
      shape: 'PointZ',
      coordinates,
    });

    expect(parseGeolocation(value)).toEqual({ crs: CRS_84.iri, x: '8.5', y: '47.3', z });
  });

  it.each(['POINT Z', 'point z', 'POINT   Z'])('falls back to the literal for %s', keyword => {
    const value = read({
      geolocation: `<${CRS_84.iri}> ${keyword} (8.5 47.3 412.50)`,
      crs: '',
      shape: '',
      coordinates: '',
    });

    expect(parseGeolocation(value)).toEqual({ crs: CRS_84.iri, x: '8.5', y: '47.3', z: '412.50' });
  });

  it('parses a plain point to an empty elevation', () => {
    const value = read({ geolocation: `<${CRS_84.iri}> POINT(8.5 47.3)`, crs: '', shape: '', coordinates: '' });

    expect(parseGeolocation(value)).toEqual({ crs: CRS_84.iri, x: '8.5', y: '47.3', z: '' });
  });

  it('refuses a measured point so it is never re-saved as POINT Z', () => {
    const value = read({
      geolocation: `<${CRS_84.iri}> POINT M (1 2 3)`,
      crs: CRS_84.iri,
      shape: 'PointM',
      coordinates: '1 2 3',
    });

    expect(parseGeolocation(value)).toBeNull();
  });
});

describe('composeGeolocation', () => {
  it('writes POINT Z when there is an elevation', () => {
    expect(composeGeolocation({ crs: CRS_84.iri, x: '8.5', y: '47.3', z: '412.50' })).toBe(
      `<${CRS_84.iri}> POINT Z (8.5 47.3 412.50)`
    );
  });

  it('writes the plain literal when the elevation is blank', () => {
    expect(composeGeolocation({ crs: CRS_84.iri, x: '8.5', y: '47.3', z: '' })).toBe(`<${CRS_84.iri}> POINT(8.5 47.3)`);
  });

  it('treats 0 as an elevation', () => {
    expect(composeGeolocation({ crs: CRS_84.iri, x: '8.5', y: '47.3', z: '0' })).toBe(
      `<${CRS_84.iri}> POINT Z (8.5 47.3 0)`
    );
  });
});

describe('elevationOutOfRange', () => {
  it.each(['-12000', '9000', '', '  ', null])('accepts %p', raw => {
    expect(elevationOutOfRange(raw)).toBeNull();
  });

  it.each(['-12000.01', '9000.01', 'abc'])('rejects %s', raw => {
    expect(elevationOutOfRange(raw)).toEqual({ min: -12000, max: 9000 });
  });
});
