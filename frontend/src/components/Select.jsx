import { label } from './format.js';

export default function Select({ options, emptyText, ...props }) {
  return (
    <select {...props}>
      {emptyText && <option value="">{emptyText}</option>}
      {options.map((option) => (
        <option key={option} value={option}>{label(option)}</option>
      ))}
    </select>
  );
}
