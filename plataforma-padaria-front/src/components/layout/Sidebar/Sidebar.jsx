import { ChevronLeft, ChevronRight, LogOut } from "lucide-react";
import { NavLink } from "react-router-dom";
import "./Sidebar.css";

export default function Sidebar({ items = [], collapsed = false, mobileOpen = false, onToggleCollapsed, onLogout, onNavigate }) {
  const classes = ["app-sidebar", collapsed ? "app-sidebar--collapsed" : "", mobileOpen ? "app-sidebar--mobile-open" : ""].filter(Boolean).join(" ");
  return (
    <aside className={classes} aria-label="Navegação principal">
      <div className="app-sidebar__header"><span className="app-sidebar__section-label">Menu principal</span><button type="button" className="app-sidebar__collapse-button" onClick={onToggleCollapsed} aria-label={collapsed ? "Expandir menu" : "Recolher menu"}>{collapsed ? <ChevronRight size={19}/> : <ChevronLeft size={19}/>}</button></div>
      <nav className="app-sidebar__navigation">{items.map(item => { const Icon=item.icon; return <NavLink className={({isActive})=>`app-sidebar__link ${isActive?"app-sidebar__link--active":""}`} to={item.to} end={item.end} key={item.to} onClick={onNavigate} title={collapsed?item.label:undefined}><Icon size={20} strokeWidth={1.8}/><span className="app-sidebar__label">{item.label}</span></NavLink>; })}</nav>
      <div className="app-sidebar__footer"><button type="button" className="app-sidebar__link app-sidebar__logout" onClick={onLogout}><LogOut size={20}/><span className="app-sidebar__label">Sair</span></button></div>
    </aside>
  );
}
