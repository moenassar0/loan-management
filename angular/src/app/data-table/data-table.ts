import { Component, input, output } from '@angular/core';

export interface DataTableRowInfo<T> {
  key: keyof T;
  label: string;
}

export interface DataTableAction {
  functionCalled: string;
  label: string;
  cssClass?: string;
}

export interface DataTableActionEvent {
  functionCalled: string;
  id: number;
}

@Component({
  selector: 'app-data-table[dataInfo]',
  styleUrl: './data-table.css',
  templateUrl: './data-table.html',
  standalone: true,
})

export class DataTable<T extends { id: number }> {
  readonly caption = input('Loan applications');
  readonly dataInfo = input.required<DataTableRowInfo<T>[]>();
  readonly data = input.required<T[]>();
  readonly actions = input<readonly DataTableAction[]>([]);
  readonly rowActions = input<(row: T) => readonly DataTableAction[]>();
  readonly actionsDisabled = input(false);

  
  readonly rowClicked = output<{id: number}>();
  readonly actionClicked = output<DataTableActionEvent>();
}
