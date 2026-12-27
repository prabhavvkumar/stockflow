import { useState } from 'react';
import { useSearchParams } from 'react-router';
import { useLoad } from '../api/useLoad.js';
import LoadStatus from '../components/LoadStatus.jsx';
import MovementTable from '../components/MovementTable.jsx';
import Pager from '../components/Pager.jsx';
import Select from '../components/Select.jsx';
import { MOVEMENT_TYPES } from '../components/format.js';

export default function MovementsPage() {
  const [params, setParams] = useSearchParams();
  const productId = params.get('productId') ?? '';
  const [query, setQuery] = useState({ type: '', page: 0 });
  const { data, loading, error } = useLoad(
    `/stock-movements?${new URLSearchParams({ ...query, productId })}`);

  function showAllProducts() {
    setParams({});
    setQuery({ ...query, page: 0 });
  }

  return (
    <>
      <h1>Stock movements</h1>
      <div className="row filters">
        <Select aria-label="Type" options={MOVEMENT_TYPES} emptyText="Any type" value={query.type}
          onChange={(event) => setQuery({ type: event.target.value, page: 0 })} />
        {productId && <button className="secondary" onClick={showAllProducts}>Show all products</button>}
      </div>
      <LoadStatus loading={loading} error={error} />
      {data && <MovementTable movements={data.items} />}
      <Pager data={data} onChange={(page) => setQuery({ ...query, page })} />
    </>
  );
}
