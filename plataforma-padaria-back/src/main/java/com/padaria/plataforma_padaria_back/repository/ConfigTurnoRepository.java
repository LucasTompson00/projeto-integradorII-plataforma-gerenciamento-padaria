package com.padaria.plataforma_padaria_back.repository;

import com.padaria.plataforma_padaria_back.model.ConfigTurno;
import com.padaria.plataforma_padaria_back.model.enums.TurnoEncomenda;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConfigTurnoRepository extends JpaRepository<ConfigTurno, TurnoEncomenda> {
}
