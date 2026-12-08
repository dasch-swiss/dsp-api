import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormControl } from '@angular/forms';
import { provideTranslateService } from '@ngx-translate/core';
import { CkEditorComponent } from './ck-editor.component';

describe('CkEditorComponent', () => {
  let fixture: ComponentFixture<CkEditorComponent>;
  const focus = jest.fn();
  const editor = { editing: { view: { focus } } };

  beforeEach(async () => {
    focus.mockClear();
    await TestBed.configureTestingModule({ imports: [CkEditorComponent], providers: [provideTranslateService()] })
      .overrideComponent(CkEditorComponent, { set: { template: '', imports: [] } })
      .compileComponents();
    fixture = TestBed.createComponent(CkEditorComponent);
    fixture.componentRef.setInput('control', new FormControl<string | null>(null));
  });

  it('focuses the editor when it is ready and autofocus is set', () => {
    fixture.componentRef.setInput('autofocus', true);
    fixture.detectChanges();

    fixture.componentInstance.onEditorReady(editor);

    expect(focus).toHaveBeenCalledTimes(1);
  });

  it('leaves focus alone by default', () => {
    fixture.detectChanges();

    fixture.componentInstance.onEditorReady(editor);

    expect(focus).not.toHaveBeenCalled();
  });
});
