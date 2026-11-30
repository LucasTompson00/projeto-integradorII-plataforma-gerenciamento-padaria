package com.padaria.plataforma_padaria_back.controller;

import com.padaria.plataforma_padaria_back.dto.PerfilClienteRequest;
import com.padaria.plataforma_padaria_back.dto.PerfilClienteResponse;
import com.padaria.plataforma_padaria_back.exception.RegraNegocioException;
import com.padaria.plataforma_padaria_back.model.Cliente;
import com.padaria.plataforma_padaria_back.repository.ClienteRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;

@RestController
@RequestMapping("/api/clientes")
public class ClienteController {
    private final ClienteRepository clientes;
    public ClienteController(ClienteRepository clientes) { this.clientes = clientes; }

    @GetMapping("/me")
    @Transactional(readOnly = true)
    public PerfilClienteResponse perfil(@AuthenticationPrincipal Jwt jwt) {
        Cliente c = buscarCliente(jwt);
        return new PerfilClienteResponse(c.getId(), c.getNome(), c.getEmail(), c.getTelefone(), "CLIENTE");
    }

    @PutMapping("/me")
    @Transactional
    public PerfilClienteResponse atualizar(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PerfilClienteRequest request) {
        Cliente c = buscarCliente(jwt);
        String email = request.email().trim().toLowerCase();
        if (!c.getEmail().equalsIgnoreCase(email) && clientes.existsByEmailIgnoreCase(email)) {
            throw new RegraNegocioException("Este e-mail já está em uso.", HttpStatus.CONFLICT);
        }
        c.setNome(request.nome().trim()); c.setEmail(email); c.setTelefone(request.telefone() == null ? null : request.telefone().trim());
        clientes.save(c);
        return new PerfilClienteResponse(c.getId(), c.getNome(), c.getEmail(), c.getTelefone(), "CLIENTE");
    }

    private Cliente buscarCliente(Jwt jwt) {
        Object id = jwt.getClaim("userId");
        return clientes.findById(((Number) id).longValue())
            .orElseThrow(() -> new RegraNegocioException("Cliente não encontrado.", HttpStatus.NOT_FOUND));
    }
}
