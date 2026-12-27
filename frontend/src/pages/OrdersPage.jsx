import { Link, useSearchParams } from 'react-router';
import { useLoad } from '../api/useLoad.js';
import Badge from '../components/Badge.jsx';
import LoadStatus from '../components/LoadStatus.jsx';
import Pager from '../components/Pager.jsx';
import Select from '../components/Select.jsx';
import Table from '../components/Table.jsx';
import { formatDate, formatMoney, ORDER_STATUSES } from '../components/format.js';

// The filters are kept in the page URL, so other pages can link to a filtered list.
export default function OrdersPage() {
  const [params, setParams] = useSearchParams();
  const { data, loading, error } = useLoad(`/purchase-orders?${params}`);

  function change(name, value) {
    const next = new URLSearchParams(params);
    if (name !== 'page') {
      next.delete('page');
    }
    if (value === '') {
      next.delete(name);
    } else {
      next.set(name, value);
    }
    setParams(next);
  }

  return (
    <>
      <div className="row">
        <h1>Purchase orders</h1>
        <Link className="button" to="/orders/new">New order</Link>
      </div>
      <div className="row filters">
        <Select aria-label="Status" options={ORDER_STATUSES} emptyText="Any status"
          value={params.get('status') ?? ''} onChange={(event) => change('status', event.target.value)} />
        {params.has('supplierId') && (
          <button className="secondary" onClick={() => change('supplierId', '')}>Show all suppliers</button>
        )}
      </div>
      <LoadStatus loading={loading} error={error} />
      {data && (
        <Table headings={['Order', 'Supplier', 'Status', 'Ordered', 'Expected', 'Total']} rows={data.items}
          emptyText="No purchase orders found.">
          {(order) => (
            <tr key={order.id}>
              <td><Link to={`/orders/${order.id}`}>{order.orderNumber}</Link></td>
              <td>{order.supplierName}</td>
              <td><Badge value={order.status} /></td>
              <td>{formatDate(order.orderDate)}</td>
              <td>{formatDate(order.expectedDeliveryDate)}</td>
              <td>{formatMoney(order.totalAmount)}</td>
            </tr>
          )}
        </Table>
      )}
      <Pager data={data} onChange={(page) => change('page', page)} />
    </>
  );
}
