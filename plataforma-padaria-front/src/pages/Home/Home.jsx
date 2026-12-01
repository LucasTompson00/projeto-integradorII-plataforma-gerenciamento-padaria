import { useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import { AlertCircle, Minus, Package, Plus, Search, ShoppingBag, X } from "lucide-react";
import { api } from "../../config/api";
import "./Home.css";

const money = (value) => Number(value || 0).toLocaleString("pt-BR", { style: "currency", currency: "BRL" });
const formatQuantity = (value) => Number(value || 0).toLocaleString("pt-BR", { maximumFractionDigits: 3 });
const today = () => {
  const date = new Date();
  const offset = date.getTimezoneOffset();
  return new Date(date.getTime() - offset * 60000).toISOString().slice(0, 10);
};
const tomorrow = () => {
  const date = new Date();
  date.setDate(date.getDate() + 1);
  const offset = date.getTimezoneOffset();
  return new Date(date.getTime() - offset * 60000).toISOString().slice(0, 10);
};
const quantityStep = (product) => {
  if (product.unidadeMedida === "UNIDADE") return 1;
  if (["KG", "L"].includes(product.unidadeMedida)) return 0.1;
  return 1;
};

export default function Home() {
  const navigate = useNavigate();
  const [produtos, setProdutos] = useState([]);
  const [busca, setBusca] = useState("");
  const [categoria, setCategoria] = useState("Todos");
  const [cart, setCart] = useState([]);
  const [cartOpen, setCartOpen] = useState(false);
  const [loading, setLoading] = useState(true);
  const [erro, setErro] = useState("");
  const [checkout, setCheckout] = useState(false);
  const [data, setData] = useState(tomorrow());
  const [turno, setTurno] = useState("");
  const [turnos, setTurnos] = useState([]);
  const [loadingTurnos, setLoadingTurnos] = useState(false);
  const [refreshTurnos, setRefreshTurnos] = useState(0);
  const [observacao, setObservacao] = useState("");
  const [enviando, setEnviando] = useState(false);

  useEffect(() => {
    let active = true;
    api.get("/produtos")
      .then((data) => {
        if (!active) return;
        setProdutos(data.map((produto) => ({
          ...produto,
          categoria: produto.categoria || "Outros",
          preco: Number(produto.precoAtual ?? produto.preco),
          estoque: Number(produto.estoqueAtual ?? 0),
          imagem: produto.imagemUrl,
        })));
      })
      .catch((error) => { if (active) setErro(error.message); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, []);

  useEffect(() => {
    if (!checkout || !data) return undefined;
    let active = true;
    api.get(`/turnos/disponibilidade?data=${encodeURIComponent(data)}`)
      .then((result) => {
        if (!active) return;
        setTurnos(result);
        setErro("");
        setTurno((current) => {
          const stillAvailable = result.find((slot) => slot.turno === current && slot.disponivel);
          return stillAvailable?.turno || result.find((slot) => slot.disponivel)?.turno || "";
        });
      })
      .catch((error) => { if (active) setErro(error.message); })
      .finally(() => { if (active) setLoadingTurnos(false); });
    return () => { active = false; };
  }, [checkout, data, refreshTurnos]);

  const categorias = useMemo(() => ["Todos", ...new Set(produtos.map((produto) => produto.categoria).filter(Boolean))], [produtos]);
  const filtrados = produtos.filter((produto) =>
    (produto.nome || "").toLocaleLowerCase("pt-BR").includes(busca.toLocaleLowerCase("pt-BR"))
    && (categoria === "Todos" || produto.categoria === categoria));
  const quantidadeTotal = cart.reduce((total, item) => total + item.quantidade, 0);
  const total = cart.reduce((sum, item) => sum + item.preco * item.quantidade, 0);
  const turnoSelecionado = turnos.find((slot) => slot.turno === turno);
  const podeEnviar = cart.length > 0 && Boolean(turnoSelecionado?.disponivel) && !loadingTurnos && !enviando;

  function add(product) {
    const step = quantityStep(product);
    setCart((current) => {
      const existing = current.find((item) => item.id === product.id);
      if (existing) {
        if (existing.quantidade + step > product.estoque + 0.000001) return current;
        return current.map((item) => item.id === product.id
          ? { ...item, quantidade: Number((item.quantidade + step).toFixed(3)) }
          : item);
      }
      if (product.estoque <= 0) return current;
      return [...current, { ...product, quantidade: Math.min(step, product.estoque) }];
    });
    setErro("");
  }

  function changeQuantity(id, value) {
    setCart((current) => current.map((item) => {
      if (item.id !== id) return item;
      const parsed = Number(value);
      if (!Number.isFinite(parsed) || parsed <= 0) return item;
      return { ...item, quantidade: Math.min(item.estoque, Number(parsed.toFixed(3))) };
    }));
  }

  function adjustQuantity(item, direction) {
    const step = quantityStep(item);
    const next = Number((item.quantidade + step * direction).toFixed(3));
    if (next <= 0) {
      setCart((current) => current.filter((entry) => entry.id !== item.id));
      return;
    }
    if (next > item.estoque) return;
    changeQuantity(item.id, next);
  }

  function openCheckout() {
    setErro("");
    setLoadingTurnos(true);
    setCheckout(true);
  }

  function changeDate(value) {
    setData(value);
    setTurnos([]);
    setTurno("");
    setLoadingTurnos(true);
  }

  async function placeOrder(event) {
    event.preventDefault();
    setErro("");
    if (!cart.length) {
      setErro("Adicione pelo menos um produto ao pedido.");
      return;
    }
    if (!turnoSelecionado?.disponivel) {
      setErro(turnoSelecionado?.motivoIndisponibilidade || "Selecione um turno disponível.");
      return;
    }

    setEnviando(true);
    try {
      const order = await api.post("/pedidos", {
        dataRetirada: data,
        turnoRetirada: turno,
        observacao: observacao.trim() || null,
        itens: cart.map((item) => ({ produtoId: item.id, quantidade: item.quantidade })),
      });
      setCart([]);
      setCheckout(false);
      setCartOpen(false);
      setObservacao("");
      navigate("/pedidos", { state: { mensagem: `Pedido #${order.id} enviado com sucesso.` } });
    } catch (error) {
      setErro(error.message);
      if (error.status === 409 || error.status === 400) {
        setLoadingTurnos(true);
        setRefreshTurnos((value) => value + 1);
      }
    } finally {
      setEnviando(false);
    }
  }

  return <main className="catalog-page">
    <section className="catalog-hero">
      <div><span>PANIFICADORA GAVA</span><h1>Seja bem-vindo!</h1><p>Confira nosso catálogo, escolha seus produtos e faça sua encomenda.</p></div>
      <div className="catalog-hero-tag">Produtos fresquinhos</div>
    </section>

    <section className="catalog-content">
      <div className="catalog-heading">
        <div><small>CATÁLOGO</small><h2>Faça seu pedido</h2><p>Os preços e a disponibilidade são atualizados pela padaria.</p></div>
        <button className="primary-button" onClick={() => { setCartOpen(true); setCheckout(false); }}><ShoppingBag size={18} /> Meu pedido <b>{formatQuantity(quantidadeTotal)}</b></button>
      </div>
      <div className="catalog-tools">
        <label className="catalog-search"><Search size={18} /><input placeholder="Buscar produto..." value={busca} onChange={(event) => setBusca(event.target.value)} /></label>
        <div className="catalog-categories">{categorias.map((item) => <button key={item} className={categoria === item ? "active" : ""} onClick={() => setCategoria(item)}>{item}</button>)}</div>
      </div>
      {erro && !cartOpen && <div className="notice error"><AlertCircle size={18} />{erro}</div>}
      {loading ? <div className="empty-state">Carregando catálogo...</div>
        : filtrados.length === 0 ? <div className="empty-state"><Package size={36} /><h3>{produtos.length ? "Nenhum produto encontrado" : "Nosso catálogo está sendo preparado"}</h3><p>{produtos.length ? "Tente outra busca ou categoria." : "A equipe da padaria ainda não cadastrou produtos disponíveis."}</p></div>
          : <div className="catalog-grid">{filtrados.map((product) => <article className="product-card" key={product.id}>
            <div className="product-image">{product.imagem ? <img src={product.imagem} alt={product.nome} /> : <Package size={38} />}<span>{product.categoria}</span></div>
            <div className="product-body"><h3>{product.nome}</h3><p>{product.descricao || "Produto da Panificadora Gava."}</p>
              <small>{product.estoque > 0 ? `${formatQuantity(product.estoque)} ${product.unidadeMedida?.toLowerCase() || "unidades"} disponíveis` : "Indisponível"}</small>
              <div className="product-foot"><strong>{money(product.preco)}{product.unidadeMedida && product.unidadeMedida !== "UNIDADE" ? <small className="product-unit"> / {product.unidadeMedida.toLowerCase()}</small> : null}</strong>
                <button disabled={product.estoque <= 0} onClick={() => add(product)}><Plus size={17} /> Adicionar</button></div>
            </div>
          </article>)}</div>}
    </section>

    {cartOpen && <div className="modal-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) setCartOpen(false); }}>
      <section className="cart-modal">
        <header><div><small>PANIFICADORA GAVA</small><h2>{checkout ? "Finalizar encomenda" : "Meu pedido"}</h2></div><button className="icon-button" onClick={() => setCartOpen(false)} aria-label="Fechar carrinho"><X /></button></header>
        {!checkout ? <>
          {cart.length === 0 ? <div className="empty-state"><ShoppingBag size={34} /><h3>Seu pedido está vazio</h3><p>Adicione produtos do catálogo para continuar.</p></div>
            : <><div className="cart-lines">{cart.map((item) => <div className="cart-line" key={item.id}>
              <div className="cart-line-main"><b>{item.nome}</b><small>{money(item.preco)} por {item.unidadeMedida?.toLowerCase() || "unidade"}</small>
                <div className="quantity-control"><button type="button" aria-label={`Diminuir ${item.nome}`} onClick={() => adjustQuantity(item, -1)}><Minus size={14} /></button>
                  <input aria-label={`Quantidade de ${item.nome}`} type="number" min={quantityStep(item)} max={item.estoque} step={quantityStep(item)} value={item.quantidade} onChange={(event) => changeQuantity(item.id, event.target.value)} />
                  <button type="button" aria-label={`Aumentar ${item.nome}`} disabled={item.quantidade + quantityStep(item) > item.estoque + 0.000001} onClick={() => adjustQuantity(item, 1)}><Plus size={14} /></button>
                </div>
              </div><strong>{money(item.preco * item.quantidade)}</strong>
            </div>)}</div><div className="cart-total"><span>Total estimado</span><strong>{money(total)}</strong></div>
              <button className="primary-button full" onClick={openCheckout}>Continuar para retirada</button></>}
        </> : <form className="checkout-form" onSubmit={placeOrder}>
          <label>Data de retirada<input type="date" min={today()} value={data} onChange={(event) => changeDate(event.target.value)} required /></label>
          <label>Turno de retirada
            <select value={turno} onChange={(event) => setTurno(event.target.value)} required disabled={loadingTurnos || turnos.length === 0}>
              <option value="">{loadingTurnos ? "Consultando disponibilidade..." : "Selecione um turno"}</option>
              {turnos.map((slot) => <option key={slot.turno} value={slot.turno} disabled={!slot.disponivel}>
                {slot.turno === "MANHA" ? "Manhã" : slot.turno === "TARDE" ? "Tarde" : "Noite"} ({slot.horaInicio?.slice(0, 5)}–{slot.horaFim?.slice(0, 5)}) — {slot.disponivel ? `${slot.vagasDisponiveis} vagas` : slot.motivoIndisponibilidade}
              </option>)}
            </select>
          </label>
          {turnoSelecionado?.disponivel && <p className="checkout-availability">Há {turnoSelecionado.vagasDisponiveis} vagas para esse turno.</p>}
          {!loadingTurnos && turnos.length === 0 && <p className="checkout-unavailable">Não foi possível encontrar turnos configurados para essa data. Atualize a página ou entre em contato com a padaria.</p>}
          {!loadingTurnos && turnos.length > 0 && !turnos.some((slot) => slot.disponivel) && <p className="checkout-unavailable">Não há turnos disponíveis nessa data. Escolha outro dia.</p>}
          <label>Observações (opcional)<textarea rows="3" maxLength="1000" value={observacao} onChange={(event) => setObservacao(event.target.value)} placeholder="Alguma informação para a padaria?" /></label>
          <div className="checkout-summary"><span>{cart.length} produto(s) · total estimado</span><strong>{money(total)}</strong></div>
          {erro && <div className="notice error"><AlertCircle size={18} />{erro}</div>}
          <button className="primary-button full" disabled={!podeEnviar}>{enviando ? "Enviando pedido..." : loadingTurnos ? "Consultando turnos..." : "Confirmar pedido"}</button>
          <button className="secondary-button full" type="button" onClick={() => setCheckout(false)} disabled={enviando}>Voltar ao carrinho</button>
          <p className="checkout-note">O valor final é calculado e validado pelo sistema no momento do envio. A disponibilidade do estoque é confirmada novamente pela padaria.</p>
        </form>}
      </section>
    </div>}
  </main>;
}
