export type DataTableCellType =
  | 'text'
  | 'number'
  | 'key'
  | 'status'
  | 'type-badge'
  | 'relative-time'
  | 'truncated'
  | 'chips';

export interface DataTableColumn<T> {
  key: string;
  header: string;
  cellType?: DataTableCellType;
  sortable?: boolean;
  sortKey?: string;
  align?: 'left' | 'right';
  value?: (row: T) => string | number | null | undefined;
  chips?: (row: T) => readonly string[] | null | undefined;
  maxChips?: number;
  emptyText?: string;
  mono?: boolean;
  bold?: boolean;
}

export interface DataTableAction<T> {
  id: string;
  label: string;
  icon: string;
  destructive?: boolean;
  visible?: (row: T) => boolean;
  disabled?: (row: T) => boolean;
}

export interface DataTableActionEvent<T> {
  actionId: string;
  row: T;
}
