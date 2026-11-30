package com.optomist.backend_app.repository;

import java.util.UUID;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import com.optomist.backend_app.model.Holding;
import com.optomist.backend_app.model.Instrument;
import com.optomist.backend_app.model.enums.InstrumentType;

public interface InstrumentRepository extends JpaRepository<Instrument, UUID>{
    Optional<Instrument> findByTicker(String ticker);
    
    Optional<Instrument> findByTickerAndType(String ticker, InstrumentType type);
}
