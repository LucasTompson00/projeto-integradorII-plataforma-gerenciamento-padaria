package com.padaria.plataforma_padaria_back.repository;

import com.padaria.plataforma_padaria_back.model.Produto;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProdutoRepository extends JpaRepository<Produto, Long> {
    List<Produto> findAllByAtivoTrueOrderByNomeAsc();
    List<Produto> findAllByOrderByNomeAsc();
    List<Produto> findAllByCategoriaIdAndAtivoTrueOrderByNomeAsc(Long categoriaId);
    long countByAtivoTrue();
    boolean existsByCategoriaIdAndAtivoTrue(Long categoriaId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Produto p where p.id = :id")
    Optional<Produto> buscarPorIdComBloqueio(@Param("id") Long id);
}
