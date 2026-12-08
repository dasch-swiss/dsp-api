import { CUSTOM_ELEMENTS_SCHEMA } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ListNode, ListNodeInfo, ListResponse } from '@dasch-swiss/dsp-js';
import { ListApiService } from '@dasch-swiss/vre/3rd-party-services/api';
import { of } from 'rxjs';
import { ListItemComponent } from './list-item.component';
import { ListItemService } from './list-item.service';

const rootNode = (id: string) => ({ id, labels: [] }) as unknown as ListNodeInfo;

const listResponse = (childIds: string[]) =>
  ({ list: { children: childIds.map(id => ({ id }) as ListNode) } }) as unknown as ListResponse;

describe('ListItemComponent', () => {
  let fixture: ComponentFixture<ListItemComponent>;
  let listApiService: { get: jest.Mock };
  let listItemService: ListItemService;

  beforeEach(async () => {
    listApiService = {
      get: jest.fn((iri: string) =>
        of(iri === 'http://rdfh.ch/lists/0001/language' ? listResponse(['en', 'fr']) : listResponse(['report']))
      ),
    };

    await TestBed.configureTestingModule({
      imports: [ListItemComponent],
      providers: [{ provide: ListApiService, useValue: listApiService }, ListItemService],
    })
      .overrideComponent(ListItemComponent, { set: { imports: [], schemas: [CUSTOM_ELEMENTS_SCHEMA] } })
      .compileComponents();

    listItemService = TestBed.inject(ListItemService);
    fixture = TestBed.createComponent(ListItemComponent);
    fixture.componentRef.setInput('node', rootNode('http://rdfh.ch/lists/0001/language'));
    fixture.detectChanges();
  });

  const childIds = () => fixture.componentInstance.children.map(child => child.id);

  it('loads the children of the given node', () => {
    expect(childIds()).toEqual(['en', 'fr']);
  });

  it('shows the children of the new list when the node switches to another list', () => {
    fixture.componentRef.setInput('node', rootNode('http://rdfh.ch/lists/0001/category'));
    fixture.detectChanges();

    expect(listApiService.get).toHaveBeenLastCalledWith('http://rdfh.ch/lists/0001/category');
    expect(childIds()).toEqual(['report']);
  });

  it('reloads the current node after an update', () => {
    fixture.componentRef.setInput('node', rootNode('http://rdfh.ch/lists/0001/category'));
    fixture.detectChanges();
    listApiService.get.mockClear();

    listItemService.onUpdate$.next();

    expect(listApiService.get).toHaveBeenCalledTimes(1);
    expect(listApiService.get).toHaveBeenCalledWith('http://rdfh.ch/lists/0001/category');
  });
});
