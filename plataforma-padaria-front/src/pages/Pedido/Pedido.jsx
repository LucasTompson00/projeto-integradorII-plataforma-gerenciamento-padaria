import { useEffect, useMemo, useState } from "react";
import { useLocation } from "react-router-dom";
import { CheckCircle2, ClipboardList, RefreshCw, X } from "lucide-react";
import { api } from "../../config/api";
import "./Pedido.css";

const money = (value) => Number(value || 0).toLocaleString("pt-BR", { style: "currency", currency: "BRL" });
const formatDate = (value) => value ? new Date(value).toLocaleString("pt-BR") : "—";
const statusLabel = {
  PENDENTE: "Aguardando confirmação",
  RECEBIDO: "Recebido pela padaria",
  CONCLUIDO: "Pronto para retirada",
  RETIRADO: "Retirado",
  CANCELADO: "Cancelado",
  EXPIRADO: "Expirado",
};
const requestLabel = { PENDENTE: "Aguardando resposta", APROVADA: "Aprovada", RECUSADA: "Recusada" };
const actorLabel = { CLIENTE: "Cliente", FUNCIONARIO: "Padaria", SISTEMA: "Sistema" };

export default function Pedido() {
  const [pedidos, setPedidos] = useState([]);
  const [loading, setLoading] = useState(true);
  const [erro, setErro] = useState("");
  const [filter, setFilter] = useState("TODOS");
  const [expanded, setExpanded] = useState(null);
  const [solicitacao, setSolicitacao] = useState(null);
  const [tipo, setTipo] = useState("CANCELAMENTO");
  const [mensagem, setMensagem] = useState("");
  const [produtos, setProdutos] = useState([]);
  const [produtosLoading, setProdutosLoading] = useState(false);
  const [itensSolicitados, setItensSolicitados] = useState([]);
  const [sending, setSending] = useState(false);
  const [reload, setReload] = useState(0);
  const location = useLocation();

  useEffect(() => {
    let active = true;
    api.get("/pedidos/meus")
      .then((data) => { if (active) { setPedidos(data); setErro(""); } })
      .catch((error) => { if (active) setErro(error.message); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [reload]);

  useEffect(() => {
    if (!solicitacao || tipo !== "ALTERACAO") return undefined;
    let active = true;
    api.get("/produtos")
      .then((data) => { if (active) setProdutos(data); })
      .catch((error) => { if (active) setErro(error.message); })
      .finally(() => { if (active) setProdutosLoading(false); });
    return () => { active = false; };
  }, [solicitacao, tipo]);

  const filtered = useMemo(() => pedidos.filter((pedido) =>
    filter === "TODOS"
    || (filter === "ANDAMENTO" && ["PENDENTE", "RECEBIDO"].includes(pedido.status))
    || (filter === "CONCLUIDOS" && ["CONCLUIDO", "RETIRADO"].includes(pedido.status))
    || (filter === "CANCELADOS" && ["CANCELADO", "EXPIRADO"].includes(pedido.status))), [pedidos, filter]);

  async function sendRequest(event) {
    event.preventDefault();
    if (!solicitacao || !mensagem.trim()) return;
    setSending(true);
    setErro("");
    try {
      const itens = tipo === "ALTERACAO"
        ? itensSolicitados.map((item) => ({ produtoId: Number(item.produtoId), quantidade: Number(item.quantidade) }))
        : undefined;
      if (tipo === "ALTERACAO" && (!itens.length || itens.some((item) => !item.produtoId || !Number.isFinite(item.quantidade) || item.quantidade <= 0))) {
        setErro("Informe todos os produtos e quantidades desejadas para o pedido alterado.");
        return;
      }
      await api.post(`/pedidos/${solicitacao.id}/solicitacoes`, { tipo, mensagem: mensagem.trim(), itens });
      setSolicitacao(null);
      setMensagem("");
      setItensSolicitados([]);
      setReload((value) => value + 1);
    } catch (error) { setErro(error.message); }
    finally { setSending(false); }
  }

  return <main className="orders-page">
    <header className="orders-heading"><div><small>ÁREA DO CLIENTE</small><h1>Meus pedidos</h1><p>Acompanhe suas encomendas, veja o andamento e consulte as respostas da padaria.</p></div>
      <button className="orders-refresh" onClick={() => { setLoading(true); setReload((value) => value + 1); }}><RefreshCw size={17} /> Atualizar</button>
    </header>
    {location.state?.mensagem && <div className="orders-success"><CheckCircle2 size={18} />{location.state.mensagem}</div>}
    {erro && <div className="orders-error" role="alert">{erro}</div>}
    <div className="orders-filters">{[["TODOS", "Todos"], ["ANDAMENTO", "Em andamento"], ["CONCLUIDOS", "Concluídos"], ["CANCELADOS", "Cancelados"]].map(([value, label]) =>
      <button key={value} className={filter === value ? "active" : ""} onClick={() => setFilter(value)}>{label}</button>)}</div>

    {loading ? <div className="orders-empty">Carregando pedidos...</div>
      : filtered.length === 0 ? <div className="orders-empty"><ClipboardList size={38} /><h3>Nenhum pedido encontrado</h3><p>Quando você fizer uma encomenda, ela aparecerá aqui.</p></div>
        : <div className="orders-list">{filtered.map((pedido) => <article className="order-card" key={pedido.id}>
          <div className="order-card-top"><div><small>Pedido #{pedido.id}</small><h3>{statusLabel[pedido.status] || pedido.status}</h3></div>
            <span className={`order-status status-${pedido.status.toLowerCase()}`}>{pedido.status}</span></div>
          <div className="order-meta"><span>Realizado em {formatDate(pedido.criadoEm)}</span>
            <span>Retirada: {new Date(`${pedido.dataRetirada}T12:00:00`).toLocaleDateString("pt-BR")} · {pedido.turnoRetirada}</span>
            {pedido.prazoLimiteRetirada && <span>Prazo até {formatDate(pedido.prazoLimiteRetirada)}</span>}
            <strong>{money(pedido.valorTotal)}</strong></div>
          {pedido.observacao && <p className="order-customer-note"><b>Observação enviada:</b> {pedido.observacao}</p>}
          <button className="order-details-toggle" onClick={() => setExpanded(expanded === pedido.id ? null : pedido.id)}>{expanded === pedido.id ? "Ocultar detalhes" : "Ver itens e andamento"}</button>
          {expanded === pedido.id && <div className="order-expanded">
            <h4>Itens do pedido</h4>
            <div className="order-items">{pedido.itens?.map((item, index) => <div key={`${item.produtoId}-${index}`}>
              <span>{Number(item.quantidade).toLocaleString("pt-BR", { maximumFractionDigits: 3 })} × {item.nomeProduto} <small>{money(item.precoUnitario)} / unidade</small></span><strong>{money(item.subtotal)}</strong>
            </div>)}</div>
            <h4>Histórico do pedido</h4>
            {!pedido.historico?.length ? <p className="order-muted">Nenhuma atualização registrada.</p> : <ol className="order-timeline">{pedido.historico.map((item, index) => <li key={`${item.statusNovo}-${index}`}>
              <span className="timeline-dot" /><div><b>{statusLabel[item.statusNovo] || item.statusNovo}</b><small>{formatDate(item.criadoEm)} · {actorLabel[item.tipoAtor] || item.tipoAtor}</small>{item.observacao && <p>{item.observacao}</p>}</div>
            </li>)}</ol>}
            {pedido.solicitacoes?.length > 0 && <><h4>Solicitações</h4><div className="order-requests">{pedido.solicitacoes.map((request) => <div className="order-request-entry" key={request.id}>
              <div><b>{request.tipo === "CANCELAMENTO" ? "Cancelamento" : "Alteração"}</b><span className={`request-state request-${request.status.toLowerCase()}`}>{requestLabel[request.status] || request.status}</span></div>
              <p>{request.mensagem}</p>
              {request.itens?.length > 0 && <ul className="order-request-items">{request.itens.map((item) => <li key={item.produtoId}>{Number(item.quantidade).toLocaleString("pt-BR", { maximumFractionDigits: 3 })} × {item.nomeProduto}</li>)}</ul>}
              {request.resposta && <small>Resposta da padaria: {request.resposta}</small>}
            </div>)}</div></>}
          </div>}
          {pedido.motivoCancelamento && <p className="order-cancel-reason">Motivo do cancelamento: {pedido.motivoCancelamento}</p>}
          {pedido.motivoExpiracao && <p className="order-cancel-reason">Expiração: {pedido.motivoExpiracao}</p>}
          {["PENDENTE", "RECEBIDO"].includes(pedido.status) && <button className="order-request" onClick={() => { setSolicitacao(pedido); setTipo("CANCELAMENTO"); setMensagem(""); setItensSolicitados(pedido.itens?.map((item) => ({ produtoId: String(item.produtoId), quantidade: String(item.quantidade), nomeProduto: item.nomeProduto })) || []); }}>Solicitar alteração ou cancelamento</button>}
        </article>)}</div>}

    {solicitacao && <div className="orders-modal-backdrop"><form className="orders-modal" onSubmit={sendRequest}>
      <button type="button" className="orders-modal-close" onClick={() => setSolicitacao(null)} aria-label="Fechar"><X /></button>
      <h2>Solicitação do pedido #{solicitacao.id}</h2>
      <label>Tipo<select value={tipo} onChange={(event) => { const next = event.target.value; setTipo(next); if (next === "ALTERACAO") setProdutosLoading(true); }}><option value="CANCELAMENTO">Cancelamento</option><option value="ALTERACAO">Alteração de itens</option></select></label>
      {tipo === "ALTERACAO" && <section className="order-change-items">
        <div className="order-change-heading"><h3>Como deseja que o pedido fique?</h3><button type="button" onClick={() => setItensSolicitados((current) => [...current, { produtoId: "", quantidade: "1", nomeProduto: "" }])}>Adicionar produto</button></div>
        <p className="order-muted">Informe a lista completa desejada. A padaria validará estoque e valores antes de aprovar.</p>
        {produtosLoading ? <p className="order-muted">Carregando catálogo...</p> : itensSolicitados.length === 0 ? <p className="order-muted">Adicione ao menos um produto.</p> : itensSolicitados.map((item, index) => {
          const produto = produtos.find((p) => String(p.id) === String(item.produtoId));
          const unidade = produto?.unidadeMedida || "UNIDADE";
          return <div className="order-change-row" key={`${item.produtoId || "novo"}-${index}`}>
            <select aria-label={`Produto ${index + 1}`} value={item.produtoId} onChange={(event) => { const selected = produtos.find((p) => String(p.id) === event.target.value); setItensSolicitados((current) => current.map((entry, i) => i === index ? { ...entry, produtoId: event.target.value, nomeProduto: selected?.nome || entry.nomeProduto } : entry)); }} required>
              <option value="">Selecione um produto</option>
              {item.produtoId && !produtos.some((p) => String(p.id) === String(item.produtoId)) && <option value={item.produtoId}>{item.nomeProduto || "Produto atual"}</option>}
              {produtos.map((p) => <option key={p.id} value={p.id}>{p.nome} ({p.unidadeMedida})</option>)}
            </select>
            <input aria-label={`Quantidade ${index + 1}`} type="number" min="0.001" step={unidade === "UNIDADE" ? "1" : "0.001"} value={item.quantidade} onChange={(event) => setItensSolicitados((current) => current.map((entry, i) => i === index ? { ...entry, quantidade: event.target.value } : entry))} required />
            <button type="button" className="order-change-remove" onClick={() => setItensSolicitados((current) => current.filter((_, i) => i !== index))} aria-label="Remover produto">Remover</button>
          </div>;
        })}
      </section>}
      <label>Explique sua solicitação<textarea value={mensagem} onChange={(event) => setMensagem(event.target.value)} rows="4" maxLength="2000" required placeholder={tipo === "ALTERACAO" ? "Explique o que precisa mudar no pedido." : "Explique por que precisa cancelar."} /></label>
      {tipo === "ALTERACAO" && <p className="order-muted">A aprovação substitui os itens do pedido por esta lista e recalcula o total com os preços válidos no momento da aprovação. Se o estoque não for suficiente, a padaria precisará recusar a solicitação.</p>}
      <button disabled={sending || !mensagem.trim() || (tipo === "ALTERACAO" && (produtosLoading || itensSolicitados.length === 0))}>{sending ? "Enviando..." : "Enviar solicitação"}</button>
    </form></div>}
  </main>;
}
