import { Link, useParams } from 'react-router';
import { api } from '../api/client.js';
import { useLoad } from '../api/useLoad.js';
import { useSave } from '../api/useSave.js';
import { useAuth } from '../auth/AuthContext.jsx';
import Badge from '../components/Badge.jsx';
import ErrorText from '../components/ErrorText.jsx';
import GoodsReceipt from '../components/GoodsReceipt.jsx';
import LoadStatus from '../components/LoadStatus.jsx';
import Table from '../components/Table.jsx';
import { formatDate, formatMoney } from '../components/format.js';

export default function OrderDetailsPage() {
  const { id } = useParams();
  const { user } = useAuth();
  const { data: order, loading, error, reload } = useLoad(`/purchase-orders/${id}`);
  const { saving, error: saveError, save } = useSave();

  async function changeStatus(status) {
    if (await save(() => api.patch(`/purchase-orders/${id}/status`, { status }))) {
      reload();
    }
  }

  if (!order) {
    return <LoadStatus loading={loading} error={error} />;
  }

  const isAdmin = user.role === 'ADMIN';
  const isDraft = order.status === 'DRAFT';
  const canCancel = isAdmin && (isDraft || order.status === 'PLACED');
  const canReceive = ['PLACED', 'PARTIALLY_RECEIVED'].includes(order.status);

  return (
    <>
      <div className="row">
        <h1>{order.orderNumber} <Badge value={order.status} /></h1>
        <div className="row">
          {isDraft && <Link className="button" to={`/orders/${id}/edit`}>Edit</Link>}
          {isDraft && isAdmin && (
            <button disabled={saving} onClick={() => changeStatus('PLACED')}>Place order</button>
          )}
          {canCancel && (
            <button className="secondary" disabled={saving} onClick={() => changeStatus('CANCELLED')}>
              Cancel order
            </button>
          )}
        </div>
      </div>
      {isDraft && !isAdmin && <p className="muted">An admin must place this order.</p>}
      <ErrorText error={saveError} />
      <div className="card">
        <dl>
          <dt>Supplier</dt><dd>{order.supplier.name}</dd>
          <dt>Ordered</dt><dd>{formatDate(order.orderDate)}</dd>
          <dt>Expected delivery</dt><dd>{formatDate(order.expectedDeliveryDate)}</dd>
          <dt>Prepared by</dt><dd>{order.createdByName}</dd>
          <dt>Total</dt><dd><strong>{formatMoney(order.totalAmount)}</strong></dd>
        </dl>
      </div>
      <Table headings={['Product', 'Ordered', 'Received', 'Unit price', 'Subtotal']} rows={order.items}>
        {(item) => (
          <tr key={item.id}>
            <td><Link to={`/products/${item.productId}`}>{item.productName}</Link></td>
            <td>{item.quantity}</td>
            <td>{item.receivedQuantity}</td>
            <td>{formatMoney(item.unitPrice)}</td>
            <td>{formatMoney(item.subtotal)}</td>
          </tr>
        )}
      </Table>
      {/* A new version gives a new key, so the form starts again with fresh numbers. */}
      {canReceive && <GoodsReceipt key={order.version} order={order} onSaved={reload} />}
    </>
  );
}
