import { useEffect, useState } from "react";
import { Outlet, useLocation, useNavigate } from "react-router-dom";
import Sidebar from "../Sidebar/Sidebar";
import Topbar from "../Topbar/Topbar";
import { navigationByArea } from "../../../config/navigation";
import { useAuth } from "../../../auth/useAuth";
import "./AppLayout.css";

const pageTitles={
  "/home":"Início",
  "/pedidos":"Meus pedidos",
  "/perfil":"Meu perfil",
  "/notificacoes":"Notificações",
  "/admin":"Visão geral",
  "/admin/pedidos":"Gerenciamento de pedidos",
  "/admin/produtos":"Produtos",
  "/admin/categorias":"Categorias",
  "/admin/estoque":"Estoque",
  "/admin/retiradas":"Turnos de retirada",
  "/admin/notificacoes":"Notificações",
  "/admin/funcionarios":"Gerenciamento de funcionários",
};
export default function AppLayout({area="cliente"}) {
  const {pathname}=useLocation(); const navigate=useNavigate(); const {signOut,user}=useAuth();
  const tabletQuery = "(min-width: 761px) and (max-width: 1024px)";
  const [collapsed, setCollapsed] = useState(() => window.matchMedia(tabletQuery).matches);
  const [mobileOpen, setMobileOpen] = useState(false);
  useEffect(() => {
    const query = window.matchMedia(tabletQuery);
    const handleChange = (event) => setCollapsed(event.matches);
    query.addEventListener?.("change", handleChange);
    return () => query.removeEventListener?.("change", handleChange);
  }, []);
  const areaItems = navigationByArea[area] || navigationByArea.cliente;
  const visibleItems = area === "admin" && !user?.administrador
    ? areaItems.filter((item) => item.to !== "/admin/funcionarios")
    : areaItems;
  function logout(){signOut();navigate("/login",{replace:true});}
  return <div className={["app-layout",`app-layout--${area}`,collapsed?"app-layout--collapsed":""].filter(Boolean).join(" ")}>
    <a className="app-layout__skip-link" href="#app-layout-content">Ir para o conteúdo</a>
    <Topbar areaLabel={area==="admin"?"Área administrativa":"Área do cliente"} pageTitle={pageTitles[pathname]||"Sistema de gerenciamento"} area={area} onMenuClick={()=>setMobileOpen(true)}/>
    <Sidebar items={visibleItems} collapsed={collapsed} mobileOpen={mobileOpen} onNavigate={() => setMobileOpen(false)} onToggleCollapsed={()=>setCollapsed(v=>!v)} onLogout={logout}/>
    {mobileOpen&&<button type="button" className="app-layout__scrim" aria-label="Fechar menu" onClick={()=>setMobileOpen(false)}/>}
    <div className="app-layout__content" id="app-layout-content"><Outlet/></div>
  </div>;
}
