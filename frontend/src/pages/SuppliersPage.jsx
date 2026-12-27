import { useState } from 'react';
import { Link } from 'react-router';
import { api } from '../api/client.js';
import { useLoad } from '../api/useLoad.js';
import { useSave } from '../api/useSave.js';
import { useAuth } from '../auth/AuthContext.jsx';
import ErrorText from '../components/ErrorText.jsx';
import LoadStatus from '../components/LoadStatus.jsx';
import Pager from '../components/Pager.jsx';
import Table from '../components/Table.jsx';

export default function SuppliersPage() {
  const { user } = useAuth();
  const isAdmin = user.role === 'ADMIN';
  const [query, setQuery] = useState({ search: '', active: 'true', page: 0 });
  const { data, loading, error, reload } = useLoad(`/suppliers?${new URLSearchParams(query)}`);
  const { saving, error: saveError, save } = useSave();

  function changeFilter(event) {
    setQuery({ ...query, [event.target.name]: event.target.value, page: 0 });
  }

  async function changeActive(supplier) {
    if (await save(() => api.patch(`/suppliers/${supplier.id}/active`, { active: !supplier.active }))) {
      reload();
    }
  }

  return (
    <>
      <div className="row">
        <h1>Suppliers</h1>
        {isAdmin && <Link className="button" to="/suppliers/new">New supplier</Link>}
      </div>
      <div className="row filters">
        <input type="search" name="search" aria-label="Search by name" placeholder="Name"
          value={query.search} onChange={changeFilter} />
        <select name="active" aria-label="Active or inactive" value={query.active} onChange={changeFilter}>
          <option value="true">Active</option>
          <option value="false">Inactive</option>
        </select>
      </div>
      <LoadStatus loading={loading} error={error} />
      <ErrorText error={saveError} />
      {data && (
        <Table headings={['Name', 'Email', 'Phone', 'Address', '']} rows={data.items}
          emptyText="No suppliers found.">
          {(supplier) => (
            <tr key={supplier.id}>
              <td>{supplier.name}</td>
              <td>{supplier.email}</td>
              <td>{supplier.phone}</td>
              <td>{supplier.address}</td>
              <td>
                <div className="row actions">
                  <Link to={`/orders?supplierId=${supplier.id}`}>Orders</Link>
                  {isAdmin && <Link to={`/suppliers/${supplier.id}/edit`}>Edit</Link>}
                  {isAdmin && (
                    <button className="secondary" disabled={saving} onClick={() => changeActive(supplier)}>
                      {supplier.active ? 'Deactivate' : 'Activate'}
                    </button>
                  )}
                </div>
              </td>
            </tr>
          )}
        </Table>
      )}
      <Pager data={data} onChange={(page) => setQuery({ ...query, page })} />
    </>
  );
}
