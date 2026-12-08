import { Cardinality, Constants } from '@dasch-swiss/dsp-js';
import { RepresentationClass } from '@dasch-swiss/vre/3rd-party-services/open-api';
import type { ElementDefinition } from 'cytoscape';
import { DataModelEdge, DataModelGraph, LanguageText } from '../sidenav/data-model-map/data-model-graph';
import {
  ClassFamily,
  familyColor,
  familyTint,
  familyHue,
  familyTexture,
  fileIconImage,
  islandsOf,
  TAB_LINE,
  tabImage,
  textureImage,
  unlinkedOf,
} from './islands';

/** How big class names read on screen, whatever the number of classes. */
export type GraphSize = 'small' | 'normal' | 'large';

/** What classes and links are written with: their labels, their names (the end of their IRI), or both. */
export type GraphLabels = 'labels' | 'names' | 'both';

/** The end of an IRI: a class's or a property's name, such as `linkToVideo`. */
export const localNameOf = (iri: string) => iri.substring(Math.max(iri.lastIndexOf('#'), iri.lastIndexOf('/')) + 1);

/** On-screen size of class names, in px, per size setting. */
export const GRAPH_TEXT_SIZE: Record<GraphSize, number> = { small: 18, normal: 23, large: 29 };

/** Class names' font size at scale 1; boxes, text and lines are drawn at a multiple of it. */
export const BASE_FONT_SIZE = 15;

/** How far boxes, text and lines grow, at most, against the space the layout leaves between classes. */
const MAX_SCALE = 4;

/**
 * How much bigger than at scale 1 the graph draws boxes, text and lines, for class names to read at `textSize` px when
 * the graph is shown at `zoom`. A big data model, fitted at a low zoom, gets bigger boxes; a small one never shrinks.
 */
export function graphScale(textSize: number, zoom: number): number {
  return Math.min(MAX_SCALE, Math.max(1, textSize / (BASE_FONT_SIZE * zoom)));
}

export interface GraphElementOptions {
  /** Colour per class, for a class outside any family; see `familyColors`. */
  colors: Map<string, string>;
  mainIri?: string;
  selectedIri?: string;
  anyResourceLabel: string;
  /** The word after the count on a link standing for several, as in "5 links". */
  linksLabel?: string;
  /** Set for the Islands view: classes are grouped in islands and families, and show the file they carry. */
  islands?: IslandElementOptions;
  /**
   * The pairs of classes, as `pairOf` writes them, whose many links are drawn one by one all the same, the user having
   * opened them: each keeps the merged link's ID as `merged`, so a search finds them as it finds it.
   */
  expanded?: ReadonlySet<string>;
}

interface IslandElementOptions {
  /** The family of every class of the data model; see `classFamilies`. */
  families: Map<string, ClassFamily>;
}

/**
 * The data model as Cytoscape elements: a node per class, an edge per link labelled with its property, a dashed
 * edge per subclass relation if the graph still has any. Each class node carries its colour; node classes carry what
 * else the stylesheet draws: `external`, `main`, `selected`. A class without links is drawn as any other. In the
 * Islands view, compound nodes group the classes: an `island` per group of linked classes, framed only when there
 * are several, and a `family` per class and its subclasses within it.
 */
export function toGraphElements(graph: DataModelGraph, options: GraphElementOptions): ElementDefinition[] {
  const islands = options.islands;
  const parents = islands ? islandParents(graph, islands) : undefined;
  const labels = new Map(graph.nodes.map(node => [node.id, node.label]));
  const labelOf = (iri: string) => labels.get(iri) ?? localNameOf(iri);
  // Properties are named as in the data model shown: another data model's with that model's name before it.
  const home = homeOf(graph);
  const nodes: ElementDefinition[] = graph.nodes.map(node => {
    const family = islands?.families.get(node.id);
    const hue = family && familyHue(family.index);
    const texture = family && familyTexture(family.index);
    const icon = islands && hue ? fileIconImage(node.representationClass, hue.dark) : undefined;
    const label = node.kind === 'generic' && node.id === Constants.Resource ? options.anyResourceLabel : node.label;
    const own =
      node.kind !== 'class' && node.id !== Constants.Resource ? externalTexts(label, node.id) : texts(label, node.id);
    return {
      group: 'nodes',
      data: {
        id: node.id,
        ...own,
        ...withProperties(own, node.propertyDetails ?? [], labelOf, home),
        color: family ? familyColor(family) : (options.colors.get(node.id) ?? '#FFFFFF'),
        ...(hue && texture ? { dark: hue.dark, texture: textureImage(texture, hue.dark, family.sub), icon } : {}),
        // In the Colour tab look, every class of the data model shows its family's colour as a tab.
        ...(family ? { tab: tabImage(family) } : {}),
        // In the Colour tab look, the colour is the tab's alone: the file icon stays slate.
        ...(icon ? { plainIcon: fileIconImage(node.representationClass, TAB_LINE) } : {}),
        ...(parents?.get(node.id) ? { parent: parents.get(node.id) } : {}),
      },
      classes: [
        node.kind === 'class' ? '' : 'external',
        node.id === options.mainIri ? 'main' : '',
        node.id === options.selectedIri ? 'selected' : '',
        family ? (family.sub ? 'family-member sub' : 'family-member') : '',
        texture?.double ? 'double' : '',
      ]
        .filter(Boolean)
        .join(' '),
    };
  });
  if (parents) nodes.unshift(...islandNodes(graph, islands!));
  // Islands view: a line from each parent down to its subclasses, as in a family tree; not a link.
  const drawnClasses = new Set(graph.nodes.map(node => node.id));
  const tree: ElementDefinition[] = islands
    ? graph.nodes.flatMap(node => {
        const family = islands.families.get(node.id);
        if (!family?.parent || !drawnClasses.has(family.parent)) return [];
        return [
          {
            group: 'edges' as const,
            data: {
              id: `tree ${family.parent} ${node.id}`,
              source: family.parent,
              target: node.id,
              tree: true,
              dark: familyHue(family.index).dark,
            },
            classes: 'tree',
          },
        ];
      })
    : [];
  // A link to or from a class in a family is drawn over the family frames, which hide the links that only pass them.
  const inFamily = (iri: string) => !!parents?.get(iri)?.startsWith(FAMILY_PREFIX);
  const familyLink = (edge: { source: string; target: string }) => inFamily(edge.source) || inFamily(edge.target);
  // More than a few links from one class to another are drawn as one, which says how many they are.
  const drawn = graph.edges.filter(isDrawn);
  const between = new Map<string, number>();
  for (const edge of drawn) {
    if (edge.kind === 'link')
      between.set(`${edge.source}\n${edge.target}`, (between.get(`${edge.source}\n${edge.target}`) ?? 0) + 1);
  }
  const merged = new Set<string>();
  const edges: ElementDefinition[] = drawn.flatMap((edge): ElementDefinition[] => {
    const pair = `${edge.source}\n${edge.target}`;
    const count = edge.kind === 'link' ? (between.get(pair) ?? 0) : 0;
    const opened = count > MAX_PARALLEL_LINKS && !!options.expanded?.has(pair);
    if (count <= MAX_PARALLEL_LINKS || opened) {
      return [
        {
          group: 'edges',
          data: {
            id: edgeIdOf(edge, opened ? 1 : count),
            source: edge.source,
            target: edge.target,
            ...texts(edge.label, edge.property, propertyNameOf(edge.property, home)),
            property: edge.property,
            ...(opened ? { merged: edgeIdOf(edge, count) } : {}),
          },
          classes: [edge.kind, familyLink(edge) ? 'family-link' : ''].filter(Boolean).join(' '),
        },
      ];
    }
    if (merged.has(pair)) return [];
    merged.add(pair);
    const label = `${count} ${options.linksLabel ?? 'links'}`;
    return [
      {
        group: 'edges',
        data: {
          id: edgeIdOf(edge, count),
          source: edge.source,
          target: edge.target,
          label,
          name: label,
          both: label,
          count,
        },
        classes: ['links', familyLink(edge) ? 'family-link' : ''].filter(Boolean).join(' '),
      },
    ];
  });
  return [...nodes, ...edges, ...tree];
}

/** How many links from one class to another are drawn one by one; more are drawn as one. */
const MAX_PARALLEL_LINKS = 4;

/** An element's texts, one per `GraphLabels`: its label, its name, and both on two lines. */
function texts(label: string, iri: string, name = localNameOf(iri)): { label: string; name: string; both: string } {
  return { label, name, both: `${label}\n${name}` };
}

/** The texts of a frame, which is not named: every text the graph may write, empty. */
const NO_TEXTS = { label: '', name: '', both: '', labelProps: '', nameProps: '', bothProps: '' };

/**
 * An element's texts with its properties listed under them, one per line in their form order, as the "Show properties"
 * view option draws a class: each by label, name, or both as the texts are, a link with the class it points at. A class
 * without properties keeps its texts as they are.
 */
function withProperties(
  own: { label: string; name: string; both: string },
  properties: readonly { id: string; label: string; linkTarget?: string }[],
  labelOf: (iri: string) => string,
  homeIri: string | undefined
): { labelProps: string; nameProps: string; bothProps: string } {
  const lines = (text: (property: (typeof properties)[number]) => string) =>
    properties.length ? `\n\n${properties.map(property => `· ${text(property)}`).join('\n')}` : '';
  const target = (property: (typeof properties)[number], of: (iri: string) => string) =>
    property.linkTarget ? ` → ${of(property.linkTarget)}` : '';
  return {
    labelProps: own.label + lines(p => p.label + target(p, labelOf)),
    nameProps: own.name + lines(p => propertyNameOf(p.id, homeIri) + target(p, localNameOf)),
    bothProps: own.both + lines(p => `${p.label} (${propertyNameOf(p.id, homeIri)})${target(p, labelOf)}`),
  };
}

/**
 * A property's name as shown with a class of `homeIri`'s data model: its name, prefixed by its own data model's when
 * it comes from another, as `biblio:hasTitle`.
 */
export function propertyNameOf(propertyIri: string, homeIri?: string): string {
  const name = localNameOf(propertyIri);
  const model = dataModelNameOf(propertyIri);
  return model && homeIri && ontologyOf(propertyIri) !== ontologyOf(homeIri) ? `${model}:${name}` : name;
}

const ontologyOf = (iri: string) => iri.split('#')[0];

/** A class of the data model the graph shows, to tell a property of another data model by; see `propertyNameOf`. */
export const homeOf = (graph: DataModelGraph) => graph.nodes.find(node => node.kind === 'class')?.id;

/** The data model a class IRI belongs to, by name, as in `…/ontology/0801/biblio/v2#Book`; none if not of that form. */
export function dataModelNameOf(iri: string): string | undefined {
  return /\/([^/#]+)\/v2#/.exec(iri)?.[1];
}

/**
 * A class of another data model says which: its label over the data model's name in brackets; its name prefixed by
 * the data model's, as in `biblio:Book`.
 */
function externalTexts(label: string, iri: string): { label: string; name: string; both: string } {
  const model = dataModelNameOf(iri);
  if (!model) return texts(label, iri);
  const name = `${model}:${localNameOf(iri)}`;
  return { label: `${label}\n(${model})`, name, both: `${label}\n${name}` };
}

const islandId = (index: number) => `island:${index}`;
const UNLINKED_ISLAND = 'island:unlinked';
const FAMILY_PREFIX = 'family:';
const familyId = (island: string, root: string) => `${FAMILY_PREFIX}${island}:${root}`;

/**
 * The islands of the Islands view, each listing its classes; the unlinked classes last, as one island. A subclass
 * counts as linked with the top class of its family, so a family stays in one island, links or not.
 */
function islandGroups(graph: DataModelGraph, families: Map<string, ClassFamily>): { id: string; iris: string[] }[] {
  const shown = new Set(graph.nodes.map(node => node.id));
  const familyEdges = graph.nodes.flatMap(node => {
    const root = families.get(node.id)?.root;
    return root && root !== node.id && shown.has(root)
      ? [{ source: node.id, target: root, property: 'family', label: '', kind: 'subclass' as const }]
      : [];
  });
  const grouped = { nodes: graph.nodes, edges: [...graph.edges, ...familyEdges] };
  const groups = islandsOf(grouped).map((iris, index) => ({ id: islandId(index), iris }));
  const unlinked = unlinkedOf(grouped);
  return unlinked.length ? [...groups, { id: UNLINKED_ISLAND, iris: unlinked }] : groups;
}

/** The compound node each class sits in: its family's, if more of its family share its island, else its island's. */
function islandParents(graph: DataModelGraph, options: IslandElementOptions): Map<string, string> {
  const parents = new Map<string, string>();
  for (const { id, iris } of islandGroups(graph, options.families)) {
    const roots = iris.map(iri => options.families.get(iri)?.root);
    iris.forEach((iri, i) => {
      const root = roots[i];
      const shared = root !== undefined && roots.filter(other => other === root).length > 1;
      parents.set(iri, shared ? familyId(id, root) : id);
    });
  }
  return parents;
}

/**
 * The compound nodes of the Islands view, all unnamed: an island per group of linked classes, and a family per shared
 * family. A lone island, or one of a single class, is kept for the layout, but `alone`: drawn without a frame, even
 * when hovered.
 */
function islandNodes(graph: DataModelGraph, options: IslandElementOptions): ElementDefinition[] {
  const parents = islandParents(graph, options);
  const groups = islandGroups(graph, options.families);
  const elements: ElementDefinition[] = [];
  for (const { id, iris } of groups) {
    elements.push({
      group: 'nodes',
      data: { id, ...NO_TEXTS },
      classes: [
        'island',
        id === UNLINKED_ISLAND ? 'unlinked' : '',
        groups.length === 1 || iris.length === 1 ? 'alone' : '',
      ]
        .filter(Boolean)
        .join(' '),
    });
    for (const parent of new Set(iris.map(iri => parents.get(iri)).filter(p => p && p !== id))) {
      const family = options.families.get(iris.find(iri => parents.get(iri) === parent)!)!;
      const hue = familyHue(family.index);
      elements.push({
        group: 'nodes',
        data: {
          id: parent!,
          parent: id,
          // A family's frame and hue group its classes; it is not named.
          ...NO_TEXTS,
          tint: familyTint(hue.base),
          dark: hue.dark,
        },
        classes: 'family',
      });
    }
  }
  return elements;
}

/**
 * The classes and every class they link to or are linked from, with only those links; the whole model when no class
 * of it is given. The arrows tell the two directions apart.
 */
export function linkedWith(graph: DataModelGraph, classIris: readonly string[]): DataModelGraph {
  const chosen = new Set(classIris.filter(iri => graph.nodes.some(node => node.id === iri)));
  if (chosen.size === 0) return graph;
  const edges = graph.edges.filter(edge => isDrawn(edge) && (chosen.has(edge.target) || chosen.has(edge.source)));
  const kept = new Set([...chosen, ...edges.flatMap(edge => [edge.source, edge.target])]);
  return { nodes: graph.nodes.filter(node => kept.has(node.id)), edges };
}

/** Only the links through these properties, with the classes at both ends; the whole model when none is given. */
export function throughProperties(graph: DataModelGraph, propertyIris: readonly string[]): DataModelGraph {
  if (propertyIris.length === 0) return graph;
  const chosen = new Set(propertyIris);
  const edges = graph.edges.filter(edge => edge.kind === 'link' && chosen.has(edge.property));
  const kept = new Set(edges.flatMap(edge => [edge.source, edge.target]));
  return { nodes: graph.nodes.filter(node => kept.has(node.id)), edges };
}

/**
 * The data model with no subclass arrows; a subclass gets its superclasses' links instead, as it inherits them, unless
 * `inherit` is false. Classes outside the data model that only a subclass arrow brought in are left out.
 */
export function withInheritedLinks(graph: DataModelGraph, inherit = true): DataModelGraph {
  const { children, ancestors } = superclasses(graph);
  const links = graph.edges.filter(edge => edge.kind === 'link');
  const edges = new Map(links.map(edge => [`${edge.source} ${edge.property} ${edge.target}`, edge]));
  for (const child of inherit ? children : []) {
    const inherited = ancestors(child);
    for (const edge of links) {
      if (!inherited.has(edge.source) || edge.target === child) continue;
      const key = `${child} ${edge.property} ${edge.target}`;
      if (!edges.has(key)) edges.set(key, { ...edge, source: child });
    }
  }
  const linked = new Set([...edges.values()].flatMap(edge => [edge.source, edge.target]));
  return {
    nodes: graph.nodes.filter(node => node.kind === 'class' || linked.has(node.id)),
    edges: [...edges.values()],
  };
}

/** The classes that have a superclass, and every superclass of a class, at any depth. */
function superclasses(graph: DataModelGraph): { children: string[]; ancestors: (iri: string) => Set<string> } {
  const parents = new Map<string, string[]>();
  for (const edge of graph.edges) {
    if (edge.kind === 'subclass') parents.set(edge.source, [...(parents.get(edge.source) ?? []), edge.target]);
  }
  const ancestors = (iri: string, seen = new Set<string>()): Set<string> => {
    for (const parent of parents.get(iri) ?? []) {
      if (seen.has(parent)) continue;
      seen.add(parent);
      ancestors(parent, seen);
    }
    return seen;
  };
  return { children: [...parents.keys()], ancestors };
}

/** A class with a property, for the property panel. */
interface PropertyUser {
  classIri: string;
  /** How many values the class takes; unknown for a class outside the data model. */
  cardinality?: Cardinality;
  /** The superclass the class inherits the property from, if it does not declare it itself. */
  inheritedFrom?: string;
}

/** What the property panel shows of a property. */
export interface PropertyUsage {
  label: string;
  description: string;
  /** The value type, as `DataModelProperty.type` names it: `Link` for a link. */
  type: string;
  /** The classes a link points at; none for other properties. */
  targets: string[];
  /** Its links between two different classes, as the graph draws them. */
  links: number;
  /** Every link it makes, each once, subclasses' inherited ones included. */
  pairs: { source: string; target: string }[];
  users: PropertyUser[];
}

/**
 * How a property is used in the data model: the classes that have it, inherited ones included, and for a link the
 * classes it points at; `undefined` when no class has it.
 */
export function propertyUsage(graph: DataModelGraph, propertyIri: string): PropertyUsage | undefined {
  const edges = withInheritedLinks(graph).edges.filter(edge => edge.property === propertyIri);
  const details = (iri: string) =>
    graph.nodes.find(node => node.id === iri)?.propertyDetails?.find(property => property.id === propertyIri);
  const withDetails = graph.nodes.filter(node => details(node.id)).map(node => node.id);
  const userIris = [...new Set([...edges.map(edge => edge.source), ...withDetails])];
  if (userIris.length === 0) return undefined;
  const having = new Set(userIris);
  const { ancestors } = superclasses(graph);
  const users = userIris.map(classIri => ({
    classIri,
    cardinality: details(classIri)?.cardinality,
    inheritedFrom: [...ancestors(classIri)].find(iri => having.has(iri)),
  }));
  const detail = userIris.map(details).find(Boolean);
  return {
    label: detail?.label ?? edges[0].label,
    description: userIris.map(iri => details(iri)?.description).find(Boolean) ?? '',
    type: detail?.type ?? 'Link',
    targets: [...new Set([...edges.map(edge => edge.target), ...(detail?.linkTarget ? [detail.linkTarget] : [])])],
    links: edges.filter(edge => edge.source !== edge.target).length,
    pairs: [
      ...new Map(
        edges.map(edge => [`${edge.source} ${edge.target}`, { source: edge.source, target: edge.target }])
      ).values(),
    ],
    users,
  };
}

/** One class of the data model, as the Classes table lists it. */
export interface ClassRow {
  id: string;
  label: string;
  name: string;
  /** Its description in the data model; empty without one. */
  description: string;
  /** The same description in each language it has. */
  descriptions: LanguageText[];
  /** Its label in each language it has. */
  labels: LanguageText[];
  /** The kind of file its resources carry; none without file. */
  representation?: RepresentationClass;
  /** How many properties it has, inherited ones included. */
  properties: number;
  /**
   * Its properties in their form order: label, value type, the class a link points at, and whether a resource may have
   * several values of it and must have one.
   */
  propertyList: {
    id: string;
    label: string;
    type: string;
    linkTarget?: string;
    /** Its description in the current language; empty without one. */
    description?: string;
    multiple: boolean;
    required: boolean;
  }[];
  /** Whether its card may list the built-in description: no property of the class is a subproperty of it. */
  offersDescription?: boolean;
  /** The classes it links to, each once, its superclasses' links included. */
  linksTo: string[];
  /** The classes that link to it, each once, their superclasses' links included. */
  linkedFrom: string[];
  /** Its superclass in the data model, for a subclass. */
  superclass?: string;
  /** How many superclasses up it is from a top class: 0 for a top class, 1 for its subclasses, and so on. */
  depth: number;
}

/** The classes of the data model, by label, for the Classes table. */
export function classRows(graph: DataModelGraph): ClassRow[] {
  const edges = withInheritedLinks(graph).edges;
  const classes = graph.nodes.filter(node => node.kind === 'class').sort((a, b) => a.label.localeCompare(b.label));
  const inModel = new Set(classes.map(node => node.id));
  const superclassOf = new Map<string, string>();
  for (const edge of graph.edges) {
    if (edge.kind === 'subclass' && inModel.has(edge.target) && edge.source !== edge.target) {
      if (!superclassOf.has(edge.source)) superclassOf.set(edge.source, edge.target);
    }
  }
  // Top classes by label, each followed by its subclasses, theirs after them; a cycle's classes come last.
  const ordered: { node: (typeof classes)[number]; depth: number }[] = [];
  const placed = new Set<string>();
  const place = (node: (typeof classes)[number], depth: number) => {
    if (placed.has(node.id)) return;
    placed.add(node.id);
    ordered.push({ node, depth });
    classes.filter(sub => superclassOf.get(sub.id) === node.id).forEach(sub => place(sub, depth + 1));
  };
  classes.filter(node => !superclassOf.has(node.id)).forEach(node => place(node, 0));
  classes.forEach(node => place(node, 0));
  return ordered.map(({ node, depth }) => ({
    id: node.id,
    label: node.label,
    name: localNameOf(node.id),
    description: node.description ?? '',
    descriptions: node.descriptions ?? [],
    labels: node.labels ?? [],
    representation:
      node.representationClass && node.representationClass !== 'WithoutRepresentation'
        ? node.representationClass
        : undefined,
    properties: node.propertyDetails?.length ?? 0,
    propertyList: (node.propertyDetails ?? []).map(({ id, label, type, linkTarget, cardinality, description }) => ({
      id,
      label,
      type,
      ...(linkTarget ? { linkTarget } : {}),
      ...(description ? { description } : {}),
      multiple: cardinality === Cardinality._0_n || cardinality === Cardinality._1_n,
      required: cardinality === Cardinality._1 || cardinality === Cardinality._1_n,
    })),
    offersDescription: node.offersDescription,
    // Links only: a superclass shows as "Subclass of".
    linksTo: [
      ...new Set(
        edges
          .filter(edge => edge.kind === 'link' && edge.source === node.id && edge.target !== node.id)
          .map(edge => edge.target)
      ),
    ],
    linkedFrom: [
      ...new Set(
        edges
          .filter(edge => edge.kind === 'link' && edge.target === node.id && edge.source !== node.id)
          .map(edge => edge.source)
      ),
    ],
    ...(superclassOf.has(node.id) ? { superclass: superclassOf.get(node.id) } : {}),
    depth,
  }));
}

/** One property of the data model, as the Properties table lists it. */
export interface PropertyRow {
  id: string;
  label: string;
  name: string;
  /** Its description in the data model; empty without one. */
  description: string;
  /** Its label and description in each language they have. */
  labels: LanguageText[];
  descriptions: LanguageText[];
  type: string;
  /** The class a link points at; only set for links. */
  linkTarget?: string;
  /** The classes that have it, inherited ones included, by label. */
  usedBy: string[];
  /** The properties it is a sub-property of, knora-api's left out; see `DataModelProperty.superProperties`. */
  superProperties: string[];
  /** Its parent among the data model's properties, for a sub-property. */
  parent?: string;
  /** How many parents up it is from a property without one: 0, 1 for a sub-property, and so on. */
  depth: number;
  /** The terms of standard vocabularies it is a sub-property of, its own: not those of its parents. */
  terms: StandardTerm[];
  /** Whether no class has it: a parent of other properties only. */
  unused?: boolean;
}

/** A term of a standard vocabulary a property maps to, such as Dublin Core's `title`. */
export interface StandardTerm {
  iri: string;
  /** As it is commonly written, `dcterms:title`; the end of its IRI for a vocabulary not known here. */
  short: string;
  /** The vocabulary's name, `Dublin Core`; its host for one not known here. */
  vocabulary: string;
}

/** Vocabularies data models map their properties to, with the prefix they are commonly written with. */
const VOCABULARIES: readonly { prefix: string; namespace: string; name: string }[] = [
  { prefix: 'dcterms', namespace: 'http://purl.org/dc/terms/', name: 'Dublin Core' },
  { prefix: 'dc', namespace: 'http://purl.org/dc/elements/1.1/', name: 'Dublin Core' },
  { prefix: 'foaf', namespace: 'http://xmlns.com/foaf/0.1/', name: 'FOAF' },
  { prefix: 'bibo', namespace: 'http://purl.org/ontology/bibo/', name: 'Bibliographic Ontology (BIBO)' },
  { prefix: 'schema', namespace: 'http://schema.org/', name: 'Schema.org' },
  { prefix: 'schema', namespace: 'https://schema.org/', name: 'Schema.org' },
  { prefix: 'skos', namespace: 'http://www.w3.org/2004/02/skos/core#', name: 'SKOS' },
  { prefix: 'crm', namespace: 'http://www.cidoc-crm.org/cidoc-crm/', name: 'CIDOC CRM' },
  { prefix: 'rdfs', namespace: 'http://www.w3.org/2000/01/rdf-schema#', name: 'RDF Schema' },
];

/** Whether an IRI names something of a DSP data model, rather than of a standard vocabulary. */
const isDataModelIri = (iri: string) => /\/ontology\/.+\/v2#/.test(iri);

/** How a term of a standard vocabulary is written, and of which vocabulary. */
function standardTermOf(iri: string): StandardTerm {
  const known = VOCABULARIES.find(vocabulary => iri.startsWith(vocabulary.namespace));
  if (known) return { iri, short: `${known.prefix}:${iri.slice(known.namespace.length)}`, vocabulary: known.name };
  const host = /^[a-z]+:\/\/([^/]+)/i.exec(iri)?.[1] ?? iri;
  return { iri, short: iri.split(/[#/]/).filter(Boolean).pop() ?? iri, vocabulary: host };
}

/**
 * Every property the classes of the data model have, each once, for the Properties table: by label, each
 * sub-property right under its parent, one level deeper.
 */
export function propertyRows(graph: DataModelGraph): PropertyRow[] {
  const rows = new Map<string, PropertyRow>();
  const home = homeOf(graph);
  const classes = graph.nodes.filter(node => node.kind === 'class').sort((a, b) => a.label.localeCompare(b.label));
  for (const node of classes) {
    for (const property of node.propertyDetails ?? []) {
      const row = rows.get(property.id) ?? {
        id: property.id,
        label: property.label,
        name: propertyNameOf(property.id, home),
        description: property.description,
        labels: property.labels ?? [],
        descriptions: property.descriptions ?? [],
        type: property.type,
        linkTarget: property.linkTarget,
        usedBy: [],
        superProperties: property.superProperties ?? [],
        depth: 0,
        terms: [],
      };
      row.usedBy.push(node.id);
      rows.set(property.id, row);
    }
  }
  // The parents no class has, so their sub-properties can sit under them.
  for (const property of graph.unusedProperties ?? []) {
    if (rows.has(property.id)) continue;
    rows.set(property.id, {
      id: property.id,
      label: property.label,
      name: propertyNameOf(property.id, home),
      description: property.description,
      labels: property.labels ?? [],
      descriptions: property.descriptions ?? [],
      type: property.type,
      linkTarget: property.linkTarget,
      usedBy: [],
      superProperties: property.superProperties ?? [],
      depth: 0,
      terms: [],
      unused: true,
    });
  }
  const sorted = [...rows.values()].sort((a, b) => a.label.localeCompare(b.label) || a.name.localeCompare(b.name));
  for (const row of sorted) {
    row.parent = row.superProperties.find(iri => iri !== row.id && rows.has(iri));
    row.terms = row.superProperties.filter(iri => !isDataModelIri(iri)).map(standardTermOf);
  }
  const tree: PropertyRow[] = [];
  const placed = new Set<string>();
  const add = (row: PropertyRow, depth: number) => {
    if (placed.has(row.id)) return;
    placed.add(row.id);
    tree.push({ ...row, depth });
    for (const sub of sorted) if (sub.parent === row.id) add(sub, depth + 1);
  };
  for (const row of sorted) if (!row.parent) add(row, 0);
  // A loop of sub-properties has no top; its properties still show, at the top level.
  for (const row of sorted) add(row, 0);
  return tree;
}

/** The data model without these classes and their links. */
export function withoutClasses(graph: DataModelGraph, classIris: readonly string[]): DataModelGraph {
  const hidden = new Set(classIris);
  return {
    nodes: graph.nodes.filter(node => !hidden.has(node.id)),
    edges: graph.edges.filter(edge => !hidden.has(edge.source) && !hidden.has(edge.target)),
  };
}

/** The data model without the links through these properties; every class stays. */
export function withoutProperties(graph: DataModelGraph, propertyIris: readonly string[]): DataModelGraph {
  const hidden = new Set(propertyIris);
  return { nodes: graph.nodes, edges: graph.edges.filter(edge => !hidden.has(edge.property)) };
}

/**
 * What a search in the graph keeps sharp: the classes and links whose label or name holds the text, and around them
 * their context, the links of a class found and the classes at both ends of a link found. The rest fades.
 */
export interface GraphSearch {
  /** Classes found, by IRI. */
  hitClasses: Set<string>;
  /** Links found, by the ID of the edge drawn for them; see `toGraphElements`. */
  hitLinks: Set<string>;
  /** Classes kept sharp: those found and the classes at the other end of their links or of the links found. */
  classes: Set<string>;
  /** Edges kept sharp: the links found and every link of a class found. */
  links: Set<string>;
}

/** The search for `text` in the classes and links of the graph, ignoring case; none for a blank text. */
export function searchGraph(graph: DataModelGraph, text: string): GraphSearch | undefined {
  const query = text.trim().toLowerCase();
  if (!query) return undefined;
  const holds = (label: string, iri: string) =>
    label.toLowerCase().includes(query) || localNameOf(iri).toLowerCase().includes(query);
  return matchGraph(
    graph,
    node => holds(node.label, node.id),
    edge => holds(edge.label, edge.property)
  );
}

/**
 * The graph seen from one class or link property, as a search that found only it: the class and the classes it is
 * linked with, or the property's links and their classes, stand out; the rest fades.
 */
export function focusGraph(graph: DataModelGraph, target: { kind: 'class' | 'property'; iri: string }): GraphSearch {
  return matchGraph(
    graph,
    node => target.kind === 'class' && node.id === target.iri,
    edge => target.kind === 'property' && edge.property === target.iri
  );
}

/** What a search finds: the classes and links that match, and the classes and links around them. */
function matchGraph(
  graph: DataModelGraph,
  classMatches: (node: DataModelGraph['nodes'][number]) => boolean,
  linkMatches: (edge: DataModelEdge) => boolean
): GraphSearch {
  const drawn = graph.edges.filter(isDrawn);
  const between = new Map<string, number>();
  for (const edge of drawn) {
    if (edge.kind === 'link') between.set(pairOf(edge), (between.get(pairOf(edge)) ?? 0) + 1);
  }
  const hitClasses = new Set(graph.nodes.filter(classMatches).map(node => node.id));
  const search: GraphSearch = { hitClasses, hitLinks: new Set(), classes: new Set(hitClasses), links: new Set() };
  for (const edge of drawn) {
    const id = edgeIdOf(edge, edge.kind === 'link' ? (between.get(pairOf(edge)) ?? 0) : 0);
    const found = edge.kind === 'link' && linkMatches(edge);
    if (found) search.hitLinks.add(id);
    if (found || hitClasses.has(edge.source) || hitClasses.has(edge.target)) {
      search.links.add(id);
      search.classes.add(edge.source).add(edge.target);
    }
  }
  return search;
}

/**
 * Whether the graph draws an edge: every link, a class's link to itself as a loop; a subclass edge only between two
 * classes.
 */
const isDrawn = (edge: DataModelEdge) => edge.kind === 'link' || edge.source !== edge.target;

const pairOf = (edge: DataModelEdge) => `${edge.source}\n${edge.target}`;

/** The ID of the edge drawn for a link, one of `count` from its class to the same other; see `MAX_PARALLEL_LINKS`. */
const edgeIdOf = (edge: DataModelEdge, count: number) =>
  count > MAX_PARALLEL_LINKS ? `${edge.source} links ${edge.target}` : `${edge.source} ${edge.property} ${edge.target}`;
