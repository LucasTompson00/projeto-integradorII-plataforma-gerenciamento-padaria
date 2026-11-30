package com.padaria.plataforma_padaria_back.service;

import com.padaria.plataforma_padaria_back.dto.CategoriaRequest;
import com.padaria.plataforma_padaria_back.dto.CategoriaResponse;
import com.padaria.plataforma_padaria_back.exception.RegraNegocioException;
import com.padaria.plataforma_padaria_back.model.CategoriaProduto;
import com.padaria.plataforma_padaria_back.repository.CategoriaProdutoRepository;
import com.padaria.plataforma_padaria_back.repository.ProdutoRepository;
import java.util.List;
import java.util.Objects;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoriaService {
    private final CategoriaProdutoRepository categorias;
    private final ProdutoRepository produtos;

    public CategoriaService(CategoriaProdutoRepository categorias, ProdutoRepository produtos) {
        this.categorias = categorias;
        this.produtos = produtos;
    }

    @Transactional(readOnly = true)
    public List<CategoriaResponse> listarAtivas() {
        return categorias.findAll(Sort.by(Sort.Direction.ASC, "nome")).stream()
            .filter(categoria -> Boolean.TRUE.equals(categoria.getAtivo()))
            .map(this::mapear)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<CategoriaResponse> listarTodas() {
        return categorias.findAll(Sort.by(Sort.Direction.ASC, "nome")).stream()
            .map(this::mapear)
            .toList();
    }

    @Transactional
    public CategoriaResponse salvar(Long id, CategoriaRequest request) {
        String nome = request.nome().trim();
        CategoriaProduto categoria = id == null
            ? new CategoriaProduto()
            : categorias.findById(id).orElseThrow(() ->
                new RegraNegocioException("Categoria não encontrada.", HttpStatus.NOT_FOUND));

        categorias.findByNomeIgnoreCase(nome).ifPresent(existente -> {
            if (!Objects.equals(existente.getId(), categoria.getId())) {
                throw new RegraNegocioException("Já existe uma categoria com esse nome.", HttpStatus.CONFLICT);
            }
        });

        boolean seraAtiva = request.ativo() == null
            ? Boolean.TRUE.equals(categoria.getAtivo()) || id == null
            : request.ativo();
        if (!seraAtiva && categoria.getId() != null
            && produtos.existsByCategoriaIdAndAtivoTrue(categoria.getId())) {
            throw new RegraNegocioException(
                "Não é possível desativar esta categoria enquanto houver produtos ativos vinculados. Reclassifique ou desative esses produtos primeiro.",
                HttpStatus.CONFLICT);
        }

        categoria.setNome(nome);
        categoria.setDescricao(request.descricao() == null || request.descricao().isBlank()
            ? null : request.descricao().trim());
        categoria.setAtivo(seraAtiva);
        return mapear(categorias.save(categoria));
    }

    @Transactional
    public void desativar(Long id) {
        CategoriaProduto categoria = categorias.findById(id).orElseThrow(() ->
            new RegraNegocioException("Categoria não encontrada.", HttpStatus.NOT_FOUND));
        if (produtos.existsByCategoriaIdAndAtivoTrue(id)) {
            throw new RegraNegocioException(
                "Não é possível desativar esta categoria enquanto houver produtos ativos vinculados. Reclassifique ou desative esses produtos primeiro.",
                HttpStatus.CONFLICT);
        }
        categoria.setAtivo(false);
        categorias.save(categoria);
    }

    private CategoriaResponse mapear(CategoriaProduto categoria) {
        return new CategoriaResponse(categoria.getId(), categoria.getNome(), categoria.getDescricao(), categoria.getAtivo());
    }
}
