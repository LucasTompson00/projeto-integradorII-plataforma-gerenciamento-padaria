import { Fragment, useCallback, useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import {
  AlertTriangle, ArrowLeft, BarChart3, ClipboardList, Clock3,
  Edit2, Package, Plus, RefreshCw, Save, Search, Tags, ToggleLeft,
  ToggleRight, X,
} from "lucide-react";
import { api } from "../../config/api";
import "./AdminPages.css";

const money = (value) => Number(value || 0).toLocaleString("pt-BR", { style: "currency", currency: "BRL" });
const quantity = (value) => Number(value || 0).toLocaleString("pt-BR", { maximumFractionDigits: 3 });
const toLocalDateTime = (value) => {
  if (!value) return "";
  const date = new Date(value);
  return new Date(date.getTime() - date.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
};

function PageHeader({ title, description, action }) {
  return <header className="admin-page-header"><div><small>ÁREA ADMINISTRATIVA</small><h1>{title}</h1><p>{description}</p></div>{action}</header>;
}
function ErrorBox({ error }) { return error ? <div className="admin-error" role="alert">{error}</div> : null; }
function EmptyState({ children }) { return <div className="admin-empty">{children}</div>; }

export function AdminDashboard() {
  const [data, setData] = useState(null);
  const [error, setError] = useState("");
  useEffect(() => {
    let active = true;
    api.get("/admin/dashboard")
      .then((result) => { if (active) setData(result); })
      .catch((err) => { if (active) setError(err.message); });
    return () => { active = false; };
  }, []);
  return <main className="admin-page">
    <PageHeader title="Visão geral" description="Resumo da operação da Panificadora Gava." />
    <ErrorBox error={error} />
    {!data ? <p>Carregando indicadores...</p> : <div className="admin-stats">
      <article><ClipboardList /><span>Pedidos pendentes</span><strong>{data.pedidosPendentes}</strong></article>
      <article><Package /><span>Pedidos recebidos</span><strong>{data.pedidosRecebidos}</strong></article>
      <article><BarChart3 /><span>Produtos ativos</span><strong>{data.produtosAtivos}</strong></article>
      <article><AlertTriangle /><span>Estoque baixo</span><strong>{data.produtosEstoqueBaixo}</strong></article>
      <article className="wide"><span>Vendas concluídas hoje</span><strong>{money(data.vendasDoDia)}</strong></article>
    </div>}
  </main>;
}

export function AdminOrders() {
  const [orders, setOrders] = useState([]);
  const [requests, setRequests] = useState([]);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);
  const [reload, setReload] = useState(0);
  const [filter, setFilter] = useState("TODOS");
  const [expandedOrder, setExpandedOrder] = useState(null);

  const refresh = useCallback(() => setReload((value) => value + 1), []);
  useEffect(() => {
    let active = true;
    Promise.all([api.get("/admin/pedidos"), api.get("/admin/pedidos/solicitacoes")])
      .then(([ordersData, requestsData]) => {
        if (!active) return;
        setOrders(ordersData);
        setRequests(requestsData);
        setError("");
      })
      .catch((err) => { if (active) setError(err.message); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [reload]);

  const visibleOrders = useMemo(() => orders.filter((order) => filter === "TODOS" || order.status === filter), [orders, filter]);

  async function changeStatus(id, status) {
    let observacao = null;
    if (status === "CANCELADO") {
      const reason = window.prompt("Informe o motivo do cancelamento:", "Cancelado pela padaria.");
      if (reason === null) return;
      if (!reason.trim()) { setError("Informe o motivo do cancelamento."); return; }
      observacao = reason.trim();
    }
    setError("");
    try {
      await api.patch(`/admin/pedidos/${id}/status`, { status, observacao });
      refresh();
    } catch (err) { setError(err.message); }
  }

  async function answerRequest(id, status) {
    const resposta = window.prompt(status === "APROVADA" ? "Resposta/orientação para o cliente:" : "Informe o motivo da recusa:");
    if (resposta === null) return;
    if (!resposta.trim()) { setError("Informe uma resposta para registrar a decisão."); return; }
    setError("");
    try {
      await api.patch(`/admin/pedidos/solicitacoes/${id}`, { status, resposta: resposta.trim() });
      refresh();
    } catch (err) { setError(err.message); }
  }

  function action(order) {
    if (order.status === "PENDENTE") return <><button onClick={() => changeStatus(order.id, "RECEBIDO")}>Confirmar</button><button className="danger" onClick={() => changeStatus(order.id, "CANCELADO")}>Cancelar</button></>;
    if (order.status === "RECEBIDO") return <><button onClick={() => changeStatus(order.id, "CONCLUIDO")}>Marcar pronto</button><button className="danger" onClick={() => changeStatus(order.id, "CANCELADO")}>Cancelar</button></>;
    if (order.status === "CONCLUIDO") return <button onClick={() => changeStatus(order.id, "RETIRADO")}>Registrar retirada</button>;
    return <span className="muted">Sem ações disponíveis</span>;
  }

  const statusLabels = { PENDENTE: "Pendente", RECEBIDO: "Recebido", CONCLUIDO: "Pronto", RETIRADO: "Retirado", CANCELADO: "Cancelado", EXPIRADO: "Expirado" };
  const requestLabels = { PENDENTE: "Pendente", APROVADA: "Aprovada", RECUSADA: "Recusada" };

  return <main className="admin-page">
    <PageHeader title="Gerenciamento de pedidos" description="Receba, prepare e conclua as encomendas." action={<button className="admin-secondary" onClick={refresh}><RefreshCw size={16} /> Atualizar</button>} />
    <ErrorBox error={error} />
    <div className="admin-order-filters">{[["TODOS", "Todos"], ["PENDENTE", "Pendentes"], ["RECEBIDO", "Recebidos"], ["CONCLUIDO", "Prontos"], ["RETIRADO", "Retirados"], ["CANCELADO", "Cancelados"], ["EXPIRADO", "Expirados"]].map(([value, label]) => <button key={value} className={filter === value ? "active" : ""} onClick={() => setFilter(value)}>{label}</button>)}</div>
    {loading ? <p>Carregando pedidos...</p> : visibleOrders.length === 0 ? <EmptyState>Nenhum pedido encontrado nesse filtro.</EmptyState> :
      <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Pedido</th><th>Cliente</th><th>Retirada</th><th>Itens</th><th>Total</th><th>Status</th><th>Ações</th></tr></thead><tbody>
        {visibleOrders.map((order) => <Fragment key={order.id}>
          <tr>
            <td>#{order.id}<small>{order.criadoEm ? new Date(order.criadoEm).toLocaleString("pt-BR") : ""}</small></td>
            <td>{order.clienteNome}</td>
            <td>{new Date(`${order.dataRetirada}T12:00:00`).toLocaleDateString("pt-BR")}<small>{order.turnoRetirada}</small></td>
            <td>{order.itens?.length || 0} <button className="admin-inline-link" onClick={() => setExpandedOrder(expandedOrder === order.id ? null : order.id)}>{expandedOrder === order.id ? "Ocultar" : "Detalhes"}</button></td>
            <td>{money(order.valorTotal)}</td>
            <td><span className={`admin-status ${order.status.toLowerCase()}`}>{statusLabels[order.status] || order.status}</span></td>
            <td><div className="admin-actions">{action(order)}</div></td>
          </tr>
          {expandedOrder === order.id && <tr className="admin-order-detail-row"><td colSpan="7"><div className="admin-order-detail">
            <div><h3>Itens do pedido #{order.id}</h3><p><b>Prazo para retirada:</b> {order.prazoLimiteRetirada ? new Date(order.prazoLimiteRetirada).toLocaleString("pt-BR") : "Não definido"}</p>{order.observacao && <p><b>Observação do cliente:</b> {order.observacao}</p>}
              <div className="admin-order-items">{order.itens?.map((item, index) => <div key={`${item.produtoId}-${index}`}><span>{quantity(item.quantidade)} × {item.nomeProduto}</span><span>{money(item.precoUnitario)} / unidade</span><b>{money(item.subtotal)}</b></div>)}</div>
            </div>
            {order.motivoCancelamento && <p><b>Cancelamento:</b> {order.motivoCancelamento}</p>}
            {order.motivoExpiracao && <p><b>Expiração:</b> {order.motivoExpiracao}</p>}
            <div><h3>Histórico de status</h3>{order.historico?.length ? <ol className="admin-order-timeline">{order.historico.map((item, index) => <li key={`${item.statusNovo}-${index}`}><b>{statusLabels[item.statusNovo] || item.statusNovo}</b><small>{new Date(item.criadoEm).toLocaleString("pt-BR")} · {item.tipoAtor}</small>{item.observacao && <p>{item.observacao}</p>}</li>)}</ol> : <p className="muted">Sem histórico disponível.</p>}</div>
          </div></td></tr>}
        </Fragment>)}
      </tbody></table></div>}
    <h2 className="admin-section-title">Solicitações dos clientes</h2>
    {requests.length === 0 ? <EmptyState>Nenhuma solicitação registrada.</EmptyState> :
      <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Pedido</th><th>Cliente</th><th>Tipo</th><th>Mensagem</th><th>Itens solicitados</th><th>Status</th><th>Resposta</th><th>Ações</th></tr></thead><tbody>
        {requests.map((request) => <tr key={request.id}><td>#{request.pedidoId}</td><td>{request.clienteNome}</td><td>{request.tipo === "CANCELAMENTO" ? "Cancelamento" : "Alteração"}</td><td>{request.mensagem}</td><td>{request.itens?.length ? request.itens.map((item) => `${quantity(item.quantidade)} × ${item.nomeProduto}`).join(", ") : "—"}</td><td>{requestLabels[request.status] || request.status}</td><td>{request.resposta || "—"}</td><td>{request.status === "PENDENTE" ? <div className="admin-actions"><button onClick={() => answerRequest(request.id, "APROVADA")}>Aprovar</button><button className="danger" onClick={() => answerRequest(request.id, "RECUSADA")}>Recusar</button></div> : <span className="muted">Respondida</span>}</td></tr>)}
      </tbody></table></div>}
  </main>;
}

export function AdminPickupSettings() {
  const [turnos, setTurnos] = useState([]);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(null);
  const [reload, setReload] = useState(0);

  useEffect(() => {
    let active = true;
    api.get("/admin/turnos")
      .then((data) => { if (active) { setTurnos(data); setError(""); } })
      .catch((err) => { if (active) setError(err.message); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [reload]);

  function update(turno, patch) {
    setTurnos((current) => current.map((item) => item.turno === turno ? { ...item, ...patch } : item));
  }

  async function save(turno) {
    const item = turnos.find((entry) => entry.turno === turno);
    if (!item) return;
    setSaving(turno);
    setError("");
    try {
      const updated = await api.put(`/admin/turnos/${turno}`, {
        horaInicio: item.horaInicio,
        horaFim: item.horaFim,
        limiteEncomendas: Number(item.limiteEncomendas),
        ativo: Boolean(item.ativo),
      });
      setTurnos((current) => current.map((entry) => entry.turno === turno ? updated : entry));
    } catch (err) { setError(err.message); }
    finally { setSaving(null); }
  }

  const labels = { MANHA: "Manhã", TARDE: "Tarde", NOITE: "Noite" };
  return <main className="admin-page">
    <PageHeader title="Turnos de retirada" description="Configure os horários e a capacidade diária de encomendas." action={<button className="admin-secondary" onClick={() => { setLoading(true); setReload((value) => value + 1); }}><RefreshCw size={16} /> Atualizar</button>} />
    <ErrorBox error={error} />
    <div className="admin-shift-notice"><Clock3 size={18} /><span>As alterações afetam novas encomendas. Pedidos já registrados mantêm a data, o turno e o prazo salvos no momento da criação.</span></div>
    {loading ? <p>Carregando configurações...</p> : turnos.length === 0 ? <EmptyState>Nenhum turno foi configurado no banco de dados.</EmptyState> :
      <div className="admin-shift-grid">{turnos.map((turno) => <form className="admin-shift-card" key={turno.turno} onSubmit={(event) => { event.preventDefault(); save(turno.turno); }}>
        <div className="admin-shift-card-head"><div><small>RETIRADA</small><h2>{labels[turno.turno] || turno.turno}</h2></div><label className="admin-shift-toggle"><input type="checkbox" checked={Boolean(turno.ativo)} onChange={(event) => update(turno.turno, { ativo: event.target.checked })} /> Ativo</label></div>
        <div className="admin-shift-fields"><label>Início<input type="time" value={String(turno.horaInicio || "06:00").slice(0, 5)} onChange={(event) => update(turno.turno, { horaInicio: event.target.value })} required /></label><label>Fim<input type="time" value={String(turno.horaFim || "12:00").slice(0, 5)} onChange={(event) => update(turno.turno, { horaFim: event.target.value })} required /></label><label className="admin-shift-limit">Limite de pedidos por dia<input type="number" min="1" max="1000" value={turno.limiteEncomendas} onChange={(event) => update(turno.turno, { limiteEncomendas: event.target.value })} required /></label></div>
        <button className="admin-primary" type="submit" disabled={saving !== null}>{saving === turno.turno ? "Salvando..." : "Salvar turno"}</button>
      </form>)}</div>}
  </main>;
}

const emptyProduct = {
  nome: "", descricao: "", categoriaId: "", preco: "", precoPromocional: "",
  promocaoInicio: "", promocaoFim: "", estoqueInicial: "0", estoqueMinimo: "0",
  unidadeMedida: "UNIDADE", imagemUrl: "", ativo: true,
};

export function AdminProducts() {
  const navigate = useNavigate();
  const [products, setProducts] = useState([]);
  const [categories, setCategories] = useState([]);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [reload, setReload] = useState(0);
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState(emptyProduct);
  const [show, setShow] = useState(false);
  const [search, setSearch] = useState("");
  const [filter, setFilter] = useState("ATIVOS");

  const refresh = useCallback(() => setReload((value) => value + 1), []);
  useEffect(() => {
    let active = true;
    Promise.all([api.get("/admin/produtos"), api.get("/admin/categorias")])
      .then(([productData, categoryData]) => {
        if (!active) return;
        setProducts(productData);
        setCategories(categoryData);
        setError("");
      })
      .catch((err) => { if (active) setError(err.message); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [reload]);

  const filteredProducts = useMemo(() => products.filter((product) => {
    const term = search.trim().toLocaleLowerCase("pt-BR");
    const matchesSearch = !term || [product.nome, product.descricao, product.categoria].some((value) => (value || "").toLocaleLowerCase("pt-BR").includes(term));
    const lowStock = Number(product.estoqueAtual) <= Number(product.estoqueMinimo);
    const matchesFilter = filter === "TODOS"
      || (filter === "ATIVOS" && product.ativo)
      || (filter === "INATIVOS" && !product.ativo)
      || (filter === "ESTOQUE_BAIXO" && product.ativo && lowStock);
    return matchesSearch && matchesFilter;
  }), [products, search, filter]);

  function start(product = null) {
    setError("");
    setEditing(product?.id ?? null);
    setForm(product ? {
      nome: product.nome || "", descricao: product.descricao || "", categoriaId: product.categoriaId ? String(product.categoriaId) : "",
      preco: String(product.preco ?? ""), precoPromocional: product.precoPromocional == null ? "" : String(product.precoPromocional),
      promocaoInicio: toLocalDateTime(product.promocaoInicio), promocaoFim: toLocalDateTime(product.promocaoFim),
      estoqueInicial: "0", estoqueMinimo: String(product.estoqueMinimo ?? 0), unidadeMedida: product.unidadeMedida || "UNIDADE",
      imagemUrl: product.imagemUrl || "", ativo: Boolean(product.ativo),
    } : { ...emptyProduct });
    setShow(true);
  }

  async function save(event) {
    event.preventDefault();
    setError("");
    if (form.precoPromocional !== "") {
      if (!form.promocaoInicio || !form.promocaoFim) { setError("Informe o início e o fim da promoção."); return; }
      if (new Date(form.promocaoFim) <= new Date(form.promocaoInicio)) { setError("O fim da promoção deve ser posterior ao início."); return; }
      if (Number(form.precoPromocional) >= Number(form.preco)) { setError("O preço promocional precisa ser menor que o preço normal."); return; }
    }
    const body = {
      nome: form.nome.trim(), descricao: form.descricao.trim() || null,
      categoriaId: form.categoriaId ? Number(form.categoriaId) : null,
      preco: Number(form.preco), precoPromocional: form.precoPromocional !== "" ? Number(form.precoPromocional) : null,
      promocaoInicio: form.promocaoInicio ? new Date(form.promocaoInicio).toISOString() : null,
      promocaoFim: form.promocaoFim ? new Date(form.promocaoFim).toISOString() : null,
      estoqueInicial: editing ? null : Number(form.estoqueInicial || 0),
      estoqueMinimo: Number(form.estoqueMinimo || 0), unidadeMedida: form.unidadeMedida,
      imagemUrl: form.imagemUrl.trim() || null, ativo: form.ativo,
    };
    setSaving(true);
    try {
      if (editing) await api.put(`/admin/produtos/${editing}`, body);
      else await api.post("/admin/produtos", body);
      setShow(false);
      refresh();
    } catch (err) { setError(err.message); }
    finally { setSaving(false); }
  }

  async function toggleProduct(product) {
    const nextActive = !product.ativo;
    const confirmation = nextActive
      ? `Reativar o produto "${product.nome}"?`
      : `Desativar o produto "${product.nome}"? Ele deixará de aparecer no catálogo.`;
    if (!window.confirm(confirmation)) return;
    const body = {
      nome: product.nome, descricao: product.descricao, categoriaId: product.categoriaId,
      preco: Number(product.preco), precoPromocional: product.precoPromocional,
      promocaoInicio: product.promocaoInicio, promocaoFim: product.promocaoFim,
      estoqueInicial: null, estoqueMinimo: Number(product.estoqueMinimo || 0),
      unidadeMedida: product.unidadeMedida, imagemUrl: product.imagemUrl, ativo: nextActive,
    };
    setError("");
    try {
      if (nextActive) await api.put(`/admin/produtos/${product.id}`, body);
      else await api.delete(`/admin/produtos/${product.id}`);
      refresh();
    } catch (err) { setError(err.message); }
  }

  return <main className="admin-page">
    <PageHeader title="Produtos" description="Cadastre produtos, preços, promoções e disponibilidade." action={<div className="admin-header-actions"><button className="admin-secondary" onClick={() => navigate("/admin/categorias")}><Tags size={16} /> Categorias</button><button className="admin-primary" onClick={() => start()}><Plus size={17} /> Novo produto</button></div>} />
    <ErrorBox error={error} />
    <div className="admin-toolbar">
      <label className="admin-search"><Search size={17} /><input aria-label="Buscar produto" placeholder="Buscar por nome, descrição ou categoria..." value={search} onChange={(event) => setSearch(event.target.value)} /></label>
      <label className="admin-filter">Exibir<select value={filter} onChange={(event) => setFilter(event.target.value)}><option value="ATIVOS">Produtos ativos</option><option value="INATIVOS">Produtos inativos</option><option value="ESTOQUE_BAIXO">Estoque baixo</option><option value="TODOS">Todos</option></select></label>
      <button className="admin-secondary" onClick={refresh}><RefreshCw size={16} /> Atualizar</button>
    </div>
    {loading ? <p>Carregando produtos...</p> : filteredProducts.length === 0 ? <EmptyState>Nenhum produto corresponde aos filtros selecionados.</EmptyState> :
      <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Produto</th><th>Categoria</th><th>Preço atual</th><th>Estoque</th><th>Situação</th><th>Ações</th></tr></thead><tbody>
        {filteredProducts.map((product) => <tr key={product.id} className={!product.ativo ? "admin-row-inactive" : ""}>
          <td><div className="admin-product-cell">{product.imagemUrl ? <img src={product.imagemUrl} alt="" loading="lazy" /> : <span className="admin-product-placeholder"><Package size={18} /></span>}<div>{product.nome}<small>{product.unidadeMedida}</small></div></div></td>
          <td>{product.categoria || "Sem categoria"}</td><td>{money(product.precoAtual)}{product.precoPromocional != null && Number(product.precoAtual) < Number(product.preco) ? <small className="admin-old-price">De {money(product.preco)}</small> : null}</td>
          <td>{quantity(product.estoqueAtual)} <small>Mínimo: {quantity(product.estoqueMinimo)}</small></td>
          <td><span className={`admin-status ${product.ativo ? "active" : "inactive"}`}>{product.ativo ? product.status : "INATIVO"}</span></td>
          <td><div className="admin-actions"><button onClick={() => start(product)}><Edit2 size={14} /> Editar</button><button className={product.ativo ? "danger" : "success"} onClick={() => toggleProduct(product)} title={product.ativo ? "Desativar produto" : "Reativar produto"}>{product.ativo ? <ToggleLeft size={15} /> : <ToggleRight size={15} />}{product.ativo ? "Desativar" : "Ativar"}</button></div></td>
        </tr>)}
      </tbody></table></div>}

    {show && <div className="admin-modal-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget && !saving) setShow(false); }}>
      <form className="admin-modal" onSubmit={save}>
        <div className="admin-modal-head"><div><small>{editing ? "ATUALIZAÇÃO DE CADASTRO" : "NOVO CADASTRO"}</small><h2>{editing ? "Editar produto" : "Novo produto"}</h2></div><button type="button" onClick={() => setShow(false)} aria-label="Fechar" disabled={saving}><X /></button></div>
        <div className="admin-form-grid">
          <label>Nome *<input value={form.nome} onChange={(event) => setForm((v) => ({ ...v, nome: event.target.value }))} required maxLength={120} /></label>
          <label>Categoria<select value={form.categoriaId} onChange={(event) => setForm((v) => ({ ...v, categoriaId: event.target.value }))}><option value="">Sem categoria</option>{categories.filter((category) => category.ativo).map((category) => <option key={category.id} value={category.id}>{category.nome}</option>)}</select></label>
          <label>Preço (R$) *<input type="number" min="0" step="0.01" value={form.preco} onChange={(event) => setForm((v) => ({ ...v, preco: event.target.value }))} required /></label>
          {!editing && <label>Estoque inicial<input type="number" min="0" step="0.001" value={form.estoqueInicial} onChange={(event) => setForm((v) => ({ ...v, estoqueInicial: event.target.value }))} /></label>}
          <label>Estoque mínimo<input type="number" min="0" step="0.001" value={form.estoqueMinimo} onChange={(event) => setForm((v) => ({ ...v, estoqueMinimo: event.target.value }))} /></label>
          <label>Unidade de medida<select value={form.unidadeMedida} onChange={(event) => setForm((v) => ({ ...v, unidadeMedida: event.target.value }))}><option value="UNIDADE">Unidade</option><option value="KG">Quilograma (kg)</option><option value="G">Grama (g)</option><option value="L">Litro (L)</option><option value="ML">Mililitro (ml)</option></select></label>
          <label>Preço promocional<input type="number" min="0" step="0.01" value={form.precoPromocional} onChange={(event) => setForm((v) => ({ ...v, precoPromocional: event.target.value, ...(event.target.value === "" ? { promocaoInicio: "", promocaoFim: "" } : {}) }))} /></label>
          <label>Início da promoção<input type="datetime-local" value={form.promocaoInicio} onChange={(event) => setForm((v) => ({ ...v, promocaoInicio: event.target.value }))} required={form.precoPromocional !== ""} /></label>
          <label>Fim da promoção<input type="datetime-local" min={form.promocaoInicio || undefined} value={form.promocaoFim} onChange={(event) => setForm((v) => ({ ...v, promocaoFim: event.target.value }))} required={form.precoPromocional !== ""} /></label>
          <label>Imagem (URL HTTPS/HTTP)<input type="url" placeholder="https://..." value={form.imagemUrl} onChange={(event) => setForm((v) => ({ ...v, imagemUrl: event.target.value }))} /></label>
        </div>
        <label className="admin-full-label">Descrição<textarea rows="3" maxLength={2000} value={form.descricao} onChange={(event) => setForm((v) => ({ ...v, descricao: event.target.value }))} /></label>
        {editing && <label className="admin-checkbox-label"><input type="checkbox" checked={form.ativo} onChange={(event) => setForm((v) => ({ ...v, ativo: event.target.checked }))} /> Produto ativo no catálogo</label>}
        <div className="admin-modal-actions"><button className="admin-secondary" type="button" onClick={() => setShow(false)} disabled={saving}>Cancelar</button><button className="admin-primary" type="submit" disabled={saving}>{saving ? "Salvando..." : <><Save size={16} /> Salvar produto</>}</button></div>
      </form>
    </div>}
  </main>;
}

export function AdminCategories() {
  const navigate = useNavigate();
  const [categories, setCategories] = useState([]);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [reload, setReload] = useState(0);
  const [editing, setEditing] = useState(null);
  const [show, setShow] = useState(false);
  const [form, setForm] = useState({ nome: "", descricao: "", ativo: true });
  const [filter, setFilter] = useState("ATIVAS");

  const refresh = useCallback(() => setReload((value) => value + 1), []);
  useEffect(() => {
    let active = true;
    api.get("/admin/categorias")
      .then((data) => { if (active) { setCategories(data); setError(""); } })
      .catch((err) => { if (active) setError(err.message); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [reload]);

  const visibleCategories = useMemo(() => categories.filter((category) =>
    filter === "TODAS" || (filter === "ATIVAS" && category.ativo) || (filter === "INATIVAS" && !category.ativo)), [categories, filter]);

  function start(category = null) {
    setError("");
    setEditing(category?.id ?? null);
    setForm(category ? { nome: category.nome, descricao: category.descricao || "", ativo: Boolean(category.ativo) } : { nome: "", descricao: "", ativo: true });
    setShow(true);
  }

  async function save(event) {
    event.preventDefault();
    setError("");
    setSaving(true);
    try {
      const body = { nome: form.nome.trim(), descricao: form.descricao.trim() || null, ativo: form.ativo };
      if (editing) await api.put(`/admin/categorias/${editing}`, body);
      else await api.post("/admin/categorias", body);
      setShow(false);
      refresh();
    } catch (err) { setError(err.message); }
    finally { setSaving(false); }
  }

  async function toggleCategory(category) {
    const nextActive = !category.ativo;
    if (!window.confirm(`${nextActive ? "Reativar" : "Desativar"} a categoria "${category.nome}"?`)) return;
    setError("");
    try {
      if (nextActive) {
        await api.put(`/admin/categorias/${category.id}`, { nome: category.nome, descricao: category.descricao, ativo: true });
      } else {
        await api.delete(`/admin/categorias/${category.id}`);
      }
      refresh();
    } catch (err) { setError(err.message); }
  }

  return <main className="admin-page">
    <PageHeader title="Categorias" description="Organize os produtos em grupos para facilitar a consulta no catálogo." action={<div className="admin-header-actions"><button className="admin-secondary" onClick={() => navigate("/admin/produtos")}><ArrowLeft size={16} /> Voltar aos produtos</button><button className="admin-primary" onClick={() => start()}><Plus size={17} /> Nova categoria</button></div>} />
    <ErrorBox error={error} />
    <div className="admin-toolbar"><label className="admin-filter">Exibir<select value={filter} onChange={(event) => setFilter(event.target.value)}><option value="ATIVAS">Categorias ativas</option><option value="INATIVAS">Categorias inativas</option><option value="TODAS">Todas</option></select></label><button className="admin-secondary" onClick={refresh}><RefreshCw size={16} /> Atualizar</button></div>
    {loading ? <p>Carregando categorias...</p> : visibleCategories.length === 0 ? <EmptyState>Nenhuma categoria encontrada.</EmptyState> :
      <div className="admin-category-grid">{visibleCategories.map((category) => <article className="admin-category-card" key={category.id}>
        <div className="admin-category-icon"><Tags size={21} /></div><div className="admin-category-copy"><h2>{category.nome}</h2><p>{category.descricao || "Sem descrição"}</p><span className={`admin-status ${category.ativo ? "active" : "inactive"}`}>{category.ativo ? "ATIVA" : "INATIVA"}</span></div>
        <div className="admin-actions"><button onClick={() => start(category)}><Edit2 size={14} /> Editar</button><button className={category.ativo ? "danger" : "success"} onClick={() => toggleCategory(category)}>{category.ativo ? <ToggleLeft size={15} /> : <ToggleRight size={15} />}{category.ativo ? "Desativar" : "Ativar"}</button></div>
      </article>)}</div>}
    {show && <div className="admin-modal-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget && !saving) setShow(false); }}><form className="admin-modal admin-modal-compact" onSubmit={save}>
      <div className="admin-modal-head"><div><small>ORGANIZAÇÃO DO CATÁLOGO</small><h2>{editing ? "Editar categoria" : "Nova categoria"}</h2></div><button type="button" onClick={() => setShow(false)} aria-label="Fechar" disabled={saving}><X /></button></div>
      <label className="admin-full-label">Nome *<input value={form.nome} onChange={(event) => setForm((value) => ({ ...value, nome: event.target.value }))} required maxLength={80} /></label>
      <label className="admin-full-label">Descrição<textarea rows="3" maxLength={1000} value={form.descricao} onChange={(event) => setForm((value) => ({ ...value, descricao: event.target.value }))} /></label>
      <label className="admin-checkbox-label"><input type="checkbox" checked={form.ativo} onChange={(event) => setForm((value) => ({ ...value, ativo: event.target.checked }))} /> Categoria ativa</label>
      <div className="admin-modal-actions"><button className="admin-secondary" type="button" onClick={() => setShow(false)} disabled={saving}>Cancelar</button><button className="admin-primary" type="submit" disabled={saving}>{saving ? "Salvando..." : <><Save size={16} /> Salvar categoria</>}</button></div>
    </form></div>}
  </main>;
}

export function AdminStock() {
  const [products, setProducts] = useState([]);
  const [movements, setMovements] = useState([]);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [reload, setReload] = useState(0);
  const [form, setForm] = useState({ produtoId: "", tipo: "ENTRADA", quantidade: "", observacao: "" });
  const refresh = useCallback(() => setReload((value) => value + 1), []);

  useEffect(() => {
    let active = true;
    Promise.all([api.get("/admin/produtos"), api.get("/admin/estoque/movimentacoes")])
      .then(([productData, movementData]) => {
        if (!active) return;
        setProducts(productData);
        setMovements(movementData);
        setError("");
      })
      .catch((err) => { if (active) setError(err.message); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [reload]);

  async function save(event) {
    event.preventDefault();
    setError("");
    setSaving(true);
    try {
      await api.post(`/admin/produtos/${form.produtoId}/estoque`, {
        tipo: form.tipo, quantidade: Number(form.quantidade), observacao: form.observacao.trim() || null,
      });
      setForm((value) => ({ ...value, quantidade: "", observacao: "" }));
      refresh();
    } catch (err) { setError(err.message); }
    finally { setSaving(false); }
  }

  const selectedProduct = products.find((product) => String(product.id) === form.produtoId);
  const lowStockCount = products.filter((product) => product.ativo && Number(product.estoqueAtual) <= Number(product.estoqueMinimo)).length;
  return <main className="admin-page">
    <PageHeader title="Estoque" description="Registre entradas, saídas e ajustes. Todas as movimentações ficam no histórico." action={<button className="admin-secondary" onClick={refresh}><RefreshCw size={16} /> Atualizar</button>} />
    <ErrorBox error={error} />
    <div className="admin-stock-summary"><article><Package size={19} /><span>Produtos cadastrados</span><strong>{products.filter((product) => product.ativo).length}</strong></article><article><AlertTriangle size={19} /><span>Produtos no mínimo ou abaixo</span><strong>{lowStockCount}</strong></article><article><ClipboardList size={19} /><span>Movimentações recentes</span><strong>{movements.length}</strong></article></div>
    <section className="admin-form-card"><h2>Nova movimentação</h2><form className="admin-form-grid" onSubmit={save}>
      <label>Produto<select value={form.produtoId} onChange={(event) => setForm((value) => ({ ...value, produtoId: event.target.value }))} required><option value="">Selecione um produto</option>{products.filter((product) => product.ativo).map((product) => <option key={product.id} value={product.id}>{product.nome} — saldo {quantity(product.estoqueAtual)} {product.unidadeMedida}</option>)}</select></label>
      <label>Tipo de movimentação<select value={form.tipo} onChange={(event) => setForm((value) => ({ ...value, tipo: event.target.value, quantidade: "" }))}><option value="ENTRADA">Entrada</option><option value="SAIDA">Saída</option><option value="AJUSTE">Ajuste para um novo saldo</option></select></label>
      <label>{form.tipo === "AJUSTE" ? "Novo saldo" : "Quantidade"}<input type="number" min={form.tipo === "AJUSTE" ? "0" : "0.001"} step="0.001" value={form.quantidade} onChange={(event) => setForm((value) => ({ ...value, quantidade: event.target.value }))} required /></label>
      <label>Observação<input maxLength={500} value={form.observacao} onChange={(event) => setForm((value) => ({ ...value, observacao: event.target.value }))} placeholder="Ex.: reposição da produção" /></label>
      <button className="admin-primary" type="submit" disabled={saving || !form.produtoId || form.quantidade === ""}>{saving ? "Registrando..." : <><Save size={16} /> Registrar movimentação</>}</button>
    </form>
    {selectedProduct && <p className="admin-stock-hint">Saldo atual de <strong>{selectedProduct.nome}</strong>: {quantity(selectedProduct.estoqueAtual)} {selectedProduct.unidadeMedida}. {form.tipo === "AJUSTE" ? "Informe o saldo final desejado." : "A operação será validada no servidor para impedir estoque negativo."}</p>}</section>
    <h2 className="admin-section-title">Movimentações recentes</h2>
    {loading ? <p>Carregando histórico...</p> : movements.length === 0 ? <EmptyState>Nenhuma movimentação registrada. Cadastre um produto com estoque inicial ou registre uma entrada.</EmptyState> :
      <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Data</th><th>Produto</th><th>Tipo</th><th>Quantidade</th><th>Saldo anterior</th><th>Saldo posterior</th><th>Observação</th></tr></thead><tbody>
        {movements.map((movement) => <tr key={movement.id}><td>{new Date(movement.criadaEm).toLocaleString("pt-BR")}</td><td>{movement.produto}</td><td><span className={`admin-status ${movement.tipo.toLowerCase()}`}>{movement.tipo}</span></td><td>{quantity(movement.quantidade)}</td><td>{quantity(movement.saldoAnterior)}</td><td>{quantity(movement.saldoPosterior)}</td><td>{movement.observacao || "—"}</td></tr>)}
      </tbody></table></div>}
  </main>;
}
