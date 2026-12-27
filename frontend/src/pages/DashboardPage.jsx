import { Link } from 'react-router';
import { useLoad } from '../api/useLoad.js';
import LoadStatus from '../components/LoadStatus.jsx';
import MovementTable from '../components/MovementTable.jsx';
import Table from '../components/Table.jsx';
import { formatMoney } from '../components/format.js';

function monthName({ year, month }) {
  return new Date(year, month - 1).toLocaleDateString([], { month: 'long', year: 'numeric' });
}

function Stat({ title, value, to }) {
  return (
    <Link className="card stat" to={to}>
      <span className="muted">{title}</span>
      <span className="number">{value}</span>
    </Link>
  );
}

export default function DashboardPage() {
  const summary = useLoad('/dashboard/summary');
  const monthly = useLoad('/dashboard/monthly-purchases?months=6');
  const data = summary.data;

  return (
    <>
      <h1>Dashboard</h1>
      <LoadStatus loading={summary.loading} error={summary.error} />
      {data && (
        <div className="stats">
          <Stat title="Inventory value" value={formatMoney(data.inventoryValue)} to="/inventory" />
          <Stat title="Low on stock" value={data.lowStockProducts} to="/inventory" />
          <Stat title="Pending orders" value={data.pendingPurchaseOrders} to="/orders" />
          <Stat title="All orders" value={data.totalPurchaseOrders} to="/orders" />
          <Stat title="Active products" value={data.totalProducts} to="/products" />
          <Stat title="Active suppliers" value={data.totalSuppliers} to="/suppliers" />
        </div>
      )}
      <h2>Monthly purchases</h2>
      <LoadStatus loading={monthly.loading} error={monthly.error} />
      {monthly.data && (
        <Table headings={['Month', 'Orders placed', 'Total amount']} rows={monthly.data}>
          {(row) => (
            <tr key={`${row.year}-${row.month}`}>
              <td>{monthName(row)}</td>
              <td>{row.orderCount}</td>
              <td>{formatMoney(row.totalAmount)}</td>
            </tr>
          )}
        </Table>
      )}
      {data && (
        <>
          <h2>Recent stock movements</h2>
          <MovementTable movements={data.recentMovements} />
        </>
      )}
    </>
  );
}
