import "./Login.css";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { useState } from "react";
import iconGava from "../../assets/icons/icon_gava.png";
import { api } from "../../config/api";
import { useAuth } from "../../auth/useAuth";

function Login() {
  const navigate = useNavigate();
  const location = useLocation();
  const { signIn } = useAuth();
  const [tipo, setTipo] = useState("CLIENTE");
  const [identificador, setIdentificador] = useState("");
  const [password, setPassword] = useState("");
  const [erro, setErro] = useState("");
  const [loading, setLoading] = useState(false);

  async function handleSubmit(e) {
    e.preventDefault(); setErro(""); setLoading(true);
    try {
      const endpoint = tipo === "CLIENTE" ? "/auth/login/cliente" : "/auth/login/funcionario";
      const body = tipo === "CLIENTE" ? { email: identificador.trim(), senha: password } : { usuario: identificador.trim(), senha: password };
      const result = await api.post(endpoint, body);
      signIn(result);
      navigate(result.usuario.tipo === "FUNCIONARIO" ? "/admin" : "/home", { replace: true });
    } catch (error) { setErro(error.message); }
    finally { setLoading(false); }
  }

  return (
    <main className="login-page">
      <section className="login-brand"><div className="brand-content"><div className="gava-icon"><img src={iconGava} alt="Logo da Panificadora Gava" /></div><span className="brand-symbol" /><p>Gestão simples e eficiente para o dia a dia da Panificadora Gava.</p></div><div className="brand-decoration decoration-one" /><div className="brand-decoration decoration-two" /><div className="brand-decoration decoration-three" /></section>
      <section className="login-container">
        <div className="login-header"><span>Bem-vindo</span><h2>Faça seu login</h2><p>{location.state?.mensagem || "Acesse sua conta para continuar."}</p></div>
        <div className="login-role-switch" role="group" aria-label="Tipo de acesso">
          <button type="button" className={tipo === "CLIENTE" ? "active" : ""} onClick={()=>{setTipo("CLIENTE");setIdentificador("");setErro("");}}>Cliente</button>
          <button type="button" className={tipo === "FUNCIONARIO" ? "active" : ""} onClick={()=>{setTipo("FUNCIONARIO");setIdentificador("");setErro("");}}>Funcionário</button>
        </div>
        <form className="login-form" onSubmit={handleSubmit}>
          <div className="input-group"><label htmlFor="identifier">{tipo === "CLIENTE" ? "E-mail" : "Usuário"}</label><input id="identifier" type={tipo === "CLIENTE" ? "email" : "text"} value={identificador} onChange={e=>setIdentificador(e.target.value)} autoComplete={tipo === "CLIENTE" ? "email" : "username"} required /></div>
          <div className="input-group"><label htmlFor="password">Senha</label><input id="password" type="password" value={password} onChange={e=>setPassword(e.target.value)} autoComplete="current-password" required /></div>
          {erro && <p className="erro-form" role="alert">{erro}</p>}
          <button className="login-button" type="submit" disabled={loading}>{loading ? "Entrando..." : "Entrar"}</button>
        </form>
        {tipo === "CLIENTE" && <div className="login-footer"><p>Ainda não possui uma conta? <Link to="/cadastro">Cadastrar-se</Link></p></div>}
      </section>
    </main>
  );
}
export default Login;
