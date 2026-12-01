import { useCallback, useEffect, useMemo, useState } from "react";
import { Bell, CheckCheck, RefreshCw } from "lucide-react";
import { api } from "../../config/api";
import "./Notificacoes.css";

const formatDate = (value) => value ? new Date(value).toLocaleString("pt-BR") : "—";

export default function Notificacoes() {
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [reload, setReload] = useState(0);

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try { setItems(await api.get("/notificacoes")); }
    catch (err) { setError(err.message); }
    finally { setLoading(false); }
  }, []);

  useEffect(() => { let active = true; api.get("/notificacoes")
    .then((data) => { if (active) { setItems(data); setError(""); } })
    .catch((err) => { if (active) setError(err.message); })
    .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [reload]);

  const unread = useMemo(() => items.filter((item) => !item.lida).length, [items]);

  async function markOne(id) {
    setBusy(true); setError("");
    try { const updated = await api.patch(`/notificacoes/${id}/lida`, {});
      setItems((current) => current.map((item) => item.id === id ? updated : item));
    } catch (err) { setError(err.message); }
    finally { setBusy(false); }
  }

  async function markAll() {
    setBusy(true); setError("");
    try { await api.patch("/notificacoes/lidas", {}); await load(); }
    catch (err) { setError(err.message); }
    finally { setBusy(false); }
  }

  return <main className="notifications-page">
    <header className="notifications-heading">
      <div><small>COMUNICAÇÃO</small><h1>Notificações</h1><p>Acompanhe as atualizações e avisos do sistema.</p></div>
      <div className="notifications-actions">
        <button type="button" onClick={() => setReload((value) => value + 1)}><RefreshCw size={16}/> Atualizar</button>
        <button type="button" onClick={markAll} disabled={busy || unread === 0}><CheckCheck size={16}/> Marcar todas como lidas</button>
      </div>
    </header>
    <div className="notifications-summary">{unread} não lida(s) · {items.length} exibida(s)</div>
    {error && <div className="notifications-error" role="alert">{error}</div>}
    {loading ? <div className="notifications-empty">Carregando notificações...</div>
      : items.length === 0 ? <div className="notifications-empty"><Bell size={34}/><h2>Nenhuma notificação</h2><p>Quando houver atualizações, elas aparecerão aqui.</p></div>
      : <div className="notifications-list">{items.map((item) => <article key={item.id} className={`notification-card ${item.lida ? "is-read" : "is-unread"}`}>
        <div className="notification-icon"><Bell size={19}/></div>
        <div className="notification-content"><div className="notification-top"><strong>{item.pedidoId ? `Pedido #${item.pedidoId}` : "Aviso da padaria"}</strong><time>{formatDate(item.criadaEm)}</time></div>
          <p>{item.mensagem}</p>{!item.lida && <span className="notification-unread-label">Não lida</span>}</div>
        {!item.lida && <button type="button" className="notification-read-button" onClick={() => markOne(item.id)} disabled={busy}>Marcar como lida</button>}
      </article>)}</div>}
  </main>;
}
