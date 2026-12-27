import { Link } from 'react-router';
import Badge from './Badge.jsx';
import Table from './Table.jsx';
import { formatDateTime } from './format.js';

export default function MovementTable({ movements }) {
  return (
    <Table headings={['When', 'Product', 'Type', 'Quantity', 'Stock', 'Reason', 'By']} rows={movements}
      emptyText="No stock movements yet.">
      {(movement) => (
        <tr key={movement.id}>
          <td>{formatDateTime(movement.createdAt)}</td>
          <td><Link to={`/products/${movement.productId}`}>{movement.productName}</Link></td>
          <td><Badge value={movement.type} /></td>
          <td>{movement.type === 'STOCK_OUT' ? '−' : '+'}{movement.quantity}</td>
          <td>{movement.previousQuantity} → {movement.newQuantity}</td>
          <td>
            {movement.purchaseOrderId
              ? <Link to={`/orders/${movement.purchaseOrderId}`}>{movement.orderNumber}</Link>
              : movement.remarks}
          </td>
          <td>{movement.createdByName}</td>
        </tr>
      )}
    </Table>
  );
}
