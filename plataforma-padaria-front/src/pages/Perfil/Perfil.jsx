import { useEffect, useState } from "react";
import { KeyRound, Save, ShieldCheck, UserRound } from "lucide-react";
import { api } from "../../config/api";
import { useAuth } from "../../auth/useAuth";
import "./Perfil.css";

const emptyPassword = {
  senhaAtual: "",
  novaSenha: "",
  confirmacaoNovaSenha: "",
};

export default function Perfil() {
  const { user, updateUser } = useAuth();
  const isFuncionario = user?.tipo === "FUNCIONARIO";
  const profilePath = isFuncionario ? "/funcionarios/me" : "/clientes/me";
  const [form, setForm] = useState({ nome: "", email: "", usuario: "", telefone: "" });
  const [passwordForm, setPasswordForm] = useState(emptyPassword);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [changingPassword, setChangingPassword] = useState(false);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [passwordMessage, setPasswordMessage] = useState("");
  const [passwordError, setPasswordError] = useState("");

  useEffect(() => {
    let active = true;
    api.get(profilePath)
      .then((data) => {
        if (!active) return;
        setForm({
          nome: data.nome || "",
          email: data.email || "",
          usuario: data.usuario || "",
          telefone: data.telefone || "",
        });
      })
      .catch((requestError) => {
        if (active) setError(requestError.message);
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => { active = false; };
  }, [profilePath]);

  async function saveProfile(event) {
    event.preventDefault();
    setSaving(true);
    setMessage("");
    setError("");

    const payload = isFuncionario
      ? { nome: form.nome, usuario: form.usuario, telefone: form.telefone }
      : { nome: form.nome, email: form.email, telefone: form.telefone };

    try {
      const data = await api.put(profilePath, payload);
      setForm((current) => ({ ...current, ...data }));
      updateUser(data);
      setMessage("Seus dados foram atualizados com sucesso.");
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setSaving(false);
    }
  }

  async function changePassword(event) {
    event.preventDefault();
    setChangingPassword(true);
    setPasswordMessage("");
    setPasswordError("");

    if (passwordForm.novaSenha !== passwordForm.confirmacaoNovaSenha) {
      setPasswordError("A confirmação da nova senha não confere.");
      setChangingPassword(false);
      return;
    }
    if (new TextEncoder().encode(passwordForm.novaSenha).length > 72) {
      setPasswordError("A nova senha ultrapassa o limite de 72 bytes UTF-8.");
      setChangingPassword(false);
      return;
    }

    try {
      await api.put(`${profilePath}/senha`, passwordForm);
      setPasswordForm(emptyPassword);
      setPasswordMessage("Senha alterada com sucesso. Utilize a nova senha no próximo login.");
    } catch (requestError) {
      setPasswordError(requestError.message);
    } finally {
      setChangingPassword(false);
    }
  }

  return (
    <main className="profile-page">
      <header className="profile-heading">
        <span>{isFuncionario ? "ÁREA ADMINISTRATIVA" : "MINHA CONTA"}</span>
        <h1>Meu perfil</h1>
        <p>Consulte e atualize seus dados de acesso e contato.</p>
      </header>

      <section className="profile-panel" aria-labelledby="profile-data-title">
        <div className="profile-panel__title">
          <div className="profile-icon"><UserRound size={25} /></div>
          <div>
            <h2 id="profile-data-title">Dados pessoais</h2>
            <p>{isFuncionario ? "Informações da sua conta de funcionário." : "Informações utilizadas no seu cadastro e nos pedidos."}</p>
          </div>
        </div>

        {loading ? <p className="profile-feedback">Carregando seus dados...</p> : (
          <form onSubmit={saveProfile} className="profile-form">
            <label>
              Nome completo
              <input
                value={form.nome}
                maxLength={120}
                autoComplete="name"
                onChange={(event) => setForm((current) => ({ ...current, nome: event.target.value }))}
                required
              />
            </label>

            {isFuncionario ? (
              <label>
                Usuário de acesso
                <input
                  value={form.usuario}
                  minLength={3}
                  maxLength={60}
                  autoComplete="username"
                  pattern="[A-Za-z0-9._-]{3,60}"
                  title="Use de 3 a 60 caracteres: letras, números, ponto, hífen ou underline."
                  onChange={(event) => setForm((current) => ({ ...current, usuario: event.target.value }))}
                  required
                />
              </label>
            ) : (
              <label>
                E-mail
                <input
                  type="email"
                  value={form.email}
                  maxLength={254}
                  autoComplete="email"
                  onChange={(event) => setForm((current) => ({ ...current, email: event.target.value }))}
                  required
                />
              </label>
            )}

            <label>
              Telefone <span className="profile-optional">(opcional)</span>
              <input
                type="tel"
                inputMode="tel"
                value={form.telefone}
                maxLength={30}
                autoComplete="tel"
                placeholder="(11) 99999-9999"
                onChange={(event) => setForm((current) => ({ ...current, telefone: event.target.value }))}
              />
              <small>Informe DDD e número. Você pode deixar em branco.</small>
            </label>

            {message && <p className="profile-success" role="status">{message}</p>}
            {error && <p className="profile-error" role="alert">{error}</p>}
            <button className="profile-primary" disabled={saving}>
              <Save size={17} />{saving ? "Salvando..." : "Salvar dados"}
            </button>
          </form>
        )}
      </section>

      <section className="profile-panel" aria-labelledby="profile-password-title">
        <div className="profile-panel__title">
          <div className="profile-icon"><KeyRound size={25} /></div>
          <div>
            <h2 id="profile-password-title">Segurança da conta</h2>
            <p>Altere sua senha informando primeiro a senha atual.</p>
          </div>
        </div>

        <form onSubmit={changePassword} className="profile-form">
          <label>
            Senha atual
            <input
              type="password"
              value={passwordForm.senhaAtual}
              autoComplete="current-password"
              maxLength={72}
              onChange={(event) => setPasswordForm((current) => ({ ...current, senhaAtual: event.target.value }))}
              required
            />
          </label>
          <div className="profile-form__row">
            <label>
              Nova senha
              <input
                type="password"
                value={passwordForm.novaSenha}
                autoComplete="new-password"
                minLength={8}
                maxLength={72}
                onChange={(event) => setPasswordForm((current) => ({ ...current, novaSenha: event.target.value }))}
                required
              />
              <small>Use pelo menos 8 caracteres.</small>
            </label>
            <label>
              Confirmar nova senha
              <input
                type="password"
                value={passwordForm.confirmacaoNovaSenha}
                autoComplete="new-password"
                minLength={8}
                maxLength={72}
                onChange={(event) => setPasswordForm((current) => ({ ...current, confirmacaoNovaSenha: event.target.value }))}
                required
              />
            </label>
          </div>
          {passwordMessage && <p className="profile-success" role="status">{passwordMessage}</p>}
          {passwordError && <p className="profile-error" role="alert">{passwordError}</p>}
          <button className="profile-primary" disabled={changingPassword}>
            <ShieldCheck size={17} />{changingPassword ? "Alterando..." : "Alterar senha"}
          </button>
        </form>
      </section>
      <p className="profile-security-note">Sua senha é armazenada de forma criptografada. Nunca compartilhe sua senha com outras pessoas.</p>
    </main>
  );
}
