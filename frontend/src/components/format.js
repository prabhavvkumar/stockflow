export const ORDER_STATUSES = ['DRAFT', 'PLACED', 'PARTIALLY_RECEIVED', 'RECEIVED', 'CANCELLED'];
export const MOVEMENT_TYPES = ['PURCHASE_RECEIPT', 'STOCK_IN', 'STOCK_OUT'];
export const PRODUCT_SORTS = ['NAME', 'PRICE', 'STOCK', 'NEWEST'];
export const ROLES = ['STAFF', 'ADMIN'];

// PARTIALLY_RECEIVED -> Partially received
export function label(value) {
  const text = value.replaceAll('_', ' ').toLowerCase();
  return text[0].toUpperCase() + text.slice(1);
}

const money = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' });

export function formatMoney(value) {
  return money.format(value);
}

export function formatDate(value) {
  return value ? new Date(value).toLocaleDateString([], { dateStyle: 'medium' }) : 'Not set';
}

export function formatDateTime(value) {
  return new Date(value).toLocaleString([], { dateStyle: 'medium', timeStyle: 'short' });
}
