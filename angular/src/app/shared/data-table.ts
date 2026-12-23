import { booleanAttribute, Component, computed, input, output, signal } from '@angular/core';
import { NoDataFound } from './no-data-found';

export interface Column<T> {
  field: keyof T;
  label: string;
  format?: (row: T) => string;
  kind?: 'status' | 'amount' | 'reference';
}

interface Sort<T> {
  field: keyof T;
  direction: 'ascending' | 'descending';
}

@Component({
  selector: 'app-data-table',
  imports: [NoDataFound],
  templateUrl: './data-table.html',
})
export class DataTable<T> {
  readonly rows = input.required<readonly T[]>();
  readonly columns = input.required<readonly Column<T>[]>();
  readonly rowKey = input.required<keyof T>();
  readonly caption = input.required<string>();
  readonly searchPlaceholder = input('Search table');

  readonly clickable = input(false, { transform: booleanAttribute });
  readonly rowClick = output<T>();
  readonly action = input<(row: T) => string>();
  readonly actionDisabled = input(false);
  readonly selected = output<T>();

  readonly query = signal('');
  readonly sort = signal<Sort<T> | null>(null);
  readonly sortIcons = { ascending: '↑', descending: '↓' };

  private readonly filteredRows = computed(() => {
    const term = this.query().trim().toLowerCase();
    if (!term) return this.rows();

    return this.rows().filter((row) =>
      this.columns().some((column) => this.matches(row, column, term)),
    );
  });

  readonly visibleRows = computed(() => {
    const rows = this.filteredRows();
    const sort = this.sort();
    if (!sort) return rows;

    const { field, direction } = sort;
    const order = direction === 'ascending' ? 1 : -1;
    return [...rows].sort((a, b) => order * this.compare(a[field], b[field]));
  });

  cell(row: T, column: Column<T>) {
    return column.format ? column.format(row) : String(row[column.field] ?? '-');
  }

  toggleSort(field: keyof T) {
    const current = this.sort();
    const isAscending = current?.field === field && current.direction === 'ascending';
    this.sort.set({ field, direction: isAscending ? 'descending' : 'ascending' });
  }

  private matches(row: T, column: Column<T>, term: string) {
    const raw = String(row[column.field] ?? '');
    if (raw.toLowerCase().includes(term)) return true;
    return column.format?.(row).toLowerCase().includes(term) ?? false;
  }

  private compare(left: T[keyof T], right: T[keyof T]) {
    if (typeof left === 'number' && typeof right === 'number') return left - right;
    return String(left ?? '').localeCompare(String(right ?? ''));
  }
}
