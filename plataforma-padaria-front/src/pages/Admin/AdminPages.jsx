import { useCallback,useEffect,useState } from "react";
import { BarChart3,Package,ClipboardList,AlertTriangle,Plus,RefreshCw,Save,Trash2 } from "lucide-react";
import { api } from "../../config/api";
import "./AdminPages.css";
const money=v=>Number(v||0).toLocaleString("pt-BR",{style:"currency",currency:"BRL"});
const toLocalDateTime=value=>{if(!value)return "";const date=new Date(value);return new Date(date.getTime()-date.getTimezoneOffset()*60000).toISOString().slice(0,16);};
function PageHeader({title,description,action}){return <header className="admin-page-header"><div><small>ÁREA ADMINISTRATIVA</small><h1>{title}</h1><p>{description}</p></div>{action}</header>;}
function ErrorBox({error}){return error?<div className="admin-error">{error}</div>:null;}
export function AdminDashboard(){const [data,setData]=useState(null);const [error,setError]=useState("");useEffect(()=>{api.get("/admin/dashboard").then(setData).catch(e=>setError(e.message));},[]);return <main className="admin-page"><PageHeader title="Visão geral" description="Resumo da operação da Panificadora Gava."/><ErrorBox error={error}/>{!data?<p>Carregando indicadores...</p>:<div className="admin-stats"><article><ClipboardList/><span>Pedidos pendentes</span><strong>{data.pedidosPendentes}</strong></article><article><Package/><span>Pedidos recebidos</span><strong>{data.pedidosRecebidos}</strong></article><article><BarChart3/><span>Produtos ativos</span><strong>{data.produtosAtivos}</strong></article><article><AlertTriangle/><span>Estoque baixo</span><strong>{data.produtosEstoqueBaixo}</strong></article><article className="wide"><span>Vendas concluídas hoje</span><strong>{money(data.vendasDoDia)}</strong></article></div>}</main>;}
export function AdminOrders(){
 const [orders,setOrders]=useState([]);const [requests,setRequests]=useState([]);const [error,setError]=useState("");const [loading,setLoading]=useState(true);
 const load=useCallback(async()=>{setLoading(true);try{const [o,r]=await Promise.all([api.get("/admin/pedidos"),api.get("/admin/pedidos/solicitacoes")]);setOrders(o);setRequests(r);setError("");}catch(e){setError(e.message);}finally{setLoading(false);}},[]);
 useEffect(() => {
   let cancelled = false;
   Promise.all([api.get("/admin/pedidos"), api.get("/admin/pedidos/solicitacoes")])
     .then(([ordersData, requestsData]) => {
       if (cancelled) return;
       setOrders(ordersData);
       setRequests(requestsData);
       setError("");
     })
     .catch((error) => { if (!cancelled) setError(error.message); })
     .finally(() => { if (!cancelled) setLoading(false); });
   return () => { cancelled = true; };
 }, []);
 async function changeStatus(id,status){try{await api.patch(`/admin/pedidos/${id}/status`,{status,observacao:null});await load();}catch(e){setError(e.message);}}
 async function answerRequest(id,status){const resposta=window.prompt(status==="APROVADA"?"Orientação/resposta para o cliente:":"Informe o motivo da recusa:")||"";try{await api.patch(`/admin/pedidos/solicitacoes/${id}`,{status,resposta});await load();}catch(e){setError(e.message);}}
 function action(p){if(p.status==="PENDENTE")return <><button onClick={()=>changeStatus(p.id,"RECEBIDO")}>Confirmar</button><button className="danger" onClick={()=>changeStatus(p.id,"CANCELADO")}>Cancelar</button></>;if(p.status==="RECEBIDO")return <button onClick={()=>changeStatus(p.id,"CONCLUIDO")}>Marcar pronto</button>;if(p.status==="CONCLUIDO")return <button onClick={()=>changeStatus(p.id,"RETIRADO")}>Registrar retirada</button>;return <span className="muted">Finalizado</span>;}
 return <main className="admin-page"><PageHeader title="Gerenciamento de pedidos" description="Receba, prepare e conclua as encomendas." action={<button className="admin-secondary" onClick={load}><RefreshCw size={16}/> Atualizar</button>}/><ErrorBox error={error}/>{loading?<p>Carregando pedidos...</p>:orders.length===0?<div className="admin-empty">Nenhum pedido recebido ainda.</div>:<div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Pedido</th><th>Cliente</th><th>Retirada</th><th>Itens</th><th>Total</th><th>Status</th><th>Ações</th></tr></thead><tbody>{orders.map(p=><tr key={p.id}><td>#{p.id}<small>{p.criadoEm?new Date(p.criadoEm).toLocaleString("pt-BR"):""}</small></td><td>{p.clienteNome}</td><td>{new Date(`${p.dataRetirada}T12:00:00`).toLocaleDateString("pt-BR")}<small>{p.turnoRetirada}</small></td><td>{p.itens?.length||0}</td><td>{money(p.valorTotal)}</td><td><span className={`admin-status ${p.status.toLowerCase()}`}>{p.status}</span></td><td><div className="admin-actions">{action(p)}</div></td></tr>)}</tbody></table></div>}
 <h2 className="admin-section-title">Solicitações dos clientes</h2>{requests.length===0?<div className="admin-empty">Nenhuma solicitação pendente.</div>:<div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Pedido</th><th>Cliente</th><th>Tipo</th><th>Mensagem</th><th>Status</th><th>Ações</th></tr></thead><tbody>{requests.map(r=><tr key={r.id}><td>#{r.pedidoId}</td><td>{r.clienteNome}</td><td>{r.tipo}</td><td>{r.mensagem}</td><td>{r.status}</td><td>{r.status==="PENDENTE"?<div className="admin-actions"><button onClick={()=>answerRequest(r.id,"APROVADA")}>Aprovar</button><button className="danger" onClick={()=>answerRequest(r.id,"RECUSADA")}>Recusar</button></div>:<span className="muted">Respondida</span>}</td></tr>)}</tbody></table></div>}</main>;
}
export function AdminProducts(){const [products,setProducts]=useState([]);const [categories,setCategories]=useState([]);const [error,setError]=useState("");const [editing,setEditing]=useState(null);const empty={nome:"",descricao:"",categoriaId:"",preco:"",precoPromocional:"",promocaoInicio:"",promocaoFim:"",estoqueInicial:"0",estoqueMinimo:"0",unidadeMedida:"UNIDADE",imagemUrl:"",ativo:true};const [form,setForm]=useState(empty);const [show,setShow]=useState(false);const load=useCallback(async()=>{try{const [p,c]=await Promise.all([api.get("/admin/produtos"),api.get("/admin/categorias")]);setProducts(p);setCategories(c);}catch(e){setError(e.message);}},[]);useEffect(() => {
  let cancelled = false;
  Promise.all([api.get("/admin/produtos"), api.get("/admin/categorias")])
    .then(([productsData, categoriesData]) => {
      if (cancelled) return;
      setProducts(productsData);
      setCategories(categoriesData);
    })
    .catch((error) => { if (!cancelled) setError(error.message); });
  return () => { cancelled = true; };
 }, []);function start(p=null){
  setEditing(p?.id||null);
  setForm(p?{
    nome:p.nome||"", descricao:p.descricao||"", categoriaId:p.categoriaId||"",
    preco:String(p.preco??""), precoPromocional:p.precoPromocional??"",
    promocaoInicio:toLocalDateTime(p.promocaoInicio),
    promocaoFim:toLocalDateTime(p.promocaoFim),
    estoqueInicial:"0", estoqueMinimo:String(p.estoqueMinimo??0),
    unidadeMedida:p.unidadeMedida||"UNIDADE", imagemUrl:p.imagemUrl||"", ativo:p.ativo??true
  }:{...empty});
  setShow(true);
}
async function save(e){
  e.preventDefault();setError("");
  const body={
    nome:form.nome.trim(), descricao:form.descricao||null,
    categoriaId:form.categoriaId?Number(form.categoriaId):null,
    preco:Number(form.preco), precoPromocional:form.precoPromocional!==""?Number(form.precoPromocional):null,
    promocaoInicio:form.promocaoInicio?new Date(form.promocaoInicio).toISOString():null,
    promocaoFim:form.promocaoFim?new Date(form.promocaoFim).toISOString():null,
    estoqueInicial:editing?null:Number(form.estoqueInicial||0),
    estoqueMinimo:Number(form.estoqueMinimo||0), unidadeMedida:form.unidadeMedida,
    imagemUrl:form.imagemUrl||null, ativo:form.ativo
  };
  try{if(editing){await api.put(`/admin/produtos/${editing}`,body);}else{await api.post("/admin/produtos",body);}setShow(false);await load();}
  catch(e){setError(e.message);}
}async function remove(id){if(!confirm("Deseja desativar este produto?"))return;try{await api.delete(`/admin/produtos/${id}`);await load();}catch(e){setError(e.message);}}
 return <main className="admin-page"><PageHeader title="Produtos" description="Cadastre e mantenha os produtos do catálogo." action={<div className="admin-header-actions"><button className="admin-secondary" onClick={async()=>{const nome=window.prompt("Nome da nova categoria:");if(!nome?.trim())return;try{await api.post("/admin/categorias",{nome:nome.trim(),descricao:"",ativo:true});await load();}catch(e){setError(e.message);}}}>Nova categoria</button><button className="admin-primary" onClick={()=>start()}><Plus size={17}/> Novo produto</button></div>}/><ErrorBox error={error}/><div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Produto</th><th>Categoria</th><th>Preço</th><th>Estoque</th><th>Status</th><th>Ações</th></tr></thead><tbody>{products.map(p=><tr key={p.id}><td>{p.nome}<small>{p.unidadeMedida}</small></td><td>{p.categoria||"—"}</td><td>{money(p.precoAtual)}</td><td>{p.estoqueAtual}</td><td>{p.status}</td><td><div className="admin-actions"><button onClick={()=>start(p)}>Editar</button><button className="danger" onClick={()=>remove(p.id)}><Trash2 size={14}/></button></div></td></tr>)}</tbody></table></div>
 {show&&<div className="admin-modal-backdrop"><form className="admin-modal" onSubmit={save}><div className="admin-modal-head"><h2>{editing?"Editar produto":"Novo produto"}</h2><button type="button" onClick={()=>setShow(false)}>×</button></div><div className="admin-form-grid"><label>Nome<input value={form.nome} onChange={e=>setForm(v=>({...v,nome:e.target.value}))} required maxLength={120}/></label><label>Categoria<select value={form.categoriaId} onChange={e=>setForm(v=>({...v,categoriaId:e.target.value}))}><option value="">Sem categoria</option>{categories.map(c=><option key={c.id} value={c.id}>{c.nome}</option>)}</select></label><label>Preço<input type="number" min="0" step="0.01" value={form.preco} onChange={e=>setForm(v=>({...v,preco:e.target.value}))} required/></label>{!editing&&<label>Estoque inicial<input type="number" min="0" step="0.001" value={form.estoqueInicial} onChange={e=>setForm(v=>({...v,estoqueInicial:e.target.value}))}/></label>}<label>Estoque mínimo<input type="number" min="0" step="0.001" value={form.estoqueMinimo} onChange={e=>setForm(v=>({...v,estoqueMinimo:e.target.value}))}/></label><label>Unidade<select value={form.unidadeMedida} onChange={e=>setForm(v=>({...v,unidadeMedida:e.target.value}))}><option>UNIDADE</option><option>KG</option><option>G</option><option>L</option><option>ML</option></select></label><label>Preço promocional<input type="number" min="0" step="0.01" value={form.precoPromocional} onChange={e=>setForm(v=>({...v,precoPromocional:e.target.value}))}/></label><label>Início promoção<input type="datetime-local" required={form.precoPromocional!==""} value={form.promocaoInicio} onChange={e=>setForm(v=>({...v,promocaoInicio:e.target.value}))}/></label><label>Fim promoção<input type="datetime-local" required={form.precoPromocional!==""} value={form.promocaoFim} onChange={e=>setForm(v=>({...v,promocaoFim:e.target.value}))}/></label><label>Imagem (URL)<input value={form.imagemUrl} onChange={e=>setForm(v=>({...v,imagemUrl:e.target.value}))}/></label></div><label className="admin-full-label">Descrição<textarea rows="3" value={form.descricao} onChange={e=>setForm(v=>({...v,descricao:e.target.value}))}/></label><button className="admin-primary" type="submit"><Save size={16}/> Salvar produto</button></form></div>}
 </main>;}
export function AdminStock(){const [products,setProducts]=useState([]);const [movements,setMovements]=useState([]);const [error,setError]=useState("");const [form,setForm]=useState({produtoId:"",tipo:"ENTRADA",quantidade:"",observacao:""});const load=useCallback(async()=>{try{const [p,m]=await Promise.all([api.get("/admin/produtos"),api.get("/admin/estoque/movimentacoes")]);setProducts(p);setMovements(m);}catch(e){setError(e.message);}},[]);useEffect(() => {
  let cancelled = false;
  Promise.all([api.get("/admin/produtos"), api.get("/admin/estoque/movimentacoes")])
    .then(([productsData, movementsData]) => {
      if (cancelled) return;
      setProducts(productsData);
      setMovements(movementsData);
    })
    .catch((error) => { if (!cancelled) setError(error.message); });
  return () => { cancelled = true; };
 }, []);async function save(e){e.preventDefault();setError("");try{await api.post(`/admin/produtos/${form.produtoId}/estoque`,{tipo:form.tipo,quantidade:Number(form.quantidade),observacao:form.observacao});setForm(v=>({...v,quantidade:"",observacao:""}));await load();}catch(e){setError(e.message);}}
 return <main className="admin-page"><PageHeader title="Estoque" description="Registre entradas, saídas e ajustes de estoque."/><ErrorBox error={error}/><section className="admin-form-card"><h2>Nova movimentação</h2><form className="admin-form-grid" onSubmit={save}><label>Produto<select value={form.produtoId} onChange={e=>setForm(v=>({...v,produtoId:e.target.value}))} required><option value="">Selecione</option>{products.map(p=><option key={p.id} value={p.id}>{p.nome} — saldo {p.estoqueAtual}</option>)}</select></label><label>Tipo<select value={form.tipo} onChange={e=>setForm(v=>({...v,tipo:e.target.value}))}><option value="ENTRADA">Entrada</option><option value="SAIDA">Saída</option><option value="AJUSTE">Ajustar saldo para</option></select></label><label>{form.tipo==="AJUSTE"?"Novo saldo":"Quantidade"}<input type="number" min="0.001" step="0.001" value={form.quantidade} onChange={e=>setForm(v=>({...v,quantidade:e.target.value}))} required/></label><label>Observação<input value={form.observacao} onChange={e=>setForm(v=>({...v,observacao:e.target.value}))}/></label><button className="admin-primary" disabled={!form.produtoId}>Registrar movimentação</button></form></section><h2 className="admin-section-title">Movimentações recentes</h2><div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Data</th><th>Produto</th><th>Tipo</th><th>Quantidade</th><th>Saldo</th><th>Observação</th></tr></thead><tbody>{movements.map(m=><tr key={m.id}><td>{new Date(m.criadaEm).toLocaleString("pt-BR")}</td><td>{m.produto}</td><td>{m.tipo}</td><td>{m.quantidade}</td><td>{m.saldoAnterior} → {m.saldoPosterior}</td><td>{m.observacao||"—"}</td></tr>)}</tbody></table></div></main>;
}
