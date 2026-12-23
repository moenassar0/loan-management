import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Column, DataTable } from './data-table';

interface Row {
  id: number;
  name: string;
}

@Component({
  imports: [DataTable],
  template: `
    <app-data-table
      caption="Test table"
      rowKey="id"
      clickable
      [rows]="rows"
      [columns]="columns"
      [action]="action"
      (rowClick)="clicks.push($event)"
      (selected)="actions.push($event)"
    />
  `,
})
class TableHost {
  readonly rows = [
    { id: 10, name: 'Alpha' },
    { id: 2, name: 'Beta' },
  ];
  readonly columns: Column<Row>[] = [
    { field: 'id', label: 'ID', format: (row) => 'LN-' + row.id },
    { field: 'name', label: 'Name' },
  ];
  readonly action = () => 'Assign';
  readonly clicks: Row[] = [];
  readonly actions: Row[] = [];
}

describe('DataTable', () => {
  it('sorts numeric values without mutating the input and emits the displayed row', () => {
    const fixture = TestBed.createComponent(TableHost);
    const host = fixture.componentInstance;
    const table: HTMLElement = fixture.nativeElement;
    fixture.detectChanges();
    const header = table.querySelector('th')!;
    const sort = header.querySelector('button')!;
    sort.click();
    fixture.detectChanges();
    expect(header.getAttribute('aria-sort')).toBe('ascending');
    expect(table.querySelector('tbody tr')?.textContent).toContain('LN-2');
    expect(host.rows[0].id).toBe(10);
    table.querySelector<HTMLElement>('tbody tr')!.click();
    expect(host.clicks).toEqual([host.rows[1]]);
    sort.click();
    fixture.detectChanges();
    expect(header.getAttribute('aria-sort')).toBe('descending');
    expect(table.querySelector('tbody tr')?.textContent).toContain('LN-10');
  });

  it('keeps the row button and the separate action independent after searching', () => {
    const fixture = TestBed.createComponent(TableHost);
    const host = fixture.componentInstance;
    const table: HTMLElement = fixture.nativeElement;
    fixture.detectChanges();
    const search = table.querySelector('input')!;
    search.value = ' ln-2 ';
    search.dispatchEvent(new Event('input'));
    fixture.detectChanges();
    expect(table.querySelectorAll('tbody tr')).toHaveLength(1);
    table.querySelector<HTMLButtonElement>('td:last-child button')!.click();
    expect(host.actions).toEqual([host.rows[1]]);
    expect(host.clicks).toEqual([]);
    table.querySelector<HTMLButtonElement>('td:first-child button')!.click();
    expect(host.clicks).toEqual([host.rows[1]]);
  });
});
