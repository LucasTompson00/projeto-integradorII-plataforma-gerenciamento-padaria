import { useEffect, useRef, useState } from "react";
import { ChevronDown, LogOut, UserRound } from "lucide-react";
import { Link, useNavigate } from "react-router-dom";
import { useAuth } from "../../../auth/useAuth";
import "./ProfileDropdown.css";

export default function ProfileDropdown({ area = "cliente" }) {
  const [open,setOpen]=useState(false); const ref=useRef(null); const navigate=useNavigate(); const {user,signOut}=useAuth();
  const label=user?.nome || (area === "admin" ? "Equipe Gava" : "Minha conta");
  useEffect(()=>{function outside(e){if(!ref.current?.contains(e.target))setOpen(false);}function key(e){if(e.key==="Escape")setOpen(false);}document.addEventListener("pointerdown",outside);document.addEventListener("keydown",key);return()=>{document.removeEventListener("pointerdown",outside);document.removeEventListener("keydown",key);};},[]);
  function logout(){signOut();navigate("/login",{replace:true});}
  return <div className="app-profile" ref={ref}>
    <button type="button" className="app-profile__trigger" aria-haspopup="menu" aria-expanded={open} onClick={()=>setOpen(v=>!v)}><span className="app-profile__avatar"><UserRound size={19}/></span><span className="app-profile__name">{label}</span><ChevronDown className={open?"is-open":""} size={16}/></button>
    {open&&<div className="app-profile__menu" role="menu"><div className="app-profile__menu-heading"><strong>{label}</strong><span>{area === "admin" ? "Área administrativa" : "Área do cliente"}</span></div>{area === "cliente"&&<Link className="app-profile__menu-item" to="/perfil" role="menuitem" onClick={()=>setOpen(false)}><UserRound size={17}/>Meu perfil</Link>}<button type="button" className="app-profile__menu-item app-profile__menu-item--danger" role="menuitem" onClick={logout}><LogOut size={17}/>Sair</button></div>}
  </div>;
}
