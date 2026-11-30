package com.padaria.plataforma_padaria_back.repository;

import com.padaria.plataforma_padaria_back.model.ConfigTurno;
import com.padaria.plataforma_padaria_back.model.enums.TurnoEncomenda;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ConfigTurnoRepository extends JpaRepository<ConfigTurno, TurnoEncomenda> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from ConfigTurno t where t.turno = :turno")
    Optional<ConfigTurno> buscarPorTurnoComBloqueio(@Param("turno") TurnoEncomenda turno);
}
