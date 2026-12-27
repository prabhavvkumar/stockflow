import { label } from './format.js';

export default function Badge({ value }) {
  return <span className={`badge ${value.toLowerCase()}`}>{label(value)}</span>;
}
