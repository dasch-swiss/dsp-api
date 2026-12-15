import { BreakpointObserver } from '@angular/cdk/layout';
import {
  afterNextRender,
  ChangeDetectionStrategy,
  Component,
  computed,
  DestroyRef,
  effect,
  ElementRef,
  inject,
  input,
  output,
  signal,
  untracked,
  viewChild,
} from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { MatIcon } from '@angular/material/icon';
import { MatProgressSpinner } from '@angular/material/progress-spinner';
import { Constants } from '@dasch-swiss/dsp-js';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import type { Core, EdgeSingular, NodeSingular, StylesheetJson } from 'cytoscape';
import { map } from 'rxjs';
import { DataModelGraph } from '../sidenav/data-model-map/data-model-graph';
import { linkCounts, mainClass } from '../sidenav/data-model-map/data-model-importance';
import { routeEdges, separateLabels, withLabelsOnTop } from './edge-routes';
import {
  arrangeIslands,
  ClassFamily,
  CytoscapeFactory,
  FILE_KINDS,
  fileIconImage,
  ISLAND_PADDING,
  LabelWidth,
  TAB_LINE,
  TAB_WIDTH,
  TEXTURE_TILE,
} from './islands';
import { framedSvg, LegendTexts, withLegend, withTitle } from './legend-image';
import {
  BASE_FONT_SIZE,
  GRAPH_TEXT_SIZE,
  GraphLabels,
  graphScale,
  GraphSearch,
  GraphSize,
  toGraphElements,
} from './ontology-graph-elements';

/** The DSP-APP palette, as the canvas needs literal colours. */
const COLOR = {
  primary: '#336790',
  line: '#A7AAAD',
  border: '#BDBFC1',
  text: '#1F2937',
  muted: '#6B7280',
};

/** Room left around the model when it is fitted, clear of the legend at the bottom. */
const FIT_PADDING = 56;

/**
 * How much smaller the names are drawn from each breakpoint up, widest first, as against the page's own text, which
 * stays the same size: Normal is 23px below 1536px, 20px from it, 18px from 1920px. The min-widths are those of the
 * Data tab's sidebar (DEV-7494).
 */
const SCREEN_TEXT_SCALES: readonly (readonly [minWidth: number, scale: number])[] = [
  [1920, 18 / 23],
  [1536, 20 / 23],
];
const SCREEN_QUERIES = SCREEN_TEXT_SCALES.map(([minWidth]) => `(min-width: ${minWidth}px)`);
/** Room left above the model when it is fitted, clear of the filter bar and tools floating over the top edge. */
const TOOLBAR_ROOM = 72;

const edgeKey = (edge: DataModelGraph['edges'][number]) => `${edge.source}>${edge.property}>${edge.target}`;

/** What a PNG of the graph covers: the part in view, or every class shown. */
export type GraphExportArea = 'view' | 'whole';

/** The kinds of image the graph exports to: pixels, or vectors that stay sharp at any size. */
export type GraphExportFormat = 'png' | 'svg';

/** How an exported image is made: image pixels per screen pixel (2 by default), with the legend or not, and a title. */
export interface GraphExportOptions {
  /** PNG unless SVG; an SVG has no resolution, `scale` aside. */
  format?: GraphExportFormat;
  scale?: number;
  legend?: boolean;
  /** The data model's name, written over the image; none without it. */
  title?: string;
  /** What the graph is filtered on, written under the title. */
  subtitle?: string;
}

/** PNGs are drawn at twice the screen's resolution, sharp on slides and in print. */
const EXPORT_SCALE = 2;
/** The graph's background, as on screen; a transparent PNG would lose the link labels' backing. */
const EXPORT_BACKGROUND = '#F9FAFB';
/** The whole model of a big data model is drawn no bigger than this, in px each way. */
const EXPORT_MAX_SIZE = 8000;
/** The longest side a browser's canvas reliably draws, in pixels. */
export const EXPORT_CANVAS_LIMIT = 16000;
/** Size of the legend's text at scale 1, as on screen and in an exported image; see `withLegend`. */
const LEGEND_TEXT_SIZE = 12.5;

/** A layout as left: each class's place, how big things are drawn, and the view. */
interface KeptLayout {
  positions: Map<string, { x: number; y: number }>;
  scale: number;
  zoom: number;
  pan: { x: number; y: number };
  dragged: boolean;
}

/**
 * The diagram's layouts as last left, by the classes shown and how; see `remember`. Only in memory: a page reload
 * starts afresh.
 */
const KEPT_LAYOUTS = new Map<string, KeptLayout>();

/** Where a class was shown, and the scale and texts (`_drawKey`) it was drawn at there. */
interface PlacedClass {
  x: number;
  y: number;
  scale: number;
  key: string;
}

/** How far, in model px, two class boxes may reach into each other before they count as overlapping. */
const OVERLAP_TOLERANCE = 1;

/** Whether any two of the classes' boxes overlap. */
function overlapping(classes: NodeSingular[]): boolean {
  // The boxes alone: a highlight's underlay or overlay reaches past them.
  const boxes = classes.map(node =>
    node.boundingBox({ includeLabels: false, includeOverlays: false, includeUnderlays: false })
  );
  return boxes.some((a, i) =>
    boxes
      .slice(i + 1)
      .some(
        b =>
          a.x1 < b.x2 - OVERLAP_TOLERANCE &&
          b.x1 < a.x2 - OVERLAP_TOLERANCE &&
          a.y1 < b.y2 - OVERLAP_TOLERANCE &&
          b.y1 < a.y2 - OVERLAP_TOLERANCE
      )
  );
}

let svgExtension: Promise<void> | undefined;

/** Registers cytoscape-svg once, loaded only when a graph is first exported as SVG. */
function withSvgExtension(cytoscape: CytoscapeFactory): Promise<void> {
  svgExtension ??= import('cytoscape-svg').then(({ default: register }) => {
    (cytoscape as unknown as { use: (extension: unknown) => void }).use(register);
  });
  return svgExtension;
}

/**
 * Writes names in italic under labels, when `both` says the graph writes both: a class's or a link's name, on the
 * line after its label. Cytoscape draws a label in one font, line by line; so while it draws an element's label, the
 * line that is its name is drawn in the italic of that font. On screen, in a PNG and in an SVG alike, which all draw
 * through the same step.
 */
function withItalicNames(cy: Core, both: () => boolean): void {
  type Draw = (text: string, x: number, y: number, ...rest: unknown[]) => void;
  type Context = { font: string; fillText: Draw; strokeText: Draw };
  type Renderer = { drawText: (context: Context, ele: EdgeSingular | NodeSingular, ...rest: unknown[]) => void };
  const renderer = (cy as unknown as { renderer: () => Renderer }).renderer();
  const drawText = renderer.drawText;
  renderer.drawText = function (context, ele, ...rest) {
    const label = String(ele.data('label') ?? '').trim();
    const name = String(ele.data('name') ?? '').trim();
    // A count of links has no name of its own: its name is its label.
    if (!both() || !name || name === label) return drawText.call(this, context, ele, ...rest);
    const names = new Set(name.split('\n').map(line => line.trim()));
    const italic = (draw: Draw): Draw =>
      function (this: Context, text, x, y, ...more) {
        if (!names.has(text.trim())) return draw.call(this, text, x, y, ...more);
        const font = this.font;
        this.font = `italic ${font.replace(/^(normal|italic|oblique)\s+/, '')}`;
        draw.call(this, text, x, y, ...more);
        this.font = font;
      };
    const hasOwn = (key: keyof Context) => Object.prototype.hasOwnProperty.call(context, key);
    const own = { fill: hasOwn('fillText'), stroke: hasOwn('strokeText') };
    const { fillText, strokeText } = context;
    context.fillText = italic(fillText);
    context.strokeText = italic(strokeText);
    try {
      return drawText.call(this, context, ele, ...rest);
    } finally {
      if (own.fill) context.fillText = fillText;
      else delete (context as Partial<Context>).fillText;
      if (own.stroke) context.strokeText = strokeText;
      else delete (context as Partial<Context>).strokeText;
    }
  };
}

/** What `withOutlines` uses of cytoscape-svg's drawing context, canvas2svg's: its element being drawn and path. */
interface SvgContext {
  __currentElement: Element;
  __currentDefaultPath: string;
  fill: (...args: unknown[]) => void;
  stroke: (...args: unknown[]) => void;
}

/**
 * Draws the graph as SVG, `draw` calling cytoscape-svg, with each class box's border. Cytoscape fills a box, draws its
 * tab and file icon, then strokes the box's outline, still its path on a canvas; canvas2svg has moved on to the images
 * by then and draws no border. So a stroke with no path draws the last filled outline again, over the images.
 */
function withOutlines(cy: Core, draw: () => string): string {
  type Renderer = { drawElements: (ctx: SvgContext, ...rest: unknown[]) => void };
  const renderer = (cy as unknown as { renderer: () => Renderer }).renderer();
  const own = Object.prototype.hasOwnProperty.call(renderer, 'drawElements');
  const drawElements = renderer.drawElements;
  renderer.drawElements = function (ctx, ...rest) {
    let outline: { path: Element; d: string } | undefined;
    const { fill, stroke } = ctx;
    ctx.fill = function (...args) {
      fill.apply(this, args);
      if (this.__currentElement.nodeName === 'path')
        outline = { path: this.__currentElement, d: this.__currentDefaultPath };
    };
    ctx.stroke = function (...args) {
      if (this.__currentElement.nodeName !== 'path' && outline) {
        const again = outline.path.cloneNode() as Element;
        again.setAttribute('fill', 'none');
        again.removeAttribute('fill-opacity');
        outline.path.parentNode?.appendChild(again);
        this.__currentElement = again;
        this.__currentDefaultPath = outline.d;
      }
      stroke.apply(this, args);
    };
    return drawElements.call(this, ctx, ...rest);
  };
  try {
    return draw();
  } finally {
    if (own) renderer.drawElements = drawElements;
    else delete (renderer as Partial<Renderer>).drawElements;
  }
}

/** How far apart, at most, classes are spread to fill the box; past it, links grow too long to follow. */
const MAX_SPREAD = 2.5;

/** How often, at most, links are routed again while a class is dragged, in ms. */
const DRAG_ROUTE_MS = 100;

/** How visible classes and links away from a search stay. */
const SEARCH_FADE = 0.18;

/** How long no layout must follow, on load, before the graph is shown. */
const SETTLE_MS = 150;
/** How long the graph takes to pan clear of a panel opening, or back as it closes. */
const PAN_MS = 300;

/** Size of a link's label at scale 1. */
const LINK_FONT_SIZE = 13;

/** Names are code: they are written in a monospaced font. */
const FONT = { labels: 'Roboto, sans-serif', names: 'Roboto Mono, ui-monospace, monospace' };

/** An empty image, for a class box with only one of its two images: a texture and a file icon. */
const NO_IMAGE =
  'data:image/svg+xml;utf8,%3Csvg%20xmlns%3D%22http%3A%2F%2Fwww.w3.org%2F2000%2Fsvg%22%20width%3D%221%22%20height%3D%221%22%2F%3E';

/** A file icon in a class's box, at scale 1: its size, its gap from the box's left edge, and the room it takes. */
const ICON = { size: 26, inset: 12, room: 28 };

let measuring: CanvasRenderingContext2D | null | undefined;

/** How wide a text is drawn in a font, its longest line for a text on several lines. */
function textWidth(text: string, font: string): number {
  measuring ??= document.createElement('canvas').getContext('2d');
  if (!measuring) return text.length * 9;
  measuring.font = font;
  return Math.max(...text.split('\n').map(line => measuring!.measureText(line).width));
}

/**
 * Stores, on every class with a file icon, how wide its box is at scale 1 for each of its texts: its label and the
 * icon's room. The graph cannot widen a box for an icon by itself.
 */
function measureIconBoxes(cy: Core): void {
  cy.nodes('[icon], [tab]').forEach(node => {
    const weight = 500;
    const icon = node.data('icon') ? ICON.room : 0;
    for (const key of ['labels', 'names', 'both'] as const) {
      const font = `${weight} ${BASE_FONT_SIZE}px ${key === 'names' ? FONT.names : FONT.labels}`;
      // Its texts alone, and with its properties under them; see `GraphTextOptions.properties`.
      for (const props of ['', 'Props']) {
        const text = textWidth(node.data(`${DATA_KEY[key]}${props}`) ?? '', font);
        node.data(`${key}${props}Width`, text + icon);
        // In the Colour tab look, a class with a tab is widened for it too.
        node.data(`${key}${props}TabWidth`, text + icon + (node.data('tab') ? TAB_WIDTH : 0));
      }
    }
  });
}

/** The element data each `GraphLabels` writes, by key. */
const DATA_KEY: Record<GraphLabels, string> = { labels: 'label', names: 'name', both: 'both' };

/** The element data each `GraphLabels` writes. */
const LABEL_DATA: Record<GraphLabels, string> = { labels: 'data(label)', names: 'data(name)', both: 'data(both)' };

/** A class box's text: its label, name or both, with its properties under them when they are shown. */
const nodeLabel = (text: GraphTextOptions) =>
  text.properties ? `data(${DATA_KEY[text.labels]}Props)` : LABEL_DATA[text.labels];

/** The data a class box's width at scale 1 is stored under, for the texts it writes; see `measureIconBoxes`. */
const widthKey = (text: GraphTextOptions) => `${text.labels}${text.properties ? 'Props' : ''}`;

/**
 * How tall a box's background images are drawn, its tab or stripes, and where its file icon sits: with properties
 * listed the box grows tall, so the images reach its whole height and the icon stays beside the class's name.
 */
const imageSize = (f: number, properties: boolean) => ({
  'background-height': `${(properties ? 5 : 1) * TEXTURE_TILE.height * f}px ${ICON.size * f}px` as never,
  'background-position-y': (properties ? `50% ${ICON.inset * f}px` : `50% 50%`) as never,
});

/** How the graph writes and turns its texts. */
interface GraphTextOptions {
  /** Whether link labels are drawn level, rather than along their line. */
  levelLabels: boolean;
  labels: GraphLabels;
  /** Whether an island shows its frame while hovered, and moves when dragged. */
  islands: boolean;
  /** Whether a family's colour is a tab at the left of white boxes, rather than the boxes' fill. */
  colourTab: boolean;
  /** Whether a line joins each parent to its subclasses. */
  treeLines: boolean;
  /** Whether each class box lists its properties under its name. */
  properties: boolean;
}

/**
 * The Colour tab look: every class box white, with slate borders, its label always on white; every class shows its
 * family's hue as a tab at the box's left, stronger on a top class than on its subclasses. No stripes behind a label.
 */
const colourTabStyle = (f: number, labels: string, properties: boolean): StylesheetJson => [
  { selector: 'node.family-member', style: { 'background-color': '#FFFFFF', 'border-color': TAB_LINE } },
  {
    selector: 'node[icon], node[texture], node[tab]',
    style: {
      'background-image': (node: NodeSingular) =>
        `${node.data('tab') ?? NO_IMAGE} ${node.data('plainIcon') ?? node.data('icon') ?? NO_IMAGE}` as never,
      'background-fit': 'none none' as never,
      'background-clip': 'node none' as never,
      'background-width': `${TAB_WIDTH * f}px ${ICON.size * f}px` as never,
      // The tab at the very left; a file icon right of it.
      'background-position-x': ((node: NodeSingular) =>
        `0px ${(ICON.inset + (node.data('tab') ? TAB_WIDTH : 0)) * f}px`) as never,
      ...imageSize(f, properties),
    },
  },
  {
    selector: 'node[tab]',
    style: {
      width: `mapData(${labels}TabWidth, 0, 10000, 0, ${10000 * f})`,
      'text-margin-x': (TAB_WIDTH * f) / 2,
    },
  },
  { selector: 'node[icon][tab]', style: { 'text-margin-x': ((ICON.room + TAB_WIDTH) * f) / 2 } },
];

/** The Colour tab look's family frames: grey, so the colour is only the tabs'. Drawn after the frames' own style. */
const colourTabFrames: StylesheetJson = [
  { selector: 'node.family', style: { 'background-color': '#EEF1F4', 'border-color': '#D5DBE2', 'border-opacity': 1 } },
];

/** The graph's stylesheet, boxes, text and lines scaled by `f`, its texts written as `text` says. */
const styleFor = (f: number, text: GraphTextOptions): StylesheetJson => [
  {
    selector: 'node',
    style: {
      shape: 'round-rectangle',
      label: nodeLabel(text),
      'text-wrap': 'wrap',
      'text-max-width': '1000px',
      'text-valign': 'center',
      'text-halign': 'center',
      // A list of properties reads down its left edge.
      'text-justification': text.properties ? 'left' : 'center',
      'font-family': text.labels === 'names' ? FONT.names : FONT.labels,
      'font-size': BASE_FONT_SIZE * f,
      'font-weight': 500,
      color: COLOR.text,
      width: 'label',
      height: 'label',
      padding: `${16 * f}px`,
      'background-color': 'data(color)',
      'border-width': f,
      'border-color': COLOR.muted,
    },
  },
  {
    selector: 'node.external',
    style: {
      'background-color': '#FFFFFF',
      'border-style': 'dashed',
      'border-color': COLOR.border,
      color: COLOR.muted,
      'font-style': 'italic',
    },
  },
  // Islands view: every class drawn alike, a border in its family's hue; a tree line, not the box, says which
  // classes are subclasses, and of which.
  { selector: 'node.family-member', style: { 'border-width': 1.5 * f, 'border-color': 'data(dark)' } },
  // Past the first 30 families, a double border tells the next 30 apart.
  { selector: 'node.family-member.double', style: { 'border-style': 'double', 'border-width': 4.5 * f } },
  // A class with a file is widened for its icon, its label moved right to make room.
  {
    selector: 'node[icon]',
    style: {
      // Its width at scale 1, from `measureIconBoxes`, times `f`.
      width: `mapData(${widthKey(text)}Width, 0, 10000, 0, ${10000 * f})`,
      'text-margin-x': (ICON.room * f) / 2,
    },
  },
  {
    selector: 'node[icon], node[texture]',
    style: {
      'background-image': (node: NodeSingular) =>
        `${node.data('texture') ?? NO_IMAGE} ${node.data('icon') ?? NO_IMAGE}` as never,
      'background-fit': 'none none' as never,
      'background-clip': 'node none' as never,
      // The stripes grow with the graph, so they stay as visible as its texts.
      'background-width': `${TEXTURE_TILE.width * f}px ${ICON.size * f}px` as never,
      // From the box's left edge, about as far as from its top.
      'background-position-x': `50% ${ICON.inset * f}px` as never,
      ...imageSize(f, text.properties),
    },
  },
  ...(text.colourTab ? colourTabStyle(f, widthKey(text), text.properties) : []),
  // An island's frame shows only while hovered.
  {
    selector: 'node.island',
    style: {
      shape: 'round-rectangle',
      'background-color': '#FFFFFF',
      'background-opacity': 0,
      'border-width': 1.5 * f,
      'border-style': 'dashed',
      'border-color': '#CBD5E1',
      'border-opacity': 0,
      padding: `${ISLAND_PADDING * f}px`,
      'text-valign': 'top',
      'text-halign': 'center',
      'font-family': FONT.labels,
      'font-size': 14 * f,
      'font-weight': 500,
      'font-style': 'normal',
      color: '#334155',
      'text-margin-y': -6 * f,
    },
  },
  // A family's frame lies over the links that only pass it, hiding them in a solid tint; its classes, the links to
  // them and every label lie over the frame, so a link to a class of the family still reaches it.
  {
    selector: 'node.family',
    style: {
      shape: 'round-rectangle',
      'background-color': 'data(tint)',
      'border-width': f,
      'border-color': 'data(dark)',
      'border-opacity': 0.25,
      padding: `${12 * f}px`,
      'z-compound-depth': 'top',
      'z-index-compare': 'manual',
      'z-index': 1,
    },
  },
  ...(text.colourTab ? colourTabFrames : []),
  // Subclass lines off: none drawn.
  ...(text.treeLines ? [] : [{ selector: 'edge.tree', style: { display: 'none' as const } }]),
  {
    selector: 'edge.family-link',
    style: { 'z-compound-depth': 'top', 'z-index-compare': 'manual', 'z-index': 2 },
  },
  {
    selector: 'node.family-member',
    style: { 'z-compound-depth': 'top', 'z-index-compare': 'manual', 'z-index': 3 },
  },
  { selector: 'node.island.hovered', style: { 'background-opacity': 0.6, 'border-opacity': 1 } },
  // A lone island, or one of a single class, is only there for the layout: no frame, not even hovered, and clicks go
  // through to the background.
  {
    selector: 'node.island.alone',
    style: { 'background-opacity': 0, 'border-width': 0, padding: '0px', events: 'no' },
  },
  { selector: 'node.main', style: { 'border-width': 2 * f, 'border-color': COLOR.text } },
  { selector: 'node.selected', style: { 'border-width': 3 * f, 'border-color': COLOR.primary } },
  { selector: 'node:active', style: { 'overlay-opacity': 0.08, 'overlay-color': COLOR.primary } },
  {
    selector: 'edge',
    style: {
      width: 1.2 * f,
      'curve-style': 'bezier',
      'line-color': COLOR.line,
      'target-arrow-shape': 'triangle',
      'target-arrow-color': COLOR.line,
      'arrow-scale': 0.8 * f,
      label: LABEL_DATA[text.labels],
      'text-wrap': 'wrap',
      'text-max-width': '1000px',
      'font-family': text.labels === 'names' ? FONT.names : FONT.labels,
      // Link labels close to class names in size, so a property reads as easily as the classes it joins.
      'font-size': LINK_FONT_SIZE * f,
      color: COLOR.text,
      'text-rotation': text.levelLabels ? 'none' : 'autorotate',
      // A label hides the line behind it; the room on its sides is in its text, see `withLabelsOnTop`.
      'text-background-color': '#F9FAFB',
      'text-background-opacity': 1,
      'text-background-padding': `${f}px`,
      // Labels give way when zoomed out, so a big model stays readable.
      'min-zoomed-font-size': 7,
    },
  },
  // Each link is drawn twice: its line without a label, then above every line and family frame its label on an
  // unseen line.
  { selector: 'edge[^labelOf]', style: { label: '' } },
  {
    selector: 'edge.label-only',
    style: {
      'line-opacity': 0,
      'target-arrow-shape': 'none',
      'z-compound-depth': 'top',
      'z-index-compare': 'manual',
      'z-index': 2,
    },
  },
  // A label slid along its link, clear of the others; see `separateLabels`.
  {
    selector: 'edge.label-only[shiftX]',
    style: { 'text-margin-x': 'data(shiftX)' as never, 'text-margin-y': 'data(shiftY)' as never },
  },
  // A class's link to itself: a loop off the box's right side, wide enough for its label beside it.
  {
    selector: 'edge:loop',
    style: {
      'loop-direction': '90deg',
      'loop-sweep': '-50deg',
      'control-point-step-size': 76 * f,
      // Level, in the column beside the loops; turned along the loop, it would stand on end.
      'text-rotation': 'none',
    },
  },
  // A link that would pass through a class's box bends round it; see `routeEdges`.
  {
    selector: 'edge[bend]',
    style: {
      'curve-style': 'unbundled-bezier',
      'control-point-distances': 'data(bend)' as never,
      'control-point-weights': 'data(weight)' as never,
    },
  },
  {
    selector: 'edge.highlighted, edge.same-property',
    style: { width: 2 * f, 'line-color': COLOR.primary, 'target-arrow-color': COLOR.primary, color: COLOR.primary },
  },
  // A search: what it found is outlined or drawn bold, what lies away from it fades; see `searchGraph`.
  {
    selector: 'node.search-hit',
    style: {
      'underlay-color': COLOR.primary,
      'underlay-opacity': 0.25,
      'underlay-padding': 5 * f,
      'underlay-shape': 'round-rectangle',
    },
  },
  {
    selector: 'edge.search-hit',
    style: { width: 2.4 * f, 'line-color': COLOR.primary, 'target-arrow-color': COLOR.primary, color: COLOR.primary },
  },
  { selector: '.faded', style: { opacity: SEARCH_FADE } },
  // The search result gone through: the one class or link the graph is narrowed to, in the same blue as an open
  // panel's class, drawn stronger; see `picked`.
  {
    selector: 'node.picked',
    style: {
      'border-width': 3 * f,
      'border-color': COLOR.primary,
      'underlay-color': COLOR.primary,
      'underlay-opacity': 0.3,
      'underlay-padding': 6 * f,
      'underlay-shape': 'round-rectangle',
      opacity: 1,
    },
  },
  {
    selector: 'edge.picked',
    style: {
      width: 3.2 * f,
      'line-color': COLOR.primary,
      'target-arrow-color': COLOR.primary,
      color: COLOR.primary,
      opacity: 1,
    },
  },
  // A tree line, from a parent down to its subclass: elbowed, in the family's dark shade, no arrow, no label, not
  // clickable; over the family's frame, under its classes.
  {
    selector: 'edge.tree',
    style: {
      'curve-style': 'taxi',
      'taxi-direction': 'downward',
      'taxi-turn': '50%',
      width: 1.6 * f,
      'line-color': 'data(dark)',
      'target-arrow-shape': 'none',
      'source-arrow-shape': 'none',
      label: '',
      events: 'no',
      'z-compound-depth': 'top',
      'z-index-compare': 'manual',
      'z-index': 2,
    },
  },
  // Islands off: no frame, even hovered, and the pointer goes through them, so they neither show nor move.
  ...(text.islands
    ? []
    : [{ selector: 'node.island', style: { 'background-opacity': 0, 'border-opacity': 0, events: 'no' as const } }]),
];

/**
 * The data model as an interactive graph, drawn with Cytoscape.js (loaded only when the graph is shown): a node per
 * class, labelled arrows for the links, a choice of layouts, dragging, zooming and panning.
 */
@Component({
  selector: 'app-ontology-graph',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [MatIcon, MatProgressSpinner, TranslatePipe],
  template: `
    @let t = 'pages.dataBrowser.dataModelMap';
    @let i = 'pages.ontologyMap.islands';
    <div #canvas class="canvas" data-cy="ontology-graph" [class.hidden]="!laidOut()"></div>
    @if (linksHint(); as hint) {
      <div class="links-hint" role="tooltip" [style.left.px]="hint.x" [style.top.px]="hint.y">
        {{ 'pages.ontologyMap.expandLinks' | translate: { count: hint.count } }}
      </div>
    }
    @if (isEmpty()) {
      <!-- Nothing to lay out, so no layout ever settles: said instead of an endless spinner. -->
      <p class="empty" data-cy="ontology-graph-empty">{{ emptyText() | translate }}</p>
    } @else if (!laidOut() && !failed()) {
      <mat-progress-spinner class="laying-out" mode="indeterminate" diameter="32" />
    }
    @if (failed()) {
      <p class="failed">{{ 'pages.ontologyMap.graphFailed' | translate }}</p>
    }
    @if (islandsLegend(); as legend) {
      <div #islandsLegend class="islands-legend" role="region" [attr.aria-label]="i + '.legend' | translate">
        <span class="legend-title">{{ i + '.legend' | translate }}</span>
        @if (legend.shapes) {
          <span class="divider"></span>
        }
        @if (legend.families && treeLines()) {
          <span class="shape"
            ><svg class="tree-line" width="22" height="12" aria-hidden="true">
              <path d="M4 0V6H18V12" fill="none" stroke="currentColor" stroke-width="1.6" /></svg
            >{{ i + '.subclass' | translate }}</span
          >
        }
        @if (legend.other) {
          <span class="shape"
            ><span class="shape-box other"></span>{{ 'pages.ontologyMap.legendDashed' | translate }}</span
          >
        }
        @if (legend.link) {
          <span class="shape">
            <svg width="22" height="8" viewBox="0 0 28 8" aria-hidden="true">
              <path class="legend-line" d="M 0 4 L 22 4" />
              <path class="arrowhead" d="M 21 1 L 27 4 L 21 7 Z" />
            </svg>
            {{ i + '.link' | translate }}
          </span>
        }
        @if (legend.files.length) {
          <span class="divider"></span>
          @for (file of legend.files; track file.representation) {
            <span class="file"
              ><span class="file-icon"
                ><mat-icon>{{ file.icon }}</mat-icon></span
              >{{ i + '.fileKinds.' + file.representation | translate }}</span
            >
          }
        }
      </div>
    } @else if (!isEmpty()) {
      <!-- With no class drawn, there is nothing for a legend to explain. -->
      <div class="legend" aria-hidden="true">
        <span class="legend-item">
          <svg width="28" height="8" viewBox="0 0 28 8">
            <path class="legend-line" d="M 0 4 L 22 4" />
            <path class="arrowhead" d="M 21 1 L 27 4 L 21 7 Z" />
          </svg>
          {{ t + '.legendLink' | translate }}
        </span>
        <span class="legend-item"
          ><span class="legend-dashed"></span>{{ 'pages.ontologyMap.legendDashed' | translate }}</span
        >
      </div>
    }
  `,
  styleUrl: './ontology-graph.component.css',
})
export class OntologyGraphComponent {
  /** The data model to draw. */
  readonly graph = input.required<DataModelGraph>();
  /** Whether the data model has no class to draw. */
  readonly isEmpty = computed(() => this.graph().nodes.length === 0);
  /** The translation key said when there is no class to draw: the data model has none, or the filter left none. */
  readonly emptyText = input('pages.ontologyMap.graphEmpty');
  /** IRI of the class to outline, if any. */
  readonly selectedIri = input<string | undefined>(undefined);
  /** Colour per class, from the whole data model so a filter keeps them; see `familyColors`. */
  readonly colors = input.required<Map<string, string>>();
  /** How big boxes, text and lines are drawn. */
  readonly size = input<GraphSize>('normal');
  /** Whether link labels are drawn level, rather than along their line. */
  readonly levelLabels = input(false);
  /** Whether classes and links are written with their labels, their names, or both. */
  readonly labels = input<GraphLabels>('labels');
  /** Whether an island shows its frame while hovered, and can be dragged, moving its classes. */
  readonly islands = input(true);
  /** Whether a family's colour is a tab at the left of white boxes, rather than the boxes' fill; see `colourTabStyle`. */
  readonly colourTab = input(false);
  /** Whether a line joins each parent to its subclasses, as in a family tree. */
  readonly treeLines = input(true);
  /** Whether each class box lists its properties under its name, as the Data models tab shows a class. */
  readonly showProperties = input(false);
  /** A property to highlight every link of, such as one hovered in the class panel. */
  readonly highlightedProperty = input<string | undefined>(undefined);
  /** A class, or a property's links, picked out in orange, as the search's results are gone through. */
  readonly picked = input<{ kind: 'class' | 'property'; iri: string } | undefined>(undefined);
  /**
   * How wide a panel lying over the right of the graph is, in px, at most half the box. Without `fullWidth`, the model
   * is laid out and fitted left of it, open or not, so opening it moves nothing. With `fullWidth`, it is 0 while no
   * panel is open; see `fullWidth`.
   */
  readonly covered = input(0);
  /**
   * Whether the model is laid out and fitted over the whole box: an open panel covers its right, and the graph pans
   * sideways only to bring `panelFocus` out from under it; see `_keepInView`.
   */
  readonly fullWidth = input(false);
  /**
   * Whether the graph keeps its layout, places and view, for when it shows the same classes again, as after a visit to
   * another tab; only in memory, so reloading the page lays it out afresh. The diagram's, not a copy drawn to export.
   */
  readonly remember = input(false);
  /**
   * Whether other classes, as after a filter, are shown where they were last placed rather than laid out anew, so the
   * classes still shown do not move; see `_place`. `rearrange` lays them out anew.
   */
  readonly keepPlaces = input(false);
  /** What the open panel is about, a class or a link property, kept clear of the panel. */
  readonly panelFocus = input<{ kind: 'class' | 'property'; iri: string } | undefined>(undefined);
  /** Label for knora-api's "any resource" node, in the current language. */
  readonly anyResourceLabel = input('Any resource');
  /** The word after the count on a link standing for several, as in "5 links", in the current language. */
  readonly linksLabel = input('links');
  /** The family of every class of the data model, for the Islands view; see `classFamilies`. */
  readonly families = input<Map<string, ClassFamily> | undefined>(undefined);
  /** A search to show: what it found stands out, what lies away from it fades. Nothing found, nothing fades. */
  readonly search = input<GraphSearch | undefined>(undefined);

  /** A class of this project was clicked; emits its IRI. */
  readonly classSelected = output<string>();
  /** A class of this data model was double-clicked; emits its IRI, to show it with the classes it is linked with. */
  readonly classFiltered = output<string>();
  /** A link was clicked; emits its property IRI. */
  readonly propertySelected = output<string>();
  /** The background, not a class or a link, was clicked. */
  readonly backgroundClicked = output<void>();

  private readonly _translate = inject(TranslateService);
  private readonly _breakpoints = inject(BreakpointObserver);
  /** How much smaller than chosen the names are drawn on the screen's breakpoint. */
  private readonly _screenScale = toSignal(
    this._breakpoints.observe(SCREEN_QUERIES).pipe(map(() => this._screenScaleNow())),
    { initialValue: this._screenScaleNow() }
  );
  private readonly _canvas = viewChild.required<ElementRef<HTMLElement>>('canvas');
  private readonly _cy = signal<Core | undefined>(undefined);
  readonly failed = signal(false);
  private readonly _hoveredProperty = signal<string | undefined>(undefined);
  /** Whether the user moved classes since the last layout. */
  private _dragged = false;
  /** Whether the layout shown was kept from before, rather than made; see `remember`. */
  private _restored = false;
  /** The classes and links last laid out, to tell a new model from the same one handed over again. */
  private _shown = '';
  /**
   * Where each class was last shown, with the scale and texts it was drawn at, also once a filter hides it; see
   * `_place`.
   */
  private readonly _places = new Map<string, PlacedClass>();
  /** The Cytoscape factory, once loaded, for layouts run apart from the graph shown. */
  private _cytoscape?: CytoscapeFactory;
  /** How much bigger than at scale 1 boxes, text and lines are drawn; see `graphScale`. */
  private _scale = 1;
  /** Whether the graph is laid out for good and shown; see `_revealWhenSettled`. */
  readonly laidOut = signal(false);
  private _reveal?: ReturnType<typeof setTimeout>;
  /** Whether the canvas's box has had its first size; see the constructor's `ResizeObserver`. */
  private _sized = false;
  /** How far, in screen px, the graph was panned sideways to keep the panel's focus in view; undone on closing. */
  private _panned = 0;

  private readonly _counts = computed(() => linkCounts(this.graph()));
  private readonly _islands = computed(() => {
    const families = this.families();
    if (!families) return undefined;
    return { families };
  });
  private readonly _elements = computed(() =>
    toGraphElements(this.graph(), {
      colors: this.colors(),
      mainIri: mainClass(this._counts())?.id,
      selectedIri: this.selectedIri(),
      anyResourceLabel: this.anyResourceLabel(),
      linksLabel: this.linksLabel(),
      islands: this._islands(),
      expanded: this._expanded(),
    })
  );
  /** The pairs of classes whose many links the user opened, one by one; see `expandLinks`. */
  private readonly _expanded = signal<ReadonlySet<string>>(new Set());
  /** Counts the links replaced in place, so what marks links marks the new ones too. */
  private readonly _linksChanged = signal(0);
  /** The hint over a link standing for several, where the pointer is: how many it stands for. */
  readonly linksHint = signal<{ x: number; y: number; count: number } | undefined>(undefined);

  private readonly _legend = viewChild<ElementRef<HTMLElement>>('islandsLegend');

  /**
   * What the Islands view's legend lists, only what the classes shown need: parent and subclass when a subclass is
   * shown, other data models when a class of one is, links when there are any, and the kinds of file the classes
   * carry. None when nothing needs telling.
   */
  readonly islandsLegend = computed(() => {
    const islands = this._islands();
    if (!islands) return undefined;
    const graph = this.graph();
    const files = new Set(graph.nodes.map(node => node.representationClass));
    const legend = {
      families: graph.nodes.some(node => islands.families.get(node.id)?.sub),
      other: graph.nodes.some(node => node.kind !== 'class'),
      link: graph.edges.some(edge => edge.kind === 'link' && edge.source !== edge.target),
      files: FILE_KINDS.filter(kind => files.has(kind.representation)),
    };
    const shapes = legend.families || legend.other || legend.link;
    return shapes || legend.files.length ? { ...legend, shapes } : undefined;
  });
  /** Classes of the data model the user may open and filter on. */
  private readonly _navigable = computed(
    () =>
      new Set(
        this.graph()
          .nodes.filter(node => node.navigable && node.kind === 'class')
          .map(node => node.id)
      )
  );
  /** Classes whose panel opens on a click: the data model's, and those of other data models; not "Any resource". */
  private readonly _openable = computed(
    () =>
      new Set(
        this.graph()
          .nodes.filter(node => (node.kind === 'class' ? node.navigable : node.id !== Constants.Resource))
          .map(node => node.id)
      )
  );

  constructor() {
    const destroyRef = inject(DestroyRef);
    afterNextRender(async () => {
      try {
        const { default: cytoscape } = await import('cytoscape');
        this._cytoscape = cytoscape as unknown as CytoscapeFactory;
        const cy = cytoscape({
          container: this._canvas().nativeElement,
          style: this._style(1),
          minZoom: 0.05,
          maxZoom: 3,
          wheelSensitivity: 0.3,
        });
        withItalicNames(cy, () => untracked(() => this.labels()) === 'both');
        cy.on('tap', event => {
          if (event.target === cy) this.backgroundClicked.emit();
        });
        cy.on('tap', 'node', event => {
          const id = event.target.id();
          if (this._openable().has(id)) this.classSelected.emit(id);
        });
        cy.on('dbltap', 'node', event => {
          const id = event.target.id();
          if (this._navigable().has(id)) this.classFiltered.emit(id);
        });
        cy.on('tap', 'edge.link', event => this.propertySelected.emit(event.target.data('property')));
        // A link standing for several opens into them, one by one, in place.
        cy.on('tap', 'edge.links', event => {
          this.linksHint.set(undefined);
          this._expandLinks(cy, event.target.source().id(), event.target.target().id());
        });
        // Links follow a dragged class as they will lie once it is dropped: routed round the boxes, a few times a
        // second, and once more on the drop, the same way. Only the links the drag reaches are routed again: those
        // of the class, and those passing where it was or is, which may bend or straighten.
        let reached = new Set<string>();
        const reach = (node: NodeSingular) => {
          const margin = BASE_FONT_SIZE * this._scale;
          const at = node.boundingBox({ includeLabels: false });
          const box = { x1: at.x1 - margin, y1: at.y1 - margin, x2: at.x2 + margin, y2: at.y2 + margin };
          cy.edges('[^labelOf][^tree]').forEach(edge => {
            const line = edge.boundingBox({ includeLabels: false });
            const near = line.x2 > box.x1 && line.x1 < box.x2 && line.y2 > box.y1 && line.y1 < box.y2;
            if (near || edge.source().same(node) || edge.target().same(node)) reached.add(edge.id());
          });
        };
        let routing: ReturnType<typeof setTimeout> | undefined;
        let routed = 0;
        const route = () => {
          routing = undefined;
          routed = performance.now();
          this._route(cy, reached);
        };
        cy.on('grab', 'node', event => {
          reached = new Set();
          reach(event.target);
        });
        cy.on('drag', 'node', event => {
          reach(event.target);
          routing ??= setTimeout(route, Math.max(0, DRAG_ROUTE_MS - (performance.now() - routed)));
        });
        cy.on('dragfree', 'node', event => {
          this._dragged = true;
          clearTimeout(routing);
          reach(event.target);
          route();
        });
        // Hovering a class highlights its links; a class that opens on click shows a link's pointer.
        const container = this._canvas().nativeElement;
        cy.on('mouseover', 'node', event => {
          event.target.connectedEdges().addClass('highlighted');
          event.target.ancestors('.island').union(event.target.filter('.island')).addClass('hovered');
          if (this._openable().has(event.target.id())) container.style.cursor = 'pointer';
          // An island drags, with its classes; it only gets the pointer while islands are on.
          else if (event.target.is('.island')) container.style.cursor = 'grab';
        });
        cy.on('grab', 'node.island', () => (container.style.cursor = 'grabbing'));
        cy.on('free', 'node.island', () => (container.style.cursor = 'grab'));
        cy.on('mouseout', 'node', event => {
          event.target.connectedEdges().removeClass('highlighted');
          cy.nodes('.island.hovered').removeClass('hovered');
          container.style.cursor = '';
        });
        // Hovering a link highlights every link through the same property, wherever it is used; a click opens it.
        cy.on('mouseover', 'edge', event => {
          if (event.target.hasClass('links')) {
            const at = event.renderedPosition;
            this.linksHint.set({ x: at.x, y: at.y, count: event.target.data('count') });
          }
          this._hoveredProperty.set(event.target.data('property'));
          event.target.source().ancestors('.island').addClass('hovered');
          container.style.cursor = 'pointer';
        });
        cy.on('mouseout', 'edge', () => {
          this.linksHint.set(undefined);
          this._hoveredProperty.set(undefined);
          cy.nodes('.island.hovered').removeClass('hovered');
          container.style.cursor = '';
        });
        // The canvas follows its box, which settles after the page first renders and narrows when the class panel
        // opens beside it. While the box settles, each size lays the classes out again over it, unless they are a
        // layout kept from before, whose view stands. Once shown, the layout stays: a new size only fits it.
        let frame = 0;
        const observer = new ResizeObserver(() => {
          cancelAnimationFrame(frame);
          frame = requestAnimationFrame(() => {
            const first = !this._sized;
            this._sized = true;
            cy.resize();
            if (first && this._restore(cy)) return;
            if (this._restored && !this.laidOut()) return;
            if (this._dragged || this.laidOut()) {
              this._fit(cy);
            } else {
              this._arrange(cy);
            }
          });
        });
        observer.observe(this._canvas().nativeElement);
        destroyRef.onDestroy(() => {
          this._keep(cy);
          cancelAnimationFrame(frame);
          clearTimeout(routing);
          clearTimeout(this._reveal);
          observer.disconnect();
          cy.destroy();
        });
        this._cy.set(cy);
      } catch (error) {
        console.error('Error loading the graph view:', error);
        this.failed.set(true);
      }
    });

    // Other classes or links replace every element and, unless `keepPlaces` finds them all a place, lay them out
    // again; a new outline only restyles. The same classes and links, handed over again, change nothing: places the
    // user dragged and the view stay.
    effect(() => {
      const cy = this._cy();
      const graph = this.graph();
      if (!cy) return;
      // Labels count too, so a class renamed in the edit dialog is drawn with its new name.
      const shown = `${graph.nodes.map(node => `${node.id}\t${node.label}`).join(' ')} ${graph.edges.map(edgeKey).join(' ')}`;
      if (shown === this._shown) return;
      // The layout left is kept, to come back to: the classes shown before another filter, say. Both read the classes
      // still drawn, so they come before the elements are replaced.
      untracked(() => this._keep(cy));
      untracked(() => this._notePlaces(cy));
      this._shown = shown;
      // Other classes: their links are grouped again.
      this._expanded.set(new Set());
      cy.elements().remove();
      cy.add(withLabelsOnTop(untracked(() => this._elements())));
      measureIconBoxes(cy);
      // Before the box has its size, the first size lays them out; laid out now, they would be again then. Places come
      // first, so classes stay where the user left them, over a layout kept from before for the same classes.
      if (this._sized) untracked(() => this._place(cy) || this._restore(cy) || this._arrange(cy));
    });
    effect(() => {
      const cy = this._cy();
      const property = this._hoveredProperty() ?? this.highlightedProperty();
      if (!cy) return;
      cy.edges().removeClass('same-property');
      if (property)
        cy.edges()
          .filter(edge => edge.data('property') === property)
          .addClass('same-property');
    });
    // A new size only grows or shrinks text, boxes and lines, by as much as the text size changes: every class stays
    // where it is, and the view too; only the links are routed again round the new boxes. The size the graph starts
    // with is already the one it is laid out at.
    // A screen crossing a breakpoint does the same.
    let textShown = untracked(() => this._textSize());
    effect(() => {
      const cy = this._cy();
      const text = GRAPH_TEXT_SIZE[this.size()] * this._screenScale();
      if (!cy || text === textShown) return;
      const ratio = text / textShown;
      textShown = text;
      untracked(() => this._grow(cy, ratio));
    });
    // New texts restyle in place: classes stay where they are, their boxes fitting the new texts, and the labels clear
    // of each other again.
    effect(() => {
      const cy = this._cy();
      const text = {
        levelLabels: this.levelLabels(),
        labels: this.labels(),
        islands: this.islands(),
        colourTab: this.colourTab(),
        treeLines: this.treeLines(),
        properties: this.showProperties(),
      };
      if (!cy) return;
      cy.style(styleFor(this._scale, text));
      separateLabels(cy, this._scale);
    });
    effect(() => {
      const cy = this._cy();
      const picked = this.picked();
      this.graph();
      if (!cy) return;
      cy.batch(() => {
        cy.elements().removeClass('picked');
        if (picked?.kind === 'class') cy.getElementById(picked.iri).addClass('picked');
        if (picked?.kind === 'property')
          cy.edges()
            .filter(edge => edge.data('property') === picked.iri)
            .addClass('picked');
      });
    });
    // Over the whole width or left of the panel's place: the classes are spread over the new room again, or, once
    // dragged, only fitted in it.
    let fullWidthShown = untracked(() => this.fullWidth());
    effect(() => {
      const cy = this._cy();
      const fullWidth = this.fullWidth();
      if (!cy || fullWidth === fullWidthShown) return;
      fullWidthShown = fullWidth;
      untracked(() => (this._dragged || this.laidOut() ? this._fit(cy) : this._arrange(cy)));
    });
    // Listing the properties in the boxes, or no longer, changes their size by far: the classes are laid out again,
    // dragged places forgotten, as they would overlap.
    let propertiesShown = untracked(() => this.showProperties());
    effect(() => {
      const cy = this._cy();
      const properties = this.showProperties();
      if (!cy || properties === propertiesShown) return;
      propertiesShown = properties;
      untracked(() => this._arrange(cy));
    });
    // Opening a panel, or showing another class or link in it, pans the graph sideways only when what it is about lies
    // under it; closing it pans back. Before the graph is shown, fitting it does the same, without the motion.
    effect(() => {
      const cy = this._cy();
      this.covered();
      this.panelFocus();
      if (!cy || !this.laidOut()) return;
      untracked(() => this._keepInView(cy, true));
    });
    effect(() => {
      const cy = this._cy();
      const selected = this.selectedIri();
      if (!cy) return;
      cy.nodes().removeClass('selected');
      if (selected) cy.getElementById(selected).addClass('selected');
    });
    // Run after the classes and links are replaced, which drops their marks, so it reads the graph too.
    effect(() => {
      const cy = this._cy();
      const search = this.search();
      this.graph();
      this._linksChanged();
      if (!cy) return;
      cy.batch(() => {
        cy.elements().removeClass('faded search-hit');
        if (!search || (!search.hitClasses.size && !search.hitLinks.size)) return;
        const classes = cy.nodes().not('.island, .family');
        classes.filter(node => search.hitClasses.has(node.id())).addClass('search-hit');
        classes.filter(node => !search.classes.has(node.id())).addClass('faded');
        // A label is drawn on a copy of its link; see `withLabelsOnTop`.
        // A link opened from several is found as the one that stood for them; see `_expandLinks`.
        const linkOf = (edge: EdgeSingular) =>
          (edge.data('merged') as string | undefined) ??
          (edge.data('labelOf') ? cy.getElementById(edge.data('labelOf')).data('merged') : undefined) ??
          (edge.data('labelOf') as string | undefined) ??
          edge.id();
        cy.edges()
          .filter(edge => search.hitLinks.has(linkOf(edge)))
          .addClass('search-hit');
        cy.edges()
          .filter(edge => !search.links.has(linkOf(edge)))
          .addClass('faded');
        // A family's frame fades with all its classes; faded, it would fade them twice, so its children stay as set.
        cy.nodes('.family')
          .filter(family => family.children().not('.faded').empty())
          .forEach(family => {
            family.children().removeClass('faded');
            family.addClass('faded');
          });
      });
    });
  }

  /**
   * Draws the links from `source` to `target`, which one link stood for, one by one in its place: routed round the
   * boxes and their labels slid clear, every class where it is.
   */
  private _expandLinks(cy: Core, source: string, target: string): void {
    const pair = `${source}\n${target}`;
    if (this._expanded().has(pair)) return;
    this._expanded.update(pairs => new Set([...pairs, pair]));
    const between = (edge: { data: Record<string, unknown> }) =>
      edge.data['source'] === source && edge.data['target'] === target && !edge.data['tree'];
    const links = withLabelsOnTop(
      untracked(() => this._elements()).filter(element => element.group === 'edges' && between(element))
    );
    cy.batch(() => {
      cy.edges()
        .filter(edge => edge.source().id() === source && edge.target().id() === target && !edge.data('tree'))
        .remove();
      cy.add(links);
    });
    this._route(cy, new Set(links.map(link => link.data.id as string)));
    this._linksChanged.update(n => n + 1);
  }

  /** Draws text, boxes and lines `ratio` times as big, every class where it is; the links routed round the new boxes. */
  private _grow(cy: Core, ratio: number): void {
    if (cy.elements().empty() || !Number.isFinite(ratio) || ratio <= 0) return;
    this._scale *= ratio;
    cy.style(this._style(this._scale));
    this._route(cy);
  }

  /**
   * Lays the classes out over the whole box and fits them in it; dragged places are forgotten, and so are the places
   * of classes a filter hides, which belong to the layout replaced; see `_place`.
   */
  private _arrange(cy: Core): void {
    if (cy.elements().empty()) return;
    this._places.clear();
    // Lay out at scale 1, so the scale changes how big things are drawn, not how far apart they are.
    cy.style(this._style(1));
    arrangeIslands(cy, this._cytoscape!, 1, this._aspect(cy), this._labelWidth());
    this._dragged = false;
    this._restored = false;
    this._rescale(cy);
  }

  /** What `_keep` keeps the layout under: the classes and links shown, and the texts and size they are drawn with. */
  private _layoutKey(): string {
    return [this._shown, this._drawKey()].join('|');
  }

  /** The texts and size classes are drawn with, which set how big their boxes are. */
  private _drawKey(): string {
    return untracked(() =>
      [this.size(), this._screenScale(), this.labels(), this.levelLabels(), this.showProperties()].join('|')
    );
  }

  /** Notes where the classes shown are, for `_place`; once laid out, as before that they have no place yet. */
  private _notePlaces(cy: Core): void {
    if (!this.laidOut()) return;
    const key = this._drawKey();
    cy.nodes()
      .filter(node => !node.isParent())
      .forEach(node => {
        this._places.set(node.id(), { ...node.position(), scale: this._scale, key });
      });
  }

  /**
   * With `keepPlaces`, shows the classes where they were last shown, so those still shown after a filter stay where
   * they are, and those it brings back come back where they were; then fits them in the box. Places last as long as
   * the layout they were taken from: `_arrange` and `_restore` forget them. `false`, leaving them to be laid out, when
   * one has no place, was placed with other texts or at another scale, or would overlap another, as after moving a
   * class where a hidden one was. It moves the classes before it can tell an overlap, so `false` must be followed by
   * `_restore` or `_arrange`.
   */
  private _place(cy: Core): boolean {
    if (!untracked(() => this.keepPlaces()) || !this.laidOut()) return false;
    const classes = cy.nodes(':childless').toArray();
    const key = this._drawKey();
    const places: PlacedClass[] = [];
    for (const node of classes) {
      const place = this._places.get(node.id());
      if (!place || place.key !== key || place.scale !== (places[0]?.scale ?? place.scale)) return false;
      places.push(place);
    }
    if (!places.length) return false;
    const scale = places[0].scale;
    this._scale = scale;
    cy.style(this._style(scale));
    cy.batch(() => classes.forEach((node, i) => node.position({ x: places[i].x, y: places[i].y })));
    if (overlapping(classes)) return false;
    this._route(cy);
    this._restored = false;
    this._fit(cy);
    return true;
  }

  /** Keeps the layout shown, places, scale and view, in memory for `_restore`; see `remember`. */
  private _keep(cy: Core): void {
    if (!untracked(() => this.remember()) || !this.laidOut() || cy.elements().empty()) return;
    const positions = new Map<string, { x: number; y: number }>();
    cy.nodes()
      .filter(node => !node.isParent())
      .forEach(node => {
        positions.set(node.id(), { ...node.position() });
      });
    KEPT_LAYOUTS.set(
      untracked(() => this._layoutKey()),
      {
        positions,
        scale: this._scale,
        zoom: cy.zoom(),
        // Without the sideways pan made for the panel, which is made again for it if it is open.
        pan: { x: cy.pan().x - this._panned, y: cy.pan().y },
        dragged: this._dragged,
      }
    );
  }

  /** Shows the layout kept for the classes shown, if any, as it was left; `false` without one. */
  private _restore(cy: Core): boolean {
    if (!untracked(() => this.remember())) return false;
    const kept = KEPT_LAYOUTS.get(untracked(() => this._layoutKey()));
    const classes = cy.nodes().filter(node => !node.isParent());
    if (!kept || classes.toArray().some(node => !kept.positions.has(node.id()))) return false;
    this._scale = kept.scale;
    cy.style(this._style(kept.scale));
    cy.batch(() =>
      cy
        .nodes()
        .filter(node => !node.isParent())
        .forEach(node => {
          node.position(kept.positions.get(node.id())!);
        })
    );
    this._route(cy);
    cy.stop(true, false);
    cy.viewport({ zoom: kept.zoom, pan: kept.pan });
    this._panned = 0;
    this._keepInView(cy, false);
    this._dragged = kept.dragged;
    this._restored = true;
    // Places of hidden classes belong to the layout replaced; see `_place`.
    this._places.clear();
    this._revealWhenSettled();
    return true;
  }

  /**
   * Scales boxes, text and lines so class names read at the chosen size once the model is fitted: a model of many
   * classes, fitted at a low zoom, is drawn bigger. Bigger boxes widen the model, so the scale is measured twice.
   * Then the whole model is fitted in the room, however big.
   */
  private _rescale(cy: Core): void {
    if (cy.elements().empty()) return;
    const textSize = this._textSize();
    this._scale = 1;
    for (let pass = 0; pass < 2; pass++) {
      cy.style(this._style(this._scale));
      cy.fit(undefined, FIT_PADDING);
      this._scale = graphScale(textSize, cy.zoom());
    }
    cy.style(this._style(this._scale));
    // Islands are laid out again with the boxes as drawn, so families and classes stay clear of each other.
    if (this._cytoscape) {
      arrangeIslands(cy, this._cytoscape, this._scale, this._aspect(cy), this._labelWidth(), true);
    }
    this._spread(cy);
    this._route(cy);
    // The whole model, always, over the whole box: a big one with small names, zoomed in to read.
    this._fit(cy);
    this._revealWhenSettled();
  }

  /**
   * Shows the graph once it is laid out for good: on load it is laid out several times, as the classes arrive and the
   * box settles, so it is shown only once no layout has followed for a moment.
   */
  private _revealWhenSettled(): void {
    if (this.laidOut()) return;
    clearTimeout(this._reveal);
    this._reveal = setTimeout(() => this.laidOut.set(true), SETTLE_MS);
  }

  /**
   * Spreads the classes apart, across and down each on its own, so the model fills the box instead of leaving room
   * to spare on a side: the side the fit leaves empty, or both when names reach their chosen size before it fits.
   * Boxes and text keep their size, only the room between them grows. A family's classes move together.
   */
  private _spread(cy: Core): void {
    const screen = this._room(cy);
    const before = cy.elements().boundingBox({});
    // The zoom the model is fitted at, at most the one that draws names at the chosen size.
    const zoom = Math.min(this._textSize() / (BASE_FONT_SIZE * this._scale), screen.w / before.w, screen.h / before.h);
    const room = { w: screen.w / zoom, h: screen.h / zoom };
    const units = new Map<string, NodeSingular[]>();
    cy.nodes()
      .filter(node => !node.isParent())
      .forEach(node => {
        const family = node.parent().filter('.family');
        const key = family.nonempty() ? family.id() : node.id();
        units.set(key, [...(units.get(key) ?? []), node]);
      });
    if (units.size < 2) return;
    const centers = [...units.values()].map(nodes => ({
      nodes,
      x: nodes.reduce((sum, node) => sum + node.position('x'), 0) / nodes.length,
      y: nodes.reduce((sum, node) => sum + node.position('y'), 0) / nodes.length,
    }));
    const box = cy.elements().boundingBox({});
    const factor = (axis: 'x' | 'y', size: number, space: number) => {
      const values = centers.map(center => center[axis]);
      const span = Math.max(...values) - Math.min(...values);
      // The boxes at the edges take as much room as before; only the span between centres stretches.
      return span > 0 ? Math.min(MAX_SPREAD, Math.max(1, (space - (size - span)) / span)) : 1;
    };
    const fx = factor('x', box.w, room.w);
    const fy = factor('y', box.h, room.h);
    if (fx === 1 && fy === 1) return;
    const mid = { x: (box.x1 + box.x2) / 2, y: (box.y1 + box.y2) / 2 };
    for (const { nodes, x, y } of centers) {
      const dx = (x - mid.x) * (fx - 1);
      const dy = (y - mid.y) * (fy - 1);
      for (const node of nodes) node.position({ x: node.position('x') + dx, y: node.position('y') + dy });
    }
  }

  /**
   * How wide a link's label is drawn at scale 1: the widest of its label and its name, so the layout leaves room for
   * either, whichever the graph writes.
   */
  private _labelWidth(): LabelWidth {
    return edge =>
      Math.max(
        textWidth(edge.data('label') ?? '', `${LINK_FONT_SIZE}px ${FONT.labels}`),
        textWidth(edge.data('name') ?? '', `${LINK_FONT_SIZE}px ${FONT.names}`)
      );
  }

  /** Routes the links round the classes, then slides their labels clear of each other: all, or `only` those. */
  private _route(cy: Core, only?: ReadonlySet<string>): void {
    routeEdges(cy, this._scale, only);
    separateLabels(cy, this._scale, only);
  }

  /** The shape of the room the model is fitted in: its width over its height. */
  private _aspect(cy: Core): number {
    const room = this._room(cy);
    return room.h > 0 ? room.w / room.h : 16 / 9;
  }

  /**
   * The room the model is fitted in, in screen pixels: the box less its padding, the tools above, the legend below and,
   * without `fullWidth`, the panel's place on the right. With `fullWidth`, an open panel covers the model's right; see
   * `_keepInView`.
   */
  private _room(cy: Core): { x: number; y: number; w: number; h: number } {
    const legend = this._legend()?.nativeElement.offsetHeight ?? 0;
    const panel = untracked(() => this.fullWidth())
      ? 0
      : Math.min(
          untracked(() => this.covered()),
          cy.width() / 2
        );
    return {
      x: FIT_PADDING,
      y: TOOLBAR_ROOM,
      w: cy.width() - 2 * FIT_PADDING - panel,
      h: cy.height() - TOOLBAR_ROOM - FIT_PADDING - legend,
    };
  }

  /**
   * Pans the graph sideways, without zooming, so what the open panel is about lies left of it: a class with the
   * classes it is linked with, or every class a link property joins. The class itself comes first, then the left edge
   * of the rest, then its right edge. Nothing in view already, nothing moves. With no panel, the pan made for one is
   * undone.
   */
  private _keepInView(cy: Core, animate: boolean): void {
    const covered = Math.min(
      untracked(() => this.covered()),
      cy.width() / 2
    );
    const focus = untracked(() => this.panelFocus());
    let dx = -this._panned;
    if (untracked(() => this.fullWidth()) && covered > 0 && focus) {
      const right = cy.width() - covered - FIT_PADDING;
      const classes = cy.nodes().not('.island, .family');
      const node = focus.kind === 'class' ? classes.filter(n => n.id() === focus.iri) : undefined;
      const around =
        focus.kind === 'class'
          ? node!.union(node!.neighborhood().nodes().not('.island, .family'))
          : cy
              .edges()
              .filter(edge => edge.data('property') === focus.iri)
              .connectedNodes()
              .not('.island, .family');
      if (around.empty()) return;
      const box = around.renderedBoundingBox({});
      dx = box.x2 > right ? right - box.x2 : 0;
      if (box.x1 + dx < FIT_PADDING) dx = Math.min(0, FIT_PADDING - box.x1);
      if (node?.nonempty()) {
        const own = node.renderedBoundingBox({});
        dx = Math.max(FIT_PADDING - own.x1, Math.min(dx, right - own.x2));
      }
    }
    if (Math.abs(dx) < 1) return;
    this._panned += dx;
    cy.stop(true, true);
    const pan = { x: cy.pan().x + dx, y: cy.pan().y };
    const still = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches;
    if (animate && !still) cy.animate({ pan }, { duration: PAN_MS, easing: 'ease-in-out-cubic' });
    else cy.pan(pan);
  }

  /**
   * Shows the model at `zoom`, centred in the room, or from its top when it is taller than the room. One wider than
   * the room, even at the smallest zoom, starts at its left: what does not fit runs to the right, under where a panel
   * opens, rather than off the left edge.
   */
  private _show(cy: Core, zoom: number, align: 'middle' | 'top'): void {
    const room = this._room(cy);
    const box = cy.elements().boundingBox({});
    cy.zoom(zoom);
    // The zoom as the graph keeps it, within its own limits.
    const kept = cy.zoom();
    const top = align === 'top' && box.h * kept > room.h ? room.y : room.y + (room.h - box.h * kept) / 2;
    const left = box.w * kept > room.w ? room.x : room.x + (room.w - box.w * kept) / 2;
    cy.pan({ x: left - box.x1 * kept, y: top - box.y1 * kept });
  }

  /**
   * Fits the whole model in the box, clear of the Islands view's legend, zooming in no further than the chosen size of
   * class names.
   */
  /** The names' size on screen, in px: the size chosen, smaller on a wide screen. */
  private _textSize(): number {
    return untracked(() => GRAPH_TEXT_SIZE[this.size()] * this._screenScale());
  }

  private _screenScaleNow(): number {
    const match = SCREEN_TEXT_SCALES.find((_, index) => this._breakpoints.isMatched(SCREEN_QUERIES[index]));
    return match ? match[1] : 1;
  }

  private _fit(cy: Core): void {
    const room = this._room(cy);
    const box = cy.elements().boundingBox({});
    const largest = this._textSize() / (BASE_FONT_SIZE * this._scale);
    const zoom = Math.min(largest, room.w / box.w, room.h / box.h);
    if (!Number.isFinite(zoom) || zoom <= 0) return;
    cy.stop(true, false);
    this._show(cy, zoom, 'middle');
    this._panned = 0;
    this._keepInView(cy, false);
  }

  private _style(f: number): StylesheetJson {
    return styleFor(
      f,
      untracked(() => ({
        levelLabels: this.levelLabels(),
        labels: this.labels(),
        islands: this.islands(),
        colourTab: this.colourTab(),
        treeLines: this.treeLines(),
        properties: this.showProperties(),
      }))
    );
  }

  /**
   * The graph as a PNG at twice the screen's resolution, on the graph's background, its legend under it: the part in
   * view, or every class shown; `undefined` before the graph has loaded.
   */
  png(area: GraphExportArea, options: GraphExportOptions = {}): Promise<Blob> | undefined {
    const scale = options.scale ?? EXPORT_SCALE;
    // The whole model's longest side grows with the resolution, up to what a browser's canvas can hold.
    const maxSize = Math.min(EXPORT_MAX_SIZE * (scale / EXPORT_SCALE), EXPORT_CANVAS_LIMIT);
    const png = this._cy()?.png({
      output: 'blob-promise',
      full: area === 'whole',
      // Cytoscape already draws at the screen's pixel ratio; the scale is against CSS pixels.
      scale: scale / (window.devicePixelRatio || 1),
      bg: EXPORT_BACKGROUND,
      maxWidth: area === 'whole' ? maxSize : undefined,
      maxHeight: area === 'whole' ? maxSize : undefined,
    });
    const cy = this._cy();
    if (!png || !cy) return png;
    const legend = options.legend === false ? undefined : this._legendTexts();
    const title = options.title;
    if (!legend && !title) return png;
    // What is in view: the legend and the title as big as on screen, however far the graph is zoomed, such as onto
    // the few classes a filter leaves. The whole model: their text as big in the image as the class names, image
    // pixels per graph unit times their size, as that image is as big as the model needs.
    const model = cy.elements().boundingBox({});
    const scaleFor = (width: number) =>
      area === 'whole' ? Math.max(scale, (BASE_FONT_SIZE * this._scale * (width / model.w)) / LEGEND_TEXT_SIZE) : scale;
    return png.then(async image => {
      const width = (await createImageBitmap(image)).width;
      const withItsLegend = legend ? await withLegend(image, legend, scaleFor, EXPORT_BACKGROUND) : image;
      return title
        ? withTitle(withItsLegend, title, options.subtitle, scaleFor(width), EXPORT_BACKGROUND)
        : withItsLegend;
    });
  }

  /** The graph as an exported image, a PNG or an SVG as `options.format` says; see `png` and `svg`. */
  image(area: GraphExportArea, options: GraphExportOptions = {}): Promise<Blob> | undefined {
    return options.format === 'svg' ? this.svg(area, options) : this.png(area, options);
  }

  /**
   * The graph as an SVG, all of it vectors: the part in view, or every class shown, with the legend and title as a
   * PNG has them; `undefined` before the graph has loaded.
   */
  svg(area: GraphExportArea, options: GraphExportOptions = {}): Promise<Blob> | undefined {
    const cy = this._cy();
    if (!cy || !this._cytoscape) return undefined;
    const legend = options.legend === false ? undefined : this._legendTexts();
    // As a PNG at scale 1: what is in view keeps its legend and title as on screen; the whole model grows them as
    // its class names, which the SVG draws in graph units.
    const model = cy.elements().boundingBox({});
    const scaleFor = (width: number) =>
      area === 'whole' ? Math.max(1, (BASE_FONT_SIZE * this._scale * (width / model.w)) / LEGEND_TEXT_SIZE) : 1;
    return withSvgExtension(this._cytoscape).then(async () => {
      const graph = withOutlines(cy, () =>
        (cy as Core & { svg: (options: Record<string, unknown>) => string }).svg({
          full: area === 'whole',
          // cytoscape-svg multiplies by the screen's pixel ratio: the SVG's size is in CSS pixels.
          scale: 1 / (window.devicePixelRatio || 1),
          bg: EXPORT_BACKGROUND,
        })
      );
      const svg = await framedSvg(graph, {
        legend,
        title: options.title,
        subtitle: options.subtitle,
        scaleFor,
        background: EXPORT_BACKGROUND,
      });
      return new Blob([svg], { type: 'image/svg+xml' });
    });
  }

  /** The legend's texts and file icons in the current language, as the export draws them; none without a legend. */
  private _legendTexts(): LegendTexts | undefined {
    const legend = this.islandsLegend();
    if (!legend) return undefined;
    const t = (key: string) => this._translate.instant(`pages.ontologyMap.${key}`);
    return {
      title: t('islands.legend'),
      subclass: legend.families && this.treeLines() ? t('islands.subclass') : undefined,
      other: legend.other ? t('legendDashed') : undefined,
      link: legend.link ? t('islands.link') : undefined,
      fileKinds: legend.files.map(kind => ({
        label: t(`islands.fileKinds.${kind.representation}`),
        icon: fileIconImage(kind.representation, '#4B5563')!,
      })),
    };
  }

  /** Zooms in (`factor` above 1) or out, about the middle of the box. */
  zoomBy(factor: number): void {
    const cy = this._cy();
    if (!cy) return;
    cy.zoom({ level: cy.zoom() * factor, renderedPosition: { x: cy.width() / 2, y: cy.height() / 2 } });
  }

  /** Zooms so the whole model fits. */
  fit(): void {
    const cy = this._cy();
    if (cy) this._fit(cy);
  }

  /** Lays the classes shown out anew, as on load, forgetting where they were moved or kept from before a filter. */
  rearrange(): void {
    const cy = this._cy();
    if (cy) this._arrange(cy);
  }
}
