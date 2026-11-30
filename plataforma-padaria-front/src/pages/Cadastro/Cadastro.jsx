import "./Cadastro.css";
import { Link, useNavigate } from "react-router-dom";
import { useState } from "react";
import iconGava from "../../assets/icons/icon_gava.png";
import { api } from "../../config/api";

function Cadastro() {
  const navigate = useNavigate();
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [phone, setPhone] = useState("");
  const [password, setPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [erro, setErro] = useState("");
  const [loading, setLoading] = useState(false);

  async function handleSubmit(e) {
    e.preventDefault(); setErro("");
    if (password.length < 8) return setErro("A senha deve ter pelo menos 8 caracteres.");
    if (password !== confirmPassword) return setErro("As senhas não coincidem.");
    setLoading(true);
    try {
      await api.post("/auth/clientes", { nome: name.trim(), email: email.trim(), senha: password, telefone: phone.trim() || null });
      navigate("/login", { replace: true, state: { mensagem: "Cadastro realizado! Entre com seu e-mail e senha." } });
    } catch (error) { setErro(error.message); }
    finally { setLoading(false); }
  }

  return (
    <main className="register-page">
      <section className="register-brand"><div className="brand-content"><div className="gava-icon"><img src={iconGava} alt="Logo da Panificadora Gava" /></div><span className="brand-symbol" /><p>Faça seu pedido com praticidade e acompanhe tudo por aqui.</p></div><div className="brand-decoration decoration-one" /><div className="brand-decoration decoration-two" /><div className="brand-decoration decoration-three" /></section>
      <section className="register-container">
        <div className="register-header"><span>Panificadora Gava</span><h2>Crie sua conta</h2><p>Preencha seus dados para começar.</p></div>
        <form className="register-form" onSubmit={handleSubmit}>
          <div className="input-group"><label htmlFor="name">Nome completo</label><input id="name" value={name} onChange={e=>setName(e.target.value)} maxLength={120} autoComplete="name" required /></div>
          <div className="input-group"><label htmlFor="email">E-mail</label><input id="email" type="email" value={email} onChange={e=>setEmail(e.target.value)} maxLength={254} autoComplete="email" required /></div>
          <div className="input-group"><label htmlFor="phone">Telefone (opcional)</label><input id="phone" value={phone} onChange={e=>setPhone(e.target.value)} maxLength={30} autoComplete="tel" /></div>
          <div className="input-group"><label htmlFor="password">Senha</label><input id="password" type="password" value={password} onChange={e=>setPassword(e.target.value)} minLength={8} maxLength={72} autoComplete="new-password" required /></div>
          <div className="input-group"><label htmlFor="confirm-password">Confirmar senha</label><input id="confirm-password" type="password" value={confirmPassword} onChange={e=>setConfirmPassword(e.target.value)} minLength={8} maxLength={72} autoComplete="new-password" required /></div>
          {erro && <p className="erro-form" role="alert">{erro}</p>}
          <button className="register-button" type="submit" disabled={loading}>{loading ? "Criando conta..." : "Criar conta"}</button>
        </form>
        <div className="register-footer"><p>Já possui uma conta? <Link to="/login">Entrar</Link></p></div>
      </section>
    </main>
  );
}
export default Cadastro;
