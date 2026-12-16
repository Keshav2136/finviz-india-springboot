package com.keshav.finvizindia.repo;

import com.keshav.finvizindia.model.Stock;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StockRepository extends JpaRepository<Stock, Long> {
    Optional<Stock> findBySymbolIgnoreCase(String symbol);
    List<Stock> findAllByOrderBySectorAscSymbolAsc();
}
