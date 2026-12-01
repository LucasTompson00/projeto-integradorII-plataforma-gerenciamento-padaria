package com.padaria.plataforma_padaria_back;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.padaria.plataforma_padaria_back.dto.FuncionarioAtualizacaoRequest;
import com.padaria.plataforma_padaria_back.dto.FuncionarioCadastroRequest;
import com.padaria.plataforma_padaria_back.exception.RegraNegocioException;
import com.padaria.plataforma_padaria_back.model.Funcionario;
import com.padaria.plataforma_padaria_back.repository.FuncionarioRepository;
import com.padaria.plataforma_padaria_back.service.FuncionarioAdministracaoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class FuncionarioAdministracaoServiceTests {
    @Autowired private FuncionarioAdministracaoService service;
    @Autowired private FuncionarioRepository funcionarios;
    @Autowired private PasswordEncoder passwordEncoder;

    @BeforeEach
    void limparFuncionarios() {
        funcionarios.deleteAll();
    }

    @Test
    void novoFuncionarioEComumESenhaFicaCriptografada() {
        var response = service.cadastrar(new FuncionarioCadastroRequest(
            "Funcionário de Teste", "func.teste", "SenhaSegura123", "11999998888"
        ));

        Funcionario salvo = funcionarios.findById(response.id()).orElseThrow();
        assertFalse(response.administrador());
        assertFalse(Boolean.TRUE.equals(salvo.getAdministrador()));
        assertNotEquals("SenhaSegura123", salvo.getSenhaHash());
        assertTrue(passwordEncoder.matches("SenhaSegura123", salvo.getSenhaHash()));
    }

    @Test
    void usuarioDuplicadoNaoPodeSerCadastrado() {
        service.cadastrar(new FuncionarioCadastroRequest(
            "Primeiro Funcionário", "func.duplicado", "SenhaSegura123", null
        ));

        RegraNegocioException error = assertThrows(RegraNegocioException.class, () ->
            service.cadastrar(new FuncionarioCadastroRequest(
                "Segundo Funcionário", "FUNC.DUPLICADO", "OutraSenha123", null
            ))
        );
        assertEquals(409, error.getStatus().value());
    }

    @Test
    void contaDoAdministradorPrincipalNaoPodeSerDesativadaPelaGestaoDeFuncionarios() {
        Funcionario admin = new Funcionario();
        admin.setNome("Administrador Principal");
        admin.setUsuario("admin.principal");
        admin.setSenhaHash(passwordEncoder.encode("SenhaSegura123"));
        admin.setAtivo(true);
        admin.setAdministrador(true);
        admin = funcionarios.saveAndFlush(admin);
        Long adminId = admin.getId();

        assertThrows(RegraNegocioException.class, () -> service.alterarAtivo(adminId, 999L, false));
        assertTrue(funcionarios.findById(adminId).orElseThrow().getAtivo());
    }

    @Test
    void funcionarioPodeSerEditadoSemAlterarSenhaQuandoCampoFicaVazio() {
        var criado = service.cadastrar(new FuncionarioCadastroRequest(
            "Funcionário", "func.editavel", "SenhaSegura123", null
        ));
        String senhaOriginal = funcionarios.findById(criado.id()).orElseThrow().getSenhaHash();

        var atualizado = service.atualizar(criado.id(), 999L, new FuncionarioAtualizacaoRequest(
            "Funcionário Atualizado", "func.editavel2", "11988887777", ""
        ));

        Funcionario salvo = funcionarios.findById(criado.id()).orElseThrow();
        assertEquals("Funcionário Atualizado", atualizado.nome());
        assertEquals(senhaOriginal, salvo.getSenhaHash());
    }
}
