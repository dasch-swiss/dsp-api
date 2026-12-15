import { computed, inject, Injectable } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router } from '@angular/router';
import { ListApiService } from '@dasch-swiss/vre/3rd-party-services/api';
import { RouteConstants } from '@dasch-swiss/vre/core/config';
import { LocalizationService, OntologyService, SortingHelper } from '@dasch-swiss/vre/shared/app-helper-services';
import { combineLatest, map, switchMap } from 'rxjs';
import { familyColors } from '../ontology-map/islands';
import { classRows, propertyRows } from '../ontology-map/ontology-graph-elements';
import { ONTOLOGY_MAP_PARAM } from '../ontology-map/ontology-map-page.component';
import { ProjectPageService } from '../project-page.service';
import { DataModelGraphService } from '../sidenav/data-model-map/data-model-graph.service';

/**
 * What the Data models tab's sections share: the data models of the project, the one the URL names, its graph,
 * tables and colours, and the project's lists. Provided by the tab, so every section reads the same.
 */
@Injectable()
export class DataModelsRailState {
  private readonly _router = inject(Router);
  private readonly _graphs = inject(DataModelGraphService);
  private readonly _project = inject(ProjectPageService);
  private readonly _listApi = inject(ListApiService);
  private readonly _params = toSignal(inject(ActivatedRoute).queryParamMap);
  private readonly _localization = inject(LocalizationService);

  private readonly _ontologies = toSignal(
    combineLatest([this._graphs.projectOntologies$, this._localization.currentLanguage$]).pipe(
      map(([ontologies, lang]) =>
        ontologies
          .map(({ ontology }) => ({ iri: ontology.iri, label: ontology.label }))
          .sort((a, b) => SortingHelper.compareStringsByLanguage(a.label, b.label, lang))
      )
    )
  );
  readonly ontologies = computed(() => this._ontologies() ?? []);
  readonly loaded = computed(() => this._ontologies() !== undefined);
  readonly canEdit = toSignal(this._project.hasProjectAdminRights$, { initialValue: false });

  /** Whether the project switched resource descriptions on; off until the project is read. */
  readonly descriptionsEnabled = toSignal(
    this._project.currentProject$.pipe(map(project => project.resourceDescriptionsEnabled === true)),
    { initialValue: false }
  );

  /** The data model named in the URL, else the first one. */
  readonly selected = computed(() => {
    const name = this._params()?.get(ONTOLOGY_MAP_PARAM.ontology);
    const ontologies = this.ontologies();
    return ontologies.find(o => OntologyService.getOntologyNameFromIri(o.iri) === name) ?? ontologies[0];
  });
  /** Whether the project, once read, has no data model: then there is nothing to list, and nothing can be created in one. */
  readonly noDataModel = computed(() => this.loaded() && this.ontologies().length === 0);
  private readonly _graphsByIri = toSignal(this._graphs.graphs$);
  /** The tab whose sections these are: Data models. */
  tab: string = RouteConstants.dataModels;
  /** How many classes and properties each data model has, by its IRI, once read. */
  readonly counts = computed(() => {
    const counts = new Map<string, { classes: number; properties: number }>();
    this._graphsByIri()?.forEach((graph, iri) =>
      counts.set(iri, { classes: classRows(graph).length, properties: propertyRows(graph).length })
    );
    return counts;
  });
  readonly graph = computed(() => {
    const iri = this.selected()?.iri;
    return iri ? this._graphsByIri()?.get(iri) : undefined;
  });
  /** A colour per class, its family's, as the Diagram draws it. */
  readonly colors = computed(() => {
    const graph = this.graph();
    return graph ? familyColors(graph) : new Map<string, string>();
  });
  readonly classRows = computed(() => {
    const graph = this.graph();
    return graph ? classRows(graph) : [];
  });
  readonly propertyRows = computed(() => {
    const graph = this.graph();
    return graph ? propertyRows(graph) : [];
  });
  private readonly _metadata = toSignal(this._project.ontologiesMetadata$);
  /** The data model's comment, for the dialog editing it. */
  commentOf(ontologyIri: string): string | undefined {
    return this._metadata()?.find(meta => meta.id === ontologyIri)?.comment;
  }
  readonly linkCount = computed(() => this.graph()?.edges.filter(edge => edge.kind === 'link').length ?? 0);

  /** The viewer's language, for sorting by labels. */
  readonly language = toSignal(this._localization.currentLanguage$, { requireSync: true });

  /**
   * The project's vocabularies in the order the API returns them, which is no fixed order. Read once per project:
   * a section that reads each vocabulary from them does not read them all again when the language changes.
   */
  readonly fetchedLists = toSignal(
    this._project.currentProject$.pipe(
      switchMap(project => this._listApi.listInProject(project.id)),
      map(response => response.lists)
    )
  );

  /** The project's vocabularies, alphabetically by their label in the viewer's language. */
  readonly lists = computed(() => {
    const lists = this.fetchedLists();
    return lists && SortingHelper.sortVocabularies(lists, this.language());
  });

  /** The query parameter that keeps the data model across sections. */
  readonly modelParam = computed(() => {
    const iri = this.selected()?.iri;
    return iri ? { [ONTOLOGY_MAP_PARAM.ontology]: OntologyService.getOntologyNameFromIri(iri) } : {};
  });

  labelOf(iri: string): string {
    return this.graph()?.nodes.find(node => node.id === iri)?.label ?? iri.substring(iri.lastIndexOf('#') + 1);
  }

  /** Opens a section of the tab, keeping the data model; `params` add to it. */
  openSection(section: string, params: Record<string, string> = {}): void {
    this._router.navigate(this.projectPath(this.tab, section), {
      queryParams: { ...this.modelParam(), ...params },
    });
  }

  /** The path to a page of the project, from the app's root. */
  projectPath(...segments: string[]): string[] {
    return ['/', RouteConstants.project, this._project.currentProjectUuid, ...segments];
  }
}
