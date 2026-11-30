import { useCallback,useEffect,useMemo,useState } from "react";
import { useLocation } from "react-router-dom";
import { ClipboardList, RefreshCw, X } from "lucide-react";
import { api } from "../../config/api";
import "./Pedido.css";
const money=v=>Number(v||0).toLocaleString("pt-BR",{style:"currency",currency:"BRL"});
const statusLabel={PENDENTE:"Aguardando confirmação",RECEBIDO:"Recebido pela padaria",CONCLUIDO:"Pronto para retirada",RETIRADO:"Retirado",CANCELADO:"Cancelado",EXPIRADO:"Expirado"};
export default function Pedido(){
 const [pedidos,setPedidos]=useState([]);const [loading,setLoading]=useState(true);const [erro,setErro]=useState("");const [filter,setFilter]=useState("TODOS");const [expanded,setExpanded]=useState(null);const [solicitacao,setSolicitacao]=useState(null);const [tipo,setTipo]=useState("CANCELAMENTO");const [mensagem,setMensagem]=useState("");const [sending,setSending]=useState(false);const location=useLocation();
 const load=useCallback(async()=>{setLoading(true);try{setPedidos(await api.get("/pedidos/meus"));setErro("");}catch(e){setErro(e.message);}finally{setLoading(false);}},[]);
 useEffect(() => {
  let cancelled = false;
  api.get("/pedidos/meus")
    .then((data) => { if (!cancelled) { setPedidos(data); setErro(""); } })
    .catch((error) => { if (!cancelled) setErro(error.message); })
    .finally(() => { if (!cancelled) setLoading(false); });
  return () => { cancelled = true; };
 }, []);
 const filtered=useMemo(()=>pedidos.filter(p=>filter==="TODOS"||(filter==="ANDAMENTO"&&["PENDENTE","RECEBIDO"].includes(p.status))||(filter==="CONCLUIDOS"&&["CONCLUIDO","RETIRADO"].includes(p.status))||(filter==="CANCELADOS"&&["CANCELADO","EXPIRADO"].includes(p.status))),[pedidos,filter]);
 async function sendRequest(e){e.preventDefault();setSending(true);try{await api.post(`/pedidos/${solicitacao.id}/solicitacoes`,{tipo,mensagem});setSolicitacao(null);setMensagem("");await load();}catch(e){setErro(e.message);}finally{setSending(false);}}
 return <main className="orders-page"><header className="orders-heading"><div><small>ÁREA DO CLIENTE</small><h1>Meus pedidos</h1><p>Acompanhe suas encomendas e consulte o histórico.</p></div><button className="orders-refresh" onClick={load}><RefreshCw size={17}/> Atualizar</button></header>
 {location.state?.mensagem&&<div className="orders-success">{location.state.mensagem}</div>}{erro&&<div className="orders-error">{erro}</div>}
 <div className="orders-filters">{[["TODOS","Todos"],["ANDAMENTO","Em andamento"],["CONCLUIDOS","Concluídos"],["CANCELADOS","Cancelados"]].map(([v,l])=><button key={v} className={filter===v?"active":""} onClick={()=>setFilter(v)}>{l}</button>)}</div>
 {loading?<div className="orders-empty">Carregando pedidos...</div>:filtered.length===0?<div className="orders-empty"><ClipboardList size={38}/><h3>Nenhum pedido encontrado</h3><p>Quando você fizer uma encomenda, ela aparecerá aqui.</p></div>:<div className="orders-list">{filtered.map(p=><article className="order-card" key={p.id}><div className="order-card-top"><div><small>Pedido #{p.id}</small><h3>{statusLabel[p.status]||p.status}</h3></div><span className={`order-status status-${p.status.toLowerCase()}`}>{p.status}</span></div><div className="order-meta"><span>Realizado em {p.criadoEm?new Date(p.criadoEm).toLocaleString("pt-BR"):"—"}</span><span>Retirada: {new Date(`${p.dataRetirada}T12:00:00`).toLocaleDateString("pt-BR")} · {p.turnoRetirada}</span><strong>{money(p.valorTotal)}</strong></div><button className="order-details-toggle" onClick={()=>setExpanded(expanded===p.id?null:p.id)}>{expanded===p.id?"Ocultar itens":"Ver itens"}</button>{expanded===p.id&&<div className="order-items">{p.itens?.map((i,index)=><div key={`${i.produtoId}-${index}`}><span>{i.quantidade} × {i.nomeProduto}</span><strong>{money(i.subtotal)}</strong></div>)}</div>}{["PENDENTE","RECEBIDO"].includes(p.status)&&<button className="order-request" onClick={()=>{setSolicitacao(p);setTipo("CANCELAMENTO");}}>Solicitar alteração ou cancelamento</button>}{p.motivoCancelamento&&<p className="order-cancel-reason">Motivo: {p.motivoCancelamento}</p>}</article>)}</div>}
 {solicitacao&&<div className="orders-modal-backdrop"><form className="orders-modal" onSubmit={sendRequest}><button type="button" className="orders-modal-close" onClick={()=>setSolicitacao(null)}><X/></button><h2>Solicitação do pedido #{solicitacao.id}</h2><label>Tipo<select value={tipo} onChange={e=>setTipo(e.target.value)}><option value="CANCELAMENTO">Cancelamento</option><option value="ALTERACAO">Alteração</option></select></label><label>Explique sua solicitação<textarea value={mensagem} onChange={e=>setMensagem(e.target.value)} rows="4" maxLength="2000" required/></label><button disabled={sending}>{sending?"Enviando...":"Enviar solicitação"}</button></form></div>}
 </main>;
}
