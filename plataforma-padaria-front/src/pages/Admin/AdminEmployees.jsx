import { useCallback, useEffect, useMemo, useState } from "react";
import { KeyRound, Pencil, Plus, RefreshCw, ShieldCheck, UserRound, UserRoundX, Users, UserX } from "lucide-react";
import { api } from "../../config/api";
import "./AdminEmployees.css";

const emptyForm = { nome: "", usuario: "", telefone: "", senha: "", novaSenha: "" };

function PageHeader({ onAdd }) {
  return <header className="admin-page-header">
    <div><small>ADMINISTRAÇÃO</small><h1>Funcionários</h1><p>Crie e gerencie os acessos da equipe da padaria.</p></div>
    <button className="admin-primary" onClick={onAdd}><Plus size={17} /> Novo funcionário</button>
  </header>;
}

export default function AdminEmployees() {
  const [employees, setEmployees] = useState([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const [reload, setReload] = useState(0);
  const [filter, setFilter] = useState("TODOS");
  const [search, setSearch] = useState("");
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState(emptyForm);
  const [modalOpen, setModalOpen] = useState(false);

  const refresh = useCallback(() => setReload((value) => value + 1), []);

  useEffect(() => {
    let active = true;
    api.get("/admin/funcionarios")
      .then((data) => { if (active) { setEmployees(data); setError(""); } })
      .catch((err) => { if (active) setError(err.message); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [reload]);

  const visible = useMemo(() => employees.filter((employee) => {
    const term = search.trim().toLocaleLowerCase("pt-BR");
    const matchesText = !term || [employee.nome, employee.usuario, employee.telefone].some((value) => (value || "").toLocaleLowerCase("pt-BR").includes(term));
    const matchesStatus = filter === "TODOS" || (filter === "ATIVOS" && employee.ativo) || (filter === "INATIVOS" && !employee.ativo);
    return matchesText && matchesStatus;
  }), [employees, search, filter]);

  function openCreate() {
    setEditing(null);
    setForm(emptyForm);
    setError("");
    setSuccess("");
    setModalOpen(true);
  }

  function openEdit(employee) {
    setEditing(employee);
    setForm({ nome: employee.nome || "", usuario: employee.usuario || "", telefone: employee.telefone || "", senha: "", novaSenha: "" });
    setError("");
    setSuccess("");
    setModalOpen(true);
  }

  async function save(event) {
    event.preventDefault();
    setSaving(true);
    setError("");
    setSuccess("");
    try {
      if (editing) {
        await api.put(`/admin/funcionarios/${editing.id}`, {
          nome: form.nome.trim(), usuario: form.usuario.trim(), telefone: form.telefone.trim(),
          novaSenha: form.novaSenha.trim() || null,
        });
        setSuccess("Funcionário atualizado com sucesso.");
      } else {
        await api.post("/admin/funcionarios", {
          nome: form.nome.trim(), usuario: form.usuario.trim(), telefone: form.telefone.trim(), senha: form.senha,
        });
        setSuccess("Funcionário cadastrado com sucesso.");
      }
      setModalOpen(false);
      refresh();
    } catch (err) { setError(err.message); }
    finally { setSaving(false); }
  }

  async function toggleActive(employee) {
    const next = !employee.ativo;
    const action = next ? "reativar" : "desativar";
    if (!window.confirm(`Deseja ${action} o acesso de ${employee.nome}?`)) return;
    setError("");
    setSuccess("");
    try {
      await api.patch(`/admin/funcionarios/${employee.id}/ativo`, { ativo: next });
      setSuccess(`Acesso de ${employee.nome} ${next ? "reativado" : "desativado"} com sucesso.`);
      refresh();
    } catch (err) { setError(err.message); }
  }

  const ativos = employees.filter((employee) => employee.ativo).length;
  const inativos = employees.length - ativos;

  return <main className="admin-page admin-employees-page">
    <PageHeader onAdd={openCreate} />
    {error && !modalOpen && <div className="admin-error" role="alert">{error}</div>}
    {success && <div className="admin-employees-success" role="status">{success}</div>}
    <section className="admin-employees-summary">
      <article><Users size={19} /><span>Total de contas</span><strong>{employees.length}</strong></article>
      <article><ShieldCheck size={19} /><span>Ativos</span><strong>{ativos}</strong></article>
      <article><UserX size={19} /><span>Inativos</span><strong>{inativos}</strong></article>
    </section>
    <div className="admin-toolbar">
      <label className="admin-search"><UserRound size={17} /><input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Buscar por nome, usuário ou telefone..." /></label>
      <label className="admin-filter">Status<select value={filter} onChange={(event) => setFilter(event.target.value)}><option value="TODOS">Todos</option><option value="ATIVOS">Ativos</option><option value="INATIVOS">Inativos</option></select></label>
      <button type="button" className="admin-secondary" onClick={refresh}><RefreshCw size={15} /> Atualizar</button>
    </div>
    {loading ? <p>Carregando funcionários...</p> : visible.length === 0 ? <div className="admin-empty">Nenhum funcionário encontrado.</div> :
      <div className="admin-table-wrap"><table className="admin-table admin-employees-table"><thead><tr><th>Funcionário</th><th>Usuário</th><th>Telefone</th><th>Perfil</th><th>Status</th><th>Ações</th></tr></thead><tbody>
        {visible.map((employee) => <tr key={employee.id} className={!employee.ativo ? "admin-row-inactive" : ""}>
          <td><strong>{employee.nome}</strong>{employee.criadoEm && <small>Cadastro: {new Date(employee.criadoEm).toLocaleDateString("pt-BR")}</small>}</td>
          <td>{employee.usuario}</td><td>{employee.telefone || "—"}</td>
          <td>{employee.administrador ? <span className="admin-employee-role admin-employee-role--admin"><ShieldCheck size={13} /> Administrador principal</span> : <span className="admin-employee-role">Funcionário</span>}</td>
          <td><span className={`admin-status ${employee.ativo ? "active" : "inactive"}`}>{employee.ativo ? "Ativo" : "Inativo"}</span></td>
          <td>{employee.administrador ? <span className="muted">Gerenciado em Meu perfil</span> : <div className="admin-actions"><button type="button" onClick={() => openEdit(employee)}><Pencil size={13} /> Editar</button><button type="button" className={employee.ativo ? "danger" : "success"} onClick={() => toggleActive(employee)}>{employee.ativo ? <><UserRoundX size={13} /> Desativar</> : <><ShieldCheck size={13} /> Reativar</>}</button></div>}</td>
        </tr>)}
      </tbody></table></div>}

    {modalOpen && <div className="admin-modal-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget && !saving) setModalOpen(false); }}>
      <form className="admin-modal admin-employee-modal" onSubmit={save}>
        <div className="admin-modal-head"><div><small>CONTROLE DE ACESSO</small><h2>{editing ? "Editar funcionário" : "Novo funcionário"}</h2></div><button type="button" aria-label="Fechar" onClick={() => setModalOpen(false)}>×</button></div>
        {error && <div className="admin-error" role="alert">{error}</div>}
        <div className="admin-form-grid">
          <label>Nome completo<input value={form.nome} onChange={(event) => setForm((current) => ({ ...current, nome: event.target.value }))} maxLength={120} autoComplete="name" required /></label>
          <label>Usuário de acesso<input value={form.usuario} onChange={(event) => setForm((current) => ({ ...current, usuario: event.target.value }))} minLength={3} maxLength={60} pattern="[A-Za-z0-9._-]{3,60}" title="Use letras, números, ponto, hífen ou underline." autoComplete="off" required /></label>
          <label>Telefone (opcional)<input type="tel" value={form.telefone} onChange={(event) => setForm((current) => ({ ...current, telefone: event.target.value }))} maxLength={30} placeholder="(11) 99999-9999" /></label>
          {!editing && <label>Senha inicial<input type="password" value={form.senha} onChange={(event) => setForm((current) => ({ ...current, senha: event.target.value }))} minLength={8} maxLength={72} autoComplete="new-password" required /><small>Mínimo de 8 caracteres.</small></label>}
          {editing && <label className="admin-employee-password-field"><span>Nova senha (opcional)</span><input type="password" value={form.novaSenha} onChange={(event) => setForm((current) => ({ ...current, novaSenha: event.target.value }))} minLength={8} maxLength={72} autoComplete="new-password" /><small>Deixe em branco para manter a senha atual.</small></label>}
        </div>
        <div className="admin-employee-security-note"><KeyRound size={16} /><span>As senhas são armazenadas com BCrypt. O novo funcionário terá acesso administrativo, mas não poderá gerenciar outras contas.</span></div>
        <div className="admin-modal-actions"><button type="button" className="admin-secondary" onClick={() => setModalOpen(false)} disabled={saving}>Cancelar</button><button className="admin-primary" type="submit" disabled={saving}>{saving ? "Salvando..." : editing ? "Salvar alterações" : "Criar funcionário"}</button></div>
      </form>
    </div>}
  </main>;
}
