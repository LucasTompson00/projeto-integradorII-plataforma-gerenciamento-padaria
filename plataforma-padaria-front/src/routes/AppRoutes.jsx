import { Navigate, Outlet, Route, Routes } from "react-router-dom";
import Login from "../pages/Login/Login";
import Cadastro from "../pages/Cadastro/Cadastro";
import Home from "../pages/Home/Home";
import Perfil from "../pages/Perfil/Perfil";
import Pedido from "../pages/Pedido/Pedido";
import Notificacoes from "../pages/Notificacoes/Notificacoes";
import AppLayout from "../components/layout/AppLayout/AppLayout";
import { useAuth } from "../auth/useAuth";
import { AdminCategories, AdminDashboard, AdminOrders, AdminProducts, AdminStock, AdminPickupSettings } from "../pages/Admin/AdminPages";
import AdminEmployees from "../pages/Admin/AdminEmployees";

function ProtectedRoute({ role }) {
  const { isAuthenticated, user } = useAuth();
  if (!isAuthenticated) return <Navigate to="/login" replace />;
  if (role && user?.tipo !== role) return <Navigate to={user?.tipo === "FUNCIONARIO" ? "/admin" : "/home"} replace />;
  return <Outlet />;
}

function AdminPrincipalRoute() {
  const { user } = useAuth();
  return user?.administrador ? <Outlet /> : <Navigate to="/admin" replace />;
}

function ProfileLayout() {
  const { user } = useAuth();
  return <AppLayout area={user?.tipo === "FUNCIONARIO" ? "admin" : "cliente"} />;
}

function GuestRoute({ children }) {
  const { isAuthenticated, user } = useAuth();
  return isAuthenticated ? <Navigate to={user?.tipo === "FUNCIONARIO" ? "/admin" : "/home"} replace /> : children;
}

function AppRoutes() {
  return (
    <Routes>
      <Route path="/" element={<Navigate to="/login" replace />} />
      <Route path="/login" element={<GuestRoute><Login /></GuestRoute>} />
      <Route path="/cadastro" element={<GuestRoute><Cadastro /></GuestRoute>} />

      <Route element={<ProtectedRoute role="CLIENTE" />}>
        <Route element={<AppLayout area="cliente" />}>
          <Route path="/home" element={<Home />} />
          <Route path="/pedidos" element={<Pedido />} />
          <Route path="/notificacoes" element={<Notificacoes />} />
        </Route>
      </Route>

      <Route element={<ProtectedRoute role="FUNCIONARIO" />}>
        <Route element={<AppLayout area="admin" />}>
          <Route path="/admin" element={<AdminDashboard />} />
          <Route path="/admin/pedidos" element={<AdminOrders />} />
          <Route path="/admin/produtos" element={<AdminProducts />} />
          <Route path="/admin/categorias" element={<AdminCategories />} />
          <Route path="/admin/estoque" element={<AdminStock />} />
          <Route path="/admin/retiradas" element={<AdminPickupSettings />} />
          <Route path="/admin/notificacoes" element={<Notificacoes />} />
          <Route element={<AdminPrincipalRoute />}>
            <Route path="/admin/funcionarios" element={<AdminEmployees />} />
          </Route>
        </Route>
      </Route>

      <Route element={<ProtectedRoute />}>
        <Route element={<ProfileLayout />}>
          <Route path="/perfil" element={<Perfil />} />
        </Route>
      </Route>
      <Route path="*" element={<Navigate to="/login" replace />} />
    </Routes>
  );
}
export default AppRoutes;
