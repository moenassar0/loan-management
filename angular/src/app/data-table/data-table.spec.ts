import { TestBed } from '@angular/core/testing';
import { DataTable, DataTableActionEvent } from './data-table';

describe('DataTable', () => {
  function createTable() {
    const fixture = TestBed.createComponent(DataTable);
    fixture.componentRef.setInput('dataInfo', [
      { key: 'name', label: 'Name' },
      { key: 'id', label: 'ID' },
    ]);
    fixture.componentRef.setInput('data', [
      { id: 42, name: 'Alpha' },
      { id: 17, name: 'Beta' },
    ]);
    fixture.detectChanges();
    return fixture;
  }

  it('renders the configured columns without an actions column by default', () => {
    const table: HTMLElement = createTable().nativeElement;
    const labels = Array.from(table.querySelectorAll('th'), (th) => th.textContent.trim());
    expect(labels).toEqual(['Name', 'ID']);
    const cells = table.querySelectorAll('tbody tr:first-child td');
    expect(Array.from(cells, (td) => td.textContent.trim())).toEqual(['Alpha', '42']);
  });

  it('renders any supplied actions in order and emits the action name and row ID', () => {
    const fixture = createTable();
    const table: HTMLElement = fixture.nativeElement;
    const events: DataTableActionEvent[] = [];
    fixture.componentInstance.actionClicked.subscribe((event) => events.push(event));
    fixture.componentRef.setInput('actions', [
      { functionCalled: 'view', label: 'View details' },
      { functionCalled: 'review', label: 'Review' },
      { functionCalled: 'archive', label: 'Archive' },
    ]);
    fixture.detectChanges();

    const rows = table.querySelectorAll('tbody tr');
    const buttons = rows[1].querySelectorAll('button');
    expect(Array.from(buttons, (button) => button.textContent.trim())).toEqual([
      'View details',
      'Review',
      'Archive',
    ]);
    buttons[2].click();
    rows[0].querySelector('button')!.click();
    expect(events).toEqual([
      { functionCalled: 'archive', id: 17 },
      { functionCalled: 'view', id: 42 },
    ]);
  });

  it('spans the visible columns in the empty state', () => {
    const fixture = createTable();
    const table: HTMLElement = fixture.nativeElement;
    fixture.componentRef.setInput('data', []);
    fixture.componentRef.setInput('actions', [{ functionCalled: 'view', label: 'View' }]);
    fixture.detectChanges();
    expect(table.querySelector('td')?.colSpan).toBe(3);
    expect(table.querySelector('button')).toBeNull();

    fixture.componentRef.setInput('actions', []);
    fixture.detectChanges();
    expect(table.querySelector('td')?.colSpan).toBe(2);
  });
});
