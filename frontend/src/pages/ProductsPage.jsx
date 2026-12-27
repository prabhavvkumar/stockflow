import { useState } from 'react';
import { Link } from 'react-router';
import { useLoad } from '../api/useLoad.js';
import { useAuth } from '../auth/AuthContext.jsx';
import Badge from '../components/Badge.jsx';
import LoadStatus from '../components/LoadStatus.jsx';
import Pager from '../components/Pager.jsx';
import Select from '../components/Select.jsx';
import Table from '../components/Table.jsx';
import { formatMoney, PRODUCT_SORTS } from '../components/format.js';

export default function ProductsPage() {
  const { user } = useAuth();
  const [query, setQuery] = useState({ search: '', category: '', active: 'true', sort: 'NAME', page: 0 });
  const { data, loading, error } = useLoad(`/products?${new URLSearchParams(query)}`);
  const categories = useLoad('/products/categories');

  // A new filter starts again from the first page.
  function changeFilter(event) {
    setQuery({ ...query, [event.target.name]: event.target.value, page: 0 });
  }

  return (
    <>
      <div className="row">
        <h1>Products</h1>
        {user.role === 'ADMIN' && <Link className="button" to="/products/new">New product</Link>}
      </div>
      <div className="row filters">
        <input type="search" name="search" aria-label="Search by name or SKU" placeholder="Name or SKU"
          value={query.search} onChange={changeFilter} />
        <select name="category" aria-label="Category" value={query.category} onChange={changeFilter}>
          <option value="">Any category</option>
          {categories.data?.map((category) => <option key={category}>{category}</option>)}
        </select>
        <select name="active" aria-label="Active or inactive" value={query.active} onChange={changeFilter}>
          <option value="true">Active</option>
          <option value="false">Inactive</option>
        </select>
        <label className="muted">Sort by{' '}
          <Select name="sort" options={PRODUCT_SORTS} value={query.sort} onChange={changeFilter} />
        </label>
      </div>
      <LoadStatus loading={loading} error={error} />
      {data && (
        <Table headings={['SKU', 'Name', 'Category', 'Selling price', 'In stock']} rows={data.items}
          emptyText="No products found.">
          {(product) => (
            <tr key={product.id}>
              <td>{product.sku}</td>
              <td><Link to={`/products/${product.id}`}>{product.name}</Link></td>
              <td>{product.category}</td>
              <td>{formatMoney(product.sellingPrice)}</td>
              <td>{product.quantityInStock} {product.lowOnStock && <Badge value="LOW" />}</td>
            </tr>
          )}
        </Table>
      )}
      <Pager data={data} onChange={(page) => setQuery({ ...query, page })} />
    </>
  );
}
