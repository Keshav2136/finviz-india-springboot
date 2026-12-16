package com.keshav.finvizindia.repo;

import com.keshav.finvizindia.model.QuoteSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface QuoteSnapshotRepository extends JpaRepository<QuoteSnapshot, Long> {
    Optional<QuoteSnapshot> findTopBySymbolOrderByFetchedAtDescIdDesc(String symbol);
    List<QuoteSnapshot> findTop20BySymbolOrderByFetchedAtDescIdDesc(String symbol);
}
