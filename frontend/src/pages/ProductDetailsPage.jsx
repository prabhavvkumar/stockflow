import { Link, useParams } from 'react-router';
import { api } from '../api/client.js';
import { useLoad } from '../api/useLoad.js';
import { useSave } from '../api/useSave.js';
import { useAuth } from '../auth/AuthContext.jsx';
import Badge from '../components/Badge.jsx';
import ErrorText from '../components/ErrorText.jsx';
import LoadStatus from '../components/LoadStatus.jsx';
import MovementTable from '../components/MovementTable.jsx';
import StockAdjustment from '../components/StockAdjustment.jsx';
import { formatMoney } from '../components/format.js';

export default function ProductDetailsPage() {
  const { id } = useParams();
  const { user } = useAuth();
  const { data: product, loading, error, reload } = useLoad(`/products/${id}`);
  const movements = useLoad(`/stock-movements?productId=${id}&size=10`);
  const { saving, error: saveError, save } = useSave();

  function reloadAll() {
    reload();
    movements.reload();
  }

  async function changeActive() {
    if (await save(() => api.patch(`/products/${id}/active`, { active: !product.active }))) {
      reload();
    }
  }

  if (!product) {
    return <LoadStatus loading={loading} error={error} />;
  }
  return (
    <>
      <div className="row">
        <h1>{product.name} {!product.active && <Badge value="INACTIVE" />}</h1>
        {user.role === 'ADMIN' && (
          <div className="row">
            <Link className="button" to={`/products/${id}/edit`}>Edit</Link>
            <button className="secondary" disabled={saving} onClick={changeActive}>
              {product.active ? 'Deactivate' : 'Activate'}
            </button>
          </div>
        )}
      </div>
      <ErrorText error={saveError} />
      <div className="columns">
        <div className="card">
          <dl>
            <dt>SKU</dt><dd>{product.sku}</dd>
            <dt>Category</dt><dd>{product.category}</dd>
            <dt>Description</dt><dd>{product.description ?? 'None'}</dd>
            <dt>Purchase price</dt><dd>{formatMoney(product.purchasePrice)}</dd>
            <dt>Selling price</dt><dd>{formatMoney(product.sellingPrice)}</dd>
            <dt>In stock</dt><dd>{product.quantityInStock} {product.lowOnStock && <Badge value="LOW" />}</dd>
            <dt>Reorder level</dt><dd>{product.reorderLevel}</dd>
          </dl>
        </div>
        <StockAdjustment productId={product.id} onSaved={reloadAll} />
      </div>
      <div className="row">
        <h2>Latest stock movements</h2>
        <Link to={`/movements?productId=${id}`}>See all</Link>
      </div>
      <LoadStatus loading={movements.loading} error={movements.error} />
      {movements.data && <MovementTable movements={movements.data.items} />}
    </>
  );
}
