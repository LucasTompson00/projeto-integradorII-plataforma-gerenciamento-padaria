package com.padaria.plataforma_padaria_back.service;

import com.padaria.plataforma_padaria_back.dto.CategoriaRequest;
import com.padaria.plataforma_padaria_back.dto.CategoriaResponse;
import com.padaria.plataforma_padaria_back.exception.RegraNegocioException;
import com.padaria.plataforma_padaria_back.model.CategoriaProduto;
import com.padaria.plataforma_padaria_back.repository.CategoriaProdutoRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoriaService {
    private final CategoriaProdutoRepository repository;
    public CategoriaService(CategoriaProdutoRepository repository) { this.repository = repository; }
    @Transactional(readOnly = true) public List<CategoriaResponse> listarAtivas() { return repository.findAll().stream().filter(CategoriaProduto::getAtivo).map(this::map).toList(); }
    @Transactional(readOnly = true) public List<CategoriaResponse> listarTodas() { return repository.findAll().stream().map(this::map).toList(); }
    @Transactional public CategoriaResponse salvar(Long id, CategoriaRequest r) {
        CategoriaProduto c = id == null ? new CategoriaProduto() : repository.findById(id).orElseThrow(() -> new RegraNegocioException("Categoria não encontrada.", HttpStatus.NOT_FOUND));
        c.setNome(r.nome().trim()); c.setDescricao(r.descricao()); if (r.ativo()!=null) c.setAtivo(r.ativo());
        return map(repository.save(c));
    }
    @Transactional public void desativar(Long id) { CategoriaProduto c=repository.findById(id).orElseThrow(() -> new RegraNegocioException("Categoria não encontrada.", HttpStatus.NOT_FOUND)); c.setAtivo(false); repository.save(c); }
    private CategoriaResponse map(CategoriaProduto c) { return new CategoriaResponse(c.getId(),c.getNome(),c.getDescricao(),c.getAtivo()); }
}
