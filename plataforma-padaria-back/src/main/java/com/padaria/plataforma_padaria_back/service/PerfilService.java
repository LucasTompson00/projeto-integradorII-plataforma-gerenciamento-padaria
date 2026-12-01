package com.padaria.plataforma_padaria_back.service;

import com.padaria.plataforma_padaria_back.dto.AlterarSenhaRequest;
import com.padaria.plataforma_padaria_back.dto.PerfilClienteRequest;
import com.padaria.plataforma_padaria_back.dto.PerfilClienteResponse;
import com.padaria.plataforma_padaria_back.dto.PerfilFuncionarioRequest;
import com.padaria.plataforma_padaria_back.dto.PerfilFuncionarioResponse;
import com.padaria.plataforma_padaria_back.exception.RegraNegocioException;
import com.padaria.plataforma_padaria_back.model.Cliente;
import com.padaria.plataforma_padaria_back.model.Funcionario;
import com.padaria.plataforma_padaria_back.repository.ClienteRepository;
import com.padaria.plataforma_padaria_back.repository.FuncionarioRepository;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PerfilService {
    private final ClienteRepository clientes;
    private final FuncionarioRepository funcionarios;
    private final PasswordEncoder passwordEncoder;

    public PerfilService(ClienteRepository clientes, FuncionarioRepository funcionarios,
                         PasswordEncoder passwordEncoder) {
        this.clientes = clientes;
        this.funcionarios = funcionarios;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public PerfilClienteResponse perfilCliente(Long id) {
        Cliente cliente = buscarClienteAtivo(id);
        return converter(cliente);
    }

    @Transactional
    public PerfilClienteResponse atualizarCliente(Long id, PerfilClienteRequest request) {
        Cliente cliente = buscarClienteAtivo(id);
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        clientes.findByEmailIgnoreCase(email)
            .filter(outro -> !outro.getId().equals(cliente.getId()))
            .ifPresent(outro -> {
                throw new RegraNegocioException("Este e-mail já está em uso por outra conta.", HttpStatus.CONFLICT);
            });

        cliente.setNome(request.nome().trim());
        cliente.setEmail(email);
        cliente.setTelefone(normalizarTelefone(request.telefone()));
        return converter(clientes.save(cliente));
    }

    @Transactional(readOnly = true)
    public PerfilFuncionarioResponse perfilFuncionario(Long id) {
        return converter(buscarFuncionarioAtivo(id));
    }

    @Transactional
    public PerfilFuncionarioResponse atualizarFuncionario(Long id, PerfilFuncionarioRequest request) {
        Funcionario funcionario = buscarFuncionarioAtivo(id);
        String usuario = request.usuario().trim();

        funcionarios.findByUsuarioIgnoreCase(usuario)
            .filter(outro -> !outro.getId().equals(funcionario.getId()))
            .ifPresent(outro -> {
                throw new RegraNegocioException("Este usuário já está em uso por outro funcionário.", HttpStatus.CONFLICT);
            });

        funcionario.setNome(request.nome().trim());
        funcionario.setUsuario(usuario);
        funcionario.setTelefone(normalizarTelefone(request.telefone()));
        return converter(funcionarios.save(funcionario));
    }

    @Transactional
    public void alterarSenhaCliente(Long id, AlterarSenhaRequest request) {
        Cliente cliente = buscarClienteAtivo(id);
        validarNovaSenha(request);
        if (!passwordEncoder.matches(request.senhaAtual(), cliente.getSenhaHash())) {
            throw new RegraNegocioException("A senha atual está incorreta.", HttpStatus.BAD_REQUEST);
        }
        cliente.setSenhaHash(passwordEncoder.encode(request.novaSenha()));
        clientes.save(cliente);
    }

    @Transactional
    public void alterarSenhaFuncionario(Long id, AlterarSenhaRequest request) {
        Funcionario funcionario = buscarFuncionarioAtivo(id);
        validarNovaSenha(request);
        if (!passwordEncoder.matches(request.senhaAtual(), funcionario.getSenhaHash())) {
            throw new RegraNegocioException("A senha atual está incorreta.", HttpStatus.BAD_REQUEST);
        }
        funcionario.setSenhaHash(passwordEncoder.encode(request.novaSenha()));
        funcionarios.save(funcionario);
    }

    private void validarNovaSenha(AlterarSenhaRequest request) {
        if (!request.novaSenha().equals(request.confirmacaoNovaSenha())) {
            throw new RegraNegocioException("A confirmação da nova senha não confere.", HttpStatus.BAD_REQUEST);
        }
        if (request.novaSenha().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new RegraNegocioException("A nova senha ultrapassa o limite de 72 bytes UTF-8.", HttpStatus.BAD_REQUEST);
        }
        if (request.novaSenha().equals(request.senhaAtual())) {
            throw new RegraNegocioException("A nova senha deve ser diferente da senha atual.", HttpStatus.BAD_REQUEST);
        }
    }

    private Cliente buscarClienteAtivo(Long id) {
        return clientes.findById(id)
            .filter(Cliente::getAtivo)
            .orElseThrow(() -> new RegraNegocioException("Cliente não encontrado ou inativo.", HttpStatus.NOT_FOUND));
    }

    private Funcionario buscarFuncionarioAtivo(Long id) {
        return funcionarios.findById(id)
            .filter(Funcionario::getAtivo)
            .orElseThrow(() -> new RegraNegocioException("Funcionário não encontrado ou inativo.", HttpStatus.NOT_FOUND));
    }

    private String normalizarTelefone(String telefone) {
        if (telefone == null || telefone.isBlank()) return null;
        return telefone.trim().replaceAll("\\s{2,}", " ");
    }

    private PerfilClienteResponse converter(Cliente c) {
        return new PerfilClienteResponse(c.getId(), c.getNome(), c.getEmail(), c.getTelefone(), "CLIENTE");
    }

    private PerfilFuncionarioResponse converter(Funcionario f) {
        return new PerfilFuncionarioResponse(f.getId(), f.getNome(), f.getUsuario(), f.getTelefone(), "FUNCIONARIO");
    }
}
