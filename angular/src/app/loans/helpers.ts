import { Loan } from "./loan.service";

export const amount = (row: Loan) => {
  return row.amount.toLocaleString('en-US', {
    style: 'currency',
    currency: row.currency,
    currencyDisplay: 'code',
  });
}

export const formatDate = (value?: string | null) => {
  return value
    ? new Date(value).toLocaleDateString('en-US', {
        month: 'short',
        day: 'numeric',
        year: 'numeric',
      })
    : '—';
}

export const statusLabel = (status: string) => {
    return status.charAt(0) + status.slice(1).toLowerCase().replaceAll('_', ' ');
}