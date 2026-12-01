package com.padaria.plataforma_padaria_back.service;

import com.padaria.plataforma_padaria_back.dto.FuncionarioAdminResponse;
import com.padaria.plataforma_padaria_back.dto.FuncionarioAtualizacaoRequest;
import com.padaria.plataforma_padaria_back.dto.FuncionarioCadastroRequest;
import com.padaria.plataforma_padaria_back.exception.RegraNegocioException;
import com.padaria.plataforma_padaria_back.model.Funcionario;
import com.padaria.plataforma_padaria_back.repository.FuncionarioRepository;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class FuncionarioAdministracaoService {
    private final FuncionarioRepository funcionarios;
    private final PasswordEncoder passwordEncoder;

    public FuncionarioAdministracaoService(FuncionarioRepository funcionarios, PasswordEncoder passwordEncoder) {
        this.funcionarios = funcionarios;
        this.passwordEncoder = passwordEncoder;
    }

    public List<FuncionarioAdminResponse> listar() {
        return funcionarios.findAllByOrderByNomeAsc().stream().map(this::converter).toList();
    }

    @Transactional
    public FuncionarioAdminResponse cadastrar(FuncionarioCadastroRequest request) {
        String usuario = request.usuario().trim();
        validarUsuarioDisponivel(usuario, null);
        validarSenha(request.senha());

        Funcionario funcionario = new Funcionario();
        funcionario.setNome(request.nome().trim());
        funcionario.setUsuario(usuario);
        funcionario.setTelefone(normalizarTelefone(request.telefone()));
        funcionario.setSenhaHash(passwordEncoder.encode(request.senha()));
        funcionario.setAtivo(true);
        funcionario.setAdministrador(false);
        return converter(funcionarios.save(funcionario));
    }

    @Transactional
    public FuncionarioAdminResponse atualizar(Long id, Long administradorId, FuncionarioAtualizacaoRequest request) {
        Funcionario funcionario = buscarGerenciavel(id, administradorId);
        String usuario = request.usuario().trim();
        validarUsuarioDisponivel(usuario, id);

        funcionario.setNome(request.nome().trim());
        funcionario.setUsuario(usuario);
        funcionario.setTelefone(normalizarTelefone(request.telefone()));
        if (request.novaSenha() != null && !request.novaSenha().isBlank()) {
            validarSenha(request.novaSenha());
            funcionario.setSenhaHash(passwordEncoder.encode(request.novaSenha()));
        }
        return converter(funcionarios.save(funcionario));
    }

    @Transactional
    public FuncionarioAdminResponse alterarAtivo(Long id, Long administradorId, boolean ativo) {
        Funcionario funcionario = buscarGerenciavel(id, administradorId);
        funcionario.setAtivo(ativo);
        return converter(funcionarios.save(funcionario));
    }

    private Funcionario buscarGerenciavel(Long id, Long administradorId) {
        Funcionario funcionario = funcionarios.findById(id)
            .orElseThrow(() -> new RegraNegocioException("Funcionário não encontrado.", HttpStatus.NOT_FOUND));
        if (Boolean.TRUE.equals(funcionario.getAdministrador())) {
            throw new RegraNegocioException("A conta do administrador principal não pode ser alterada por esta tela. Utilize Meu perfil.", HttpStatus.FORBIDDEN);
        }
        if (funcionario.getId().equals(administradorId)) {
            throw new RegraNegocioException("Você não pode desativar ou gerenciar sua própria conta por esta tela. Utilize Meu perfil.", HttpStatus.FORBIDDEN);
        }
        return funcionario;
    }

    private void validarUsuarioDisponivel(String usuario, Long idAtual) {
        boolean existe = idAtual == null
            ? funcionarios.existsByUsuarioIgnoreCase(usuario)
            : funcionarios.existsByUsuarioIgnoreCaseAndIdNot(usuario, idAtual);
        if (existe) throw new RegraNegocioException("Este usuário já está cadastrado.", HttpStatus.CONFLICT);
    }

    private void validarSenha(String senha) {
        if (senha == null || senha.length() < 8) {
            throw new RegraNegocioException("A senha deve possuir pelo menos 8 caracteres.", HttpStatus.BAD_REQUEST);
        }
        if (senha.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new RegraNegocioException("A senha não pode ultrapassar 72 bytes UTF-8.", HttpStatus.BAD_REQUEST);
        }
    }

    private String normalizarTelefone(String telefone) {
        return telefone == null || telefone.isBlank() ? null : telefone.trim();
    }

    private FuncionarioAdminResponse converter(Funcionario funcionario) {
        return new FuncionarioAdminResponse(
            funcionario.getId(), funcionario.getNome(), funcionario.getUsuario(), funcionario.getTelefone(),
            Boolean.TRUE.equals(funcionario.getAtivo()), Boolean.TRUE.equals(funcionario.getAdministrador()),
            funcionario.getCriadoEm()
        );
    }
}
