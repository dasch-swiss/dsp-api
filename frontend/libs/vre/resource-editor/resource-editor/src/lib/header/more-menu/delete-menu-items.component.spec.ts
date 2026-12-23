import { CUSTOM_ELEMENTS_SCHEMA } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { CanDoResponse } from '@dasch-swiss/dsp-js';
import { DspApiConnectionToken } from '@dasch-swiss/vre/core/config';
import { UserService } from '@dasch-swiss/vre/core/session';
import { provideTranslateService, TranslateService } from '@ngx-translate/core';
import { BehaviorSubject, firstValueFrom, Observable, of } from 'rxjs';
import { ResourceFetcherService } from '../../representation/resource-fetcher.service';
import { DeleteMenuItemsComponent } from './delete-menu-items.component';

// Helper function to create CanDoResponse mocks
function createCanDoResponse(canDo: boolean, reason?: string): CanDoResponse {
  const response = new CanDoResponse();
  response.canDo = canDo;
  if (reason) {
    response.cannotDoReason = reason;
  }
  return response;
}

describe('DeleteMenuItemsComponent', () => {
  let component: DeleteMenuItemsComponent;
  let fixture: ComponentFixture<DeleteMenuItemsComponent>;

  const mockResource = {
    id: 'test-resource-id',
    type: 'test-type',
    lastModificationDate: '2023-01-01',
    incomingReferences: [],
    properties: {},
    userHasPermission: 'D',
  };

  const mockCanDeleteResource = jest.fn();

  const mockDspApiConnection = {
    v2: {
      res: {
        canDeleteResource: mockCanDeleteResource,
      },
    },
  };

  const projectIri$ = new BehaviorSubject('http://test-project');
  const userCanDelete$ = new BehaviorSubject(true);
  const mockResourceFetcher = {
    projectIri$,
    userCanDelete$,
  };

  const user$ = new BehaviorSubject({
    id: 'test-user-id',
    username: 'testuser',
    email: 'test@example.com',
    projectsAdmin: ['http://test-project'],
    permissions: {
      groupsPerProject: {},
    },
  });
  const mockUserService = { user$ };

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [DeleteMenuItemsComponent],
      schemas: [CUSTOM_ELEMENTS_SCHEMA],
      providers: [
        { provide: DspApiConnectionToken, useValue: mockDspApiConnection },
        { provide: ResourceFetcherService, useValue: mockResourceFetcher },
        { provide: UserService, useValue: mockUserService },
        provideTranslateService(),
        TranslateService,
      ],
    })
      .overrideComponent(DeleteMenuItemsComponent, {
        set: {
          // Template is overridden to isolate unit test from template rendering
          // This tests only the component logic, not UI integration
          // Child components (app-delete-button, app-erase-button) are mocked via CUSTOM_ELEMENTS_SCHEMA
          template: '<div>Mock Template</div>',
        },
      })
      .compileComponents();

    fixture = TestBed.createComponent(DeleteMenuItemsComponent);
    component = fixture.componentInstance;
    component.resource = mockResource as any;
  });

  beforeEach(() => {
    jest.clearAllMocks();
    userCanDelete$.next(true);
    user$.next({
      id: 'test-user-id',
      username: 'testuser',
      email: 'test@example.com',
      projectsAdmin: ['http://test-project'],
      permissions: {
        groupsPerProject: {},
      },
    } as any);
    mockCanDeleteResource.mockReturnValue(of(createCanDoResponse(true)));
  });

  it('should be created', () => {
    expect(component).toBeTruthy();
  });

  describe('permission checks', () => {
    it('should return canDo true when resource can be deleted', async () => {
      component.ngOnChanges();

      const response = await firstValueFrom(component.resourceCanBeDeleted$);

      expect(response.canDo).toBe(true);
      expect(mockCanDeleteResource).toHaveBeenCalled();
    });

    it('should return canDo false when resource cannot be deleted', async () => {
      mockCanDeleteResource.mockReturnValue(of(createCanDoResponse(false, 'Resource has dependencies')));
      component.ngOnChanges();

      const response = await firstValueFrom(component.resourceCanBeDeleted$);

      expect(response.canDo).toBe(false);
      expect(response.cannotDoReason).toBe('Resource has dependencies');
    });

    it('should call canDeleteResource with correct parameters', async () => {
      component.ngOnChanges();

      await firstValueFrom(component.resourceCanBeDeleted$);

      expect(mockCanDeleteResource).toHaveBeenCalledWith(
        expect.objectContaining({
          id: mockResource.id,
          type: mockResource.type,
          lastModificationDate: mockResource.lastModificationDate,
        })
      );
    });
  });

  describe('when the resource changes', () => {
    const show = (resource: object) => {
      fixture.componentRef.setInput('resource', resource);
      fixture.detectChanges();
      return firstValueFrom(component.resourceCanBeDeleted$);
    };

    it('asks again when the same resource was read again', async () => {
      mockCanDeleteResource.mockReturnValue(of(createCanDoResponse(false)));
      expect((await show({ ...mockResource })).canDo).toBe(false);

      mockCanDeleteResource.mockReturnValue(of(createCanDoResponse(true)));

      expect((await show({ ...mockResource })).canDo).toBe(true);
    });

    it('asks for the resource shown now', async () => {
      await show(mockResource);

      await show({ ...mockResource, id: 'next-page' });

      expect(mockCanDeleteResource).toHaveBeenLastCalledWith(expect.objectContaining({ id: 'next-page' }));
    });
  });

  it('asks once for both menu items', () => {
    const subscribed = jest.fn();
    mockCanDeleteResource.mockReturnValue(
      new Observable(subscriber => {
        subscribed();
        subscriber.next(createCanDoResponse(true));
      })
    );
    component.ngOnChanges();

    component.resourceCanBeDeleted$.subscribe();
    component.resourceCanBeDeleted$.subscribe();

    expect(subscribed).toHaveBeenCalledTimes(1);
  });

  describe('component initialization', () => {
    it('should initialize resourceCanBeDeleted$ on ngOnChanges', () => {
      expect(component.resourceCanBeDeleted$).toBeUndefined();

      component.ngOnChanges();

      expect(component.resourceCanBeDeleted$).toBeDefined();
    });

    it('should have access to resourceFetcher', () => {
      expect(component.resourceFetcher).toBeDefined();
      expect(component.resourceFetcher.userCanDelete$).toBeDefined();
      expect(component.resourceFetcher.projectIri$).toBeDefined();
    });
  });
});
