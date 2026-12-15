import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Cardinality } from '@dasch-swiss/dsp-js';
import { provideTranslateService } from '@ngx-translate/core';
import { DataModelGraph } from '../sidenav/data-model-map/data-model-graph';
import { ResourceClassPanelComponent } from './resource-class-panel.component';

const graph: DataModelGraph = {
  nodes: [
    {
      id: 'Film',
      label: 'Film',
      kind: 'class',
      count: 319,
      navigable: true,
      description: 'All films by Alain Tanner.',
      propertyDetails: [
        { id: 'title', label: 'Title', description: '', type: 'Text', cardinality: Cardinality._1 },
        {
          id: 'director',
          label: 'Director',
          description: 'Who directed it',
          type: 'Link',
          linkTarget: 'Person',
          cardinality: Cardinality._0_n,
        },
      ],
    },
    { id: 'Person', label: 'Person', kind: 'class', count: 1086, navigable: true, propertyDetails: [] },
    { id: 'Page', label: 'Page', kind: 'class', count: 5, navigable: true, propertyDetails: [] },
  ],
  edges: [
    { source: 'Film', target: 'Person', property: 'director', label: 'Director', kind: 'link' },
    { source: 'Page', target: 'Film', property: 'film', label: 'Film related', kind: 'link' },
  ],
};

describe('ResourceClassPanelComponent', () => {
  let fixture: ComponentFixture<ResourceClassPanelComponent>;
  let component: ResourceClassPanelComponent;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [ResourceClassPanelComponent],
      providers: [provideTranslateService()],
    });
    fixture = TestBed.createComponent(ResourceClassPanelComponent);
    component = fixture.componentInstance;
    fixture.componentRef.setInput('graph', graph);
    fixture.componentRef.setInput('classIri', 'Film');
    fixture.detectChanges();
  });

  it('lists the properties, a link naming the class it points at', () => {
    const rows = Array.from<HTMLElement>(
      fixture.nativeElement.querySelectorAll('[data-cy="data-model-class-card-property"]')
    );

    expect(rows.map(row => row.querySelector('.name')?.firstElementChild?.textContent?.trim())).toEqual([
      'Title',
      'Director',
    ]);
    expect(rows[1].querySelector('.target')?.textContent).toContain('Person');
    expect(component.cardinalityKey(graph.nodes[0].propertyDetails![1])).toBe('many');
  });

  it('asks to describe a linked class, and to browse the class', () => {
    const shown: string[] = [];
    const browsed: string[] = [];
    component.classSelected.subscribe(iri => shown.push(iri));
    component.browse.subscribe(iri => browsed.push(iri));

    fixture.nativeElement.querySelector('.target').click();
    fixture.nativeElement.querySelector('[data-cy="class-panel-browse"]').click();

    expect(shown).toEqual(['Person']);
    expect(browsed).toEqual(['Film']);
  });

  it('tells which property row is hovered, and when the pointer leaves it', () => {
    const hovered: (string | undefined)[] = [];
    component.propertyHovered.subscribe(iri => hovered.push(iri));
    const row = fixture.nativeElement.querySelectorAll('[data-cy="data-model-class-card-property"]')[1] as HTMLElement;

    row.dispatchEvent(new MouseEvent('mouseenter'));
    row.dispatchEvent(new MouseEvent('mouseleave'));

    expect(hovered).toEqual(['director', undefined]);
  });
});
