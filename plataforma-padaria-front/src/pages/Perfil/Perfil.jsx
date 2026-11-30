import { useEffect,useState } from "react";
import { UserRound, Save } from "lucide-react";
import { api } from "../../config/api";
import { useAuth } from "../../auth/useAuth";
import "./Perfil.css";
export default function Perfil(){
 const {user,updateUser}=useAuth();const [form,setForm]=useState({nome:user?.nome||"",email:user?.email||"",telefone:""});const [loading,setLoading]=useState(true);const [saving,setSaving]=useState(false);const [message,setMessage]=useState("");const [error,setError]=useState("");
 useEffect(()=>{api.get("/clientes/me").then(d=>setForm({nome:d.nome||"",email:d.email||"",telefone:d.telefone||""})).catch(e=>setError(e.message)).finally(()=>setLoading(false));},[]);
 async function save(e){e.preventDefault();setSaving(true);setMessage("");setError("");try{const d=await api.put("/clientes/me",form);setForm(v=>({...v,...d}));updateUser(d);setMessage("Perfil atualizado com sucesso.");}catch(e){setError(e.message);}finally{setSaving(false);}}
 return <main className="profile-page"><header><span>MINHA CONTA</span><h1>Meu perfil</h1><p>Consulte e atualize seus dados de cadastro.</p></header><section className="profile-panel"><div className="profile-icon"><UserRound size={28}/></div>{loading?<p>Carregando perfil...</p>:<form onSubmit={save}><label>Nome completo<input value={form.nome} maxLength={120} onChange={e=>setForm(v=>({...v,nome:e.target.value}))} required/></label><label>E-mail<input type="email" value={form.email} maxLength={254} onChange={e=>setForm(v=>({...v,email:e.target.value}))} required/></label><label>Telefone<input value={form.telefone||""} maxLength={30} onChange={e=>setForm(v=>({...v,telefone:e.target.value}))}/></label>{message&&<p className="profile-success">{message}</p>}{error&&<p className="profile-error">{error}</p>}<button disabled={saving}><Save size={17}/>{saving?"Salvando...":"Salvar alterações"}</button></form>}</section></main>;
}
