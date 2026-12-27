import { useState } from 'react';
import { useLoad } from '../api/useLoad.js';
import Field from './Field.jsx';
import LoadStatus from './LoadStatus.jsx';

// Search box with results to choose from. Works for suppliers and products.
export default function Picker({ title, path, exclude = [], onPick }) {
  const [search, setSearch] = useState('');
  const { data, loading, error } = useLoad(`${path}?${new URLSearchParams({ search, active: true, size: 8 })}`);
  const choices = data?.items.filter((item) => !exclude.includes(item.id)) ?? [];

  return (
    <div className="picker">
      <Field title={title}>
        <input type="search" placeholder="Type to search" value={search}
          onChange={(event) => setSearch(event.target.value)} />
      </Field>
      <LoadStatus loading={loading} error={error} />
      <div className="row choices">
        {choices.map((item) => (
          <button key={item.id} type="button" className="secondary" onClick={() => onPick(item)}>
            {item.name}{item.sku && ` (${item.sku})`}
          </button>
        ))}
        {data && choices.length === 0 && <span className="muted">Nothing found.</span>}
      </div>
    </div>
  );
}
