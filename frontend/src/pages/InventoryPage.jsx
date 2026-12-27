import { useState } from 'react';
import { Link } from 'react-router';
import { useLoad } from '../api/useLoad.js';
import Badge from '../components/Badge.jsx';
import LoadStatus from '../components/LoadStatus.jsx';
import Pager from '../components/Pager.jsx';
import Table from '../components/Table.jsx';

function StockTable({ products, emptyText }) {
  return (
    <Table headings={['SKU', 'Product', 'Category', 'In stock', 'Reorder level']} rows={products}
      emptyText={emptyText}>
      {(product) => (
        <tr key={product.productId}>
          <td>{product.sku}</td>
          <td><Link to={`/products/${product.productId}`}>{product.name}</Link></td>
          <td>{product.category}</td>
          <td>{product.quantityInStock} {product.lowOnStock && <Badge value="LOW" />}</td>
          <td>{product.reorderLevel}</td>
        </tr>
      )}
    </Table>
  );
}

export default function InventoryPage() {
  const [page, setPage] = useState(0);
  const lowStock = useLoad('/inventory/low-stock');
  const stock = useLoad(`/inventory?page=${page}`);

  return (
    <>
      <h1>Inventory</h1>
      <h2>Needs reordering</h2>
      <LoadStatus loading={lowStock.loading} error={lowStock.error} />
      {lowStock.data && <StockTable products={lowStock.data} emptyText="Nothing is low on stock." />}
      <h2>All stock</h2>
      <LoadStatus loading={stock.loading} error={stock.error} />
      {stock.data && <StockTable products={stock.data.items} emptyText="No products yet." />}
      <Pager data={stock.data} onChange={setPage} />
    </>
  );
}
