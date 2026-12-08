import {
  ChangeDetectorRef,
  Component,
  DestroyRef,
  inject,
  Input,
  OnChanges,
  OnInit,
  SimpleChanges,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ListChildNodeResponse, ListNode, ListNodeInfo, ListResponse } from '@dasch-swiss/dsp-js';
import { ListApiService } from '@dasch-swiss/vre/3rd-party-services/api';
import { combineLatest, distinctUntilChanged, ReplaySubject, startWith, switchMap, tap } from 'rxjs';
import { ListItemElementComponent } from '../list-item-element/list-item-element.component';
import { ListItemFormComponent } from '../list-item-form/list-item-form.component';
import { ListItemService } from './list-item.service';

@Component({
  selector: 'app-list-item',
  template: `
    @for (child of children; track trackByFn($index, child); let index = $index) {
      <app-list-item-element
        [position]="index"
        [length]="children.length"
        [node]="child"
        [parentNodeIri]="node.id"
        [isAdmin]="isAdmin" />
    }
    @if (isAdmin) {
      <app-list-item-form [parentNode]="node" style="display: block; margin-left: 46px" />
    }
  `,
  styles: [':host { display: block; }'],
  imports: [ListItemElementComponent, ListItemFormComponent],
})
export class ListItemComponent implements OnChanges, OnInit {
  @Input({ required: true }) node!: ListNodeInfo;
  @Input() parentNodeIri?: string;
  @Input() isAdmin = false;

  children: ListNode[] = [];

  // The list page reuses this component when the route switches to another list, so the
  // children are reloaded whenever the node changes, not only on init.
  private readonly _nodeId$ = new ReplaySubject<string>(1);
  private readonly _destroyRef = inject(DestroyRef);

  constructor(
    private readonly _listApiService: ListApiService,
    private readonly _listItemService: ListItemService,
    private readonly _cd: ChangeDetectorRef
  ) {}

  ngOnChanges(changes: SimpleChanges) {
    if (changes['node']) {
      this._nodeId$.next(this.node.id);
    }
  }

  ngOnInit() {
    const nodeId$ = this._nodeId$.pipe(
      distinctUntilChanged(),
      tap(() => {
        this.children = [];
      })
    );
    combineLatest([nodeId$, this._listItemService.onUpdate$.pipe(startWith(true))])
      .pipe(
        switchMap(([nodeId]) => this._listApiService.get(nodeId)),
        takeUntilDestroyed(this._destroyRef)
      )
      .subscribe(result => {
        if ('node' in result) {
          this.children = (result as ListChildNodeResponse).node.children;
        } else {
          this.children = (result as ListResponse).list.children;
        }
        this._cd.markForCheck();
      });
  }

  trackByFn(_index: number, item: any): string {
    return item.id;
  }
}
