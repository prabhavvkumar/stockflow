import { NavLink, Outlet } from 'react-router';
import { useAuth } from '../auth/AuthContext.jsx';
import { label } from './format.js';

export default function Layout() {
  const { user, logout } = useAuth();

  return (
    <div className="layout">
      <aside className="sidebar">
        <span className="brand">StockFlow</span>
        <nav>
          <NavLink to="/" end>Dashboard</NavLink>
          <NavLink to="/products">Products</NavLink>
          <NavLink to="/suppliers">Suppliers</NavLink>
          <NavLink to="/orders">Purchase orders</NavLink>
          <NavLink to="/inventory">Inventory</NavLink>
          <NavLink to="/movements">Stock movements</NavLink>
          {user.role === 'ADMIN' && <NavLink to="/users">Users</NavLink>}
        </nav>
        <div className="who">
          <p>{user.fullName}<br />{label(user.role)}</p>
          <button className="secondary" onClick={logout}>Log out</button>
        </div>
      </aside>
      <main><Outlet /></main>
    </div>
  );
}
