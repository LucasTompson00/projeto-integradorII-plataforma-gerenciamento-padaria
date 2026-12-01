package com.padaria.plataforma_padaria_back.controller;

import com.padaria.plataforma_padaria_back.dto.FuncionarioAdminResponse;
import com.padaria.plataforma_padaria_back.dto.FuncionarioAtivoRequest;
import com.padaria.plataforma_padaria_back.dto.FuncionarioAtualizacaoRequest;
import com.padaria.plataforma_padaria_back.dto.FuncionarioCadastroRequest;
import com.padaria.plataforma_padaria_back.service.FuncionarioAdministracaoService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.ResponseEntity;

@RestController
@RequestMapping("/api/admin/funcionarios")
public class AdminFuncionarioController {
    private final FuncionarioAdministracaoService service;

    public AdminFuncionarioController(FuncionarioAdministracaoService service) {
        this.service = service;
    }

    @GetMapping
    public List<FuncionarioAdminResponse> listar() {
        return service.listar();
    }

    @PostMapping
    public ResponseEntity<FuncionarioAdminResponse> cadastrar(@Valid @RequestBody FuncionarioCadastroRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.cadastrar(request));
    }

    @PutMapping("/{id}")
    public FuncionarioAdminResponse atualizar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt,
                                               @Valid @RequestBody FuncionarioAtualizacaoRequest request) {
        return service.atualizar(id, userId(jwt), request);
    }

    @PatchMapping("/{id}/ativo")
    public FuncionarioAdminResponse alterarAtivo(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt,
                                                  @Valid @RequestBody FuncionarioAtivoRequest request) {
        return service.alterarAtivo(id, userId(jwt), request.ativo());
    }

    private Long userId(Jwt jwt) {
        Object claim = jwt.getClaim("userId");
        if (!(claim instanceof Number number)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token sem identificação de usuário.");
        }
        return number.longValue();
    }
}
