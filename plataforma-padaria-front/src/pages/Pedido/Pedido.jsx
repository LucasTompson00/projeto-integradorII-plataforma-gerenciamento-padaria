import { useEffect, useMemo, useState } from "react";
import { Link } from "react-router-dom";
import {
  ArrowRight,
  CalendarDays,
  CheckCircle2,
  ChevronRight,
  Clock3,
  PackageCheck,
  Search,
  ShoppingBag,
  Truck,
  X,
} from "lucide-react";
import "./Pedido.css";

const FILTERS = [
  { id: "todos", label: "Todos" },
  { id: "andamento", label: "Em andamento" },
  { id: "concluidos", label: "Concluídos" },
  { id: "cancelados", label: "Cancelados" },
];

const STATUS_LABELS = {
  recebido: "Pedido recebido",
  em_preparo: "Em preparo",
  pronto: "Pronto para retirada",
  em_entrega: "Saiu para entrega",
  concluido: "Concluído",
  cancelado: "Cancelado",
};

function normalizeStatus(status) {
  const value = String(status || "")
    .toLowerCase()
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .replace(/[\s-]+/g, "_");

  if (value.includes("cancel")) return "cancelado";
  if (/conclu|finaliz|entregue|retirad/.test(value)) return "concluido";
  if (/pronto|ready/.test(value)) return "pronto";
  if (/entrega|delivery|saiu/.test(value)) return "em_entrega";
  if (/preparo|produc/.test(value)) return "em_preparo";
  return "recebido";
}

function formatCurrency(value) {
  return Number(value || 0).toLocaleString("pt-BR", {
    style: "currency",
    currency: "BRL",
  });
}

function formatDate(value) {
  if (!value) return "Data não informada";

  const text = String(value);
  const isoDate = text.match(/^(\d{4})-(\d{2})-(\d{2})/);

  if (isoDate) {
    return `${isoDate[3]}/${isoDate[2]}/${isoDate[1]}`;
  }

  return text;
}

function getOrderItems(order) {
  return Array.isArray(order.itens) ? order.itens : [];
}

function getOrderTotal(order) {
  if (order.total !== undefined && order.total !== null) {
    return Number(order.total) || 0;
  }

  return getOrderItems(order).reduce((total, item) => {
    const quantity = Number(item.quantidade || 1);
    const price = Number(item.preco || item.valorUnitario || 0);
    return total + quantity * price;
  }, 0);
}

function getOrderIdentifier(order) {
  return order.id ?? order.codigo ?? "—";
}

function getStatusLabel(order, status) {
  return order.statusLabel || STATUS_LABELS[status] || "Status indisponível";
}

function OrderStatus({ order, status }) {
  const StatusIcon =
    status === "concluido"
      ? CheckCircle2
      : status === "em_entrega"
        ? Truck
        : status === "pronto"
          ? PackageCheck
          : Clock3;

  return (
    <span className={`pedido-status pedido-status--${status}`}>
      <StatusIcon size={15} aria-hidden="true" />
      {getStatusLabel(order, status)}
    </span>
  );
}

function OrderDetails({ order, onClose }) {
  const status = normalizeStatus(order.status);
  const items = getOrderItems(order);
  const date = formatDate(order.data || order.createdAt);

  useEffect(() => {
    function handleKeyDown(event) {
      if (event.key === "Escape") onClose();
    }

    window.addEventListener("keydown", handleKeyDown);
    return () => window.removeEventListener("keydown", handleKeyDown);
  }, [onClose]);

  return (
    <div
      className="pedido-modal-backdrop"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget) onClose();
      }}
    >
      <section
        className="pedido-modal"
        role="dialog"
        aria-modal="true"
        aria-labelledby="pedido-modal-title"
      >
        <header className="pedido-modal__header">
          <div>
            <span className="pedido-eyebrow">DETALHES DA COMPRA</span>
            <h2 id="pedido-modal-title">Pedido #{getOrderIdentifier(order)}</h2>
            <p>Realizado em {date}</p>
          </div>
          <button
            type="button"
            className="pedido-icon-button"
            onClick={onClose}
            aria-label="Fechar detalhes do pedido"
          >
            <X size={20} />
          </button>
        </header>

        <div className="pedido-modal__status">
          <span>Status atual</span>
          <OrderStatus order={order} status={status} />
        </div>

        <section className="pedido-modal__section">
          <h3>Itens do pedido</h3>
          {items.length ? (
            <div className="pedido-modal__items">
              {items.map((item, index) => {
                const quantity = Number(item.quantidade || 1);
                const price = Number(item.preco || item.valorUnitario || 0);
                const name = item.nome || item.produtoNome || item.produto?.nome || "Produto";

                return (
                  <div className="pedido-modal__item" key={item.id ?? `${name}-${index}`}>
                    <div>
                      <strong>{name}</strong>
                      <span>{quantity} unidade(s) · {formatCurrency(price)} cada</span>
                    </div>
                    <b>{formatCurrency(quantity * price)}</b>
                  </div>
                );
              })}
            </div>
          ) : (
            <p className="pedido-modal__muted">Os itens deste pedido não foram informados.</p>
          )}
        </section>

        {(order.tipoRecebimento || order.formaEntrega || order.endereco) && (
          <section className="pedido-modal__section pedido-modal__delivery">
            <h3>Recebimento</h3>
            <p>{order.tipoRecebimento || order.formaEntrega || ""}</p>
            {order.endereco && <p>{order.endereco}</p>}
          </section>
        )}

        <footer className="pedido-modal__footer">
          <span>Total do pedido</span>
          <strong>{formatCurrency(getOrderTotal(order))}</strong>
        </footer>
      </section>
    </div>
  );
}

export default function Pedido({ pedidosApi = [] }) {
  const [activeFilter, setActiveFilter] = useState("todos");
  const [search, setSearch] = useState("");
  const [selectedOrder, setSelectedOrder] = useState(null);
  const pedidos = Array.isArray(pedidosApi) ? pedidosApi : [];

  const ordersWithStatus = useMemo(
    () => pedidos.map((order) => ({ ...order, statusNormalizado: normalizeStatus(order.status) })),
    [pedidos],
  );

  const summary = useMemo(() => {
    const completed = ordersWithStatus.filter(
      (order) => order.statusNormalizado === "concluido",
    ).length;
    const cancelled = ordersWithStatus.filter(
      (order) => order.statusNormalizado === "cancelado",
    ).length;

    return {
      total: ordersWithStatus.length,
      andamento: ordersWithStatus.length - completed - cancelled,
      concluidos: completed,
    };
  }, [ordersWithStatus]);

  const filteredOrders = useMemo(() => {
    const term = search.trim().toLowerCase();

    return ordersWithStatus.filter((order) => {
      const status = order.statusNormalizado;
      const matchesFilter =
        activeFilter === "todos" ||
        (activeFilter === "andamento" && !["concluido", "cancelado"].includes(status)) ||
        (activeFilter === "concluidos" && status === "concluido") ||
        (activeFilter === "cancelados" && status === "cancelado");

      const identifier = String(getOrderIdentifier(order)).toLowerCase();
      const matchesSearch = !term || identifier.includes(term);

      return matchesFilter && matchesSearch;
    });
  }, [ordersWithStatus, activeFilter, search]);

  return (
    <main className="pedido-page">
      <section className="pedido-hero">
        <div className="pedido-hero__copy">
          <span className="pedido-eyebrow">SUA EXPERIÊNCIA GAVA</span>
          <h1>Meus pedidos</h1>
          <p>Acompanhe suas compras e consulte os detalhes de cada pedido.</p>
        </div>
        <div className="pedido-hero__icon" aria-hidden="true">
          <ShoppingBag size={30} />
        </div>
      </section>

      <section className="pedido-summary" aria-label="Resumo dos pedidos">
        <article className="pedido-summary__card">
          <span className="pedido-summary__icon"><ShoppingBag size={19} /></span>
          <div><strong>{summary.total}</strong><span>Pedidos realizados</span></div>
        </article>
        <article className="pedido-summary__card">
          <span className="pedido-summary__icon pedido-summary__icon--progress"><Clock3 size={19} /></span>
          <div><strong>{summary.andamento}</strong><span>Em andamento</span></div>
        </article>
        <article className="pedido-summary__card">
          <span className="pedido-summary__icon pedido-summary__icon--done"><CheckCircle2 size={19} /></span>
          <div><strong>{summary.concluidos}</strong><span>Concluídos</span></div>
        </article>
      </section>

      <section className="pedido-content">
        <div className="pedido-content__heading">
          <div>
            <span className="pedido-eyebrow">HISTÓRICO</span>
            <h2>Suas compras</h2>
          </div>
          <Link to="/home" className="pedido-new-link">
            Fazer um pedido <ArrowRight size={17} />
          </Link>
        </div>

        <div className="pedido-toolbar">
          <div className="pedido-filters" role="group" aria-label="Filtrar pedidos">
            {FILTERS.map((filter) => (
              <button
                type="button"
                key={filter.id}
                className={activeFilter === filter.id ? "is-active" : ""}
                onClick={() => setActiveFilter(filter.id)}
                aria-pressed={activeFilter === filter.id}
              >
                {filter.label}
                {filter.id === "todos" && <span>{summary.total}</span>}
              </button>
            ))}
          </div>

          <label className="pedido-search">
            <Search size={17} aria-hidden="true" />
            <input
              type="search"
              placeholder="Buscar pelo número do pedido"
              value={search}
              onChange={(event) => setSearch(event.target.value)}
              aria-label="Buscar pelo número do pedido"
            />
          </label>
        </div>

        {filteredOrders.length ? (
          <div className="pedido-list">
            {filteredOrders.map((order) => {
              const status = order.statusNormalizado;
              const items = getOrderItems(order);
              const itemCount = items.reduce(
                (count, item) => count + Number(item.quantidade || 1),
                0,
              );
              const itemPreview = items
                .slice(0, 2)
                .map((item) => item.nome || item.produtoNome || item.produto?.nome || "Produto")
                .join(", ");

              return (
                <article className="pedido-card" key={getOrderIdentifier(order)}>
                  <div className="pedido-card__main">
                    <div className="pedido-card__topline">
                      <div className="pedido-card__number">
                        <span>Pedido</span>
                        <h3>#{getOrderIdentifier(order)}</h3>
                      </div>
                      <OrderStatus order={order} status={status} />
                    </div>
                    <div className="pedido-card__meta">
                      <span><CalendarDays size={15} /> {formatDate(order.data || order.createdAt)}</span>
                      <span><ShoppingBag size={15} /> {itemCount} {itemCount === 1 ? "item" : "itens"}</span>
                    </div>
                    <p className="pedido-card__items">
                      {itemPreview || "Os itens deste pedido serão exibidos nos detalhes."}
                      {items.length > 2 ? ` e mais ${items.length - 2}` : ""}
                    </p>
                  </div>
                  <div className="pedido-card__side">
                    <span>Total</span>
                    <strong>{formatCurrency(getOrderTotal(order))}</strong>
                    <button type="button" onClick={() => setSelectedOrder(order)}>
                      Ver detalhes <ChevronRight size={16} />
                    </button>
                  </div>
                </article>
              );
            })}
          </div>
        ) : pedidos.length === 0 ? (
          <div className="pedido-empty">
            <span className="pedido-empty__icon"><ShoppingBag size={30} /></span>
            <h3>Você ainda não fez nenhum pedido</h3>
            <p>Quando você fizer uma compra, poderá acompanhar o andamento e consultar todos os detalhes por aqui.</p>
            <Link to="/home">Explorar produtos <ArrowRight size={17} /></Link>
          </div>
        ) : (
          <div className="pedido-empty pedido-empty--filtered">
            <span className="pedido-empty__icon"><Search size={28} /></span>
            <h3>Nenhum pedido encontrado</h3>
            <p>Não encontramos pedidos com esses filtros. Experimente alterar a busca ou selecionar outra situação.</p>
            <button type="button" onClick={() => { setActiveFilter("todos"); setSearch(""); }}>
              Limpar filtros
            </button>
          </div>
        )}

        <div className="pedido-help-note">
          <span><Clock3 size={17} /></span>
          <p>O status é atualizado pela equipe da Panificadora Gava. Em caso de dúvidas sobre uma compra, entre em contato com a unidade escolhida.</p>
        </div>
      </section>

      {selectedOrder && (
        <OrderDetails order={selectedOrder} onClose={() => setSelectedOrder(null)} />
      )}
    </main>
  );
}