package com.worldcupticket.ms_sales.service.impl;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import com.worldcupticket.ms_sales.domain.Stock;
import com.worldcupticket.ms_sales.dto.MatchCatalogDTO;
import com.worldcupticket.ms_sales.dto.StadiumSectorCatalogDTO;
import com.worldcupticket.ms_sales.dto.StockResponseDTO;
import com.worldcupticket.ms_sales.exception.InsufficientStockException;
import com.worldcupticket.ms_sales.exception.ResourceNotFoundException;
import com.worldcupticket.ms_sales.exception.SectorUnavailableException;
import com.worldcupticket.ms_sales.repository.StockRepository;
import com.worldcupticket.ms_sales.service.StockService;

import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class StockServiceImpl implements StockService {

    private final StockRepository stockRepository;
    private final RestTemplate restTemplate;

    @Override
    public Stock findByMatchIdAndSectorId(String matchId, String sectorId) {
        MatchCatalogDTO match = getMatchFromCatalog(matchId);
        boolean sectorExists = match.stadium().sectors().stream()
            .anyMatch(sector -> sector.id().equals(sectorId));
        if (!sectorExists) {
            throw new SectorUnavailableException();
        }

        return getOrCreateStockForMatch(matchId, match).stream()
            .filter(stock -> stock.getSectorId().equals(sectorId))
            .findFirst()
            .orElseThrow(SectorUnavailableException::new);
    }

    @Override
    @Transactional
    public void reserveStock(String matchId, String sectorId, Integer quantity) {
        if (quantity == null || quantity <= 0) {
            throw new InsufficientStockException(sectorId);
        }
        Stock stock = findByMatchIdAndSectorId(matchId, sectorId);
        int total = stock.getTotalCapacity() == null ? 0 : stock.getTotalCapacity();
        int sold = stock.getSoldTickets() == null ? 0 : stock.getSoldTickets();

        if (total <= 0 || sold + quantity > total) {
            throw new InsufficientStockException(sectorId);
        }

        stock.setSoldTickets(sold + quantity);
        stockRepository.save(stock);
    }

    @Override
    @Transactional
    public void releaseStock(String matchId, String sectorId, Integer quantity) {
        Stock stock = stockRepository.findByMatchIdAndSectorId(matchId, sectorId)
            .orElseThrow(() -> new ResourceNotFoundException("Stock", matchId + ":" + sectorId));
        int sold = stock.getSoldTickets() == null ? 0 : stock.getSoldTickets();
        int amount = quantity == null ? 0 : Math.max(0, quantity);
        stock.setSoldTickets(Math.max(0, sold - amount));
        stockRepository.save(stock);
    }

    @Override
    public List<StockResponseDTO> getAvailabilityByMatch(String matchId) {
        MatchCatalogDTO match = getMatchFromCatalog(matchId);
        Set<String> currentSectors = match.stadium().sectors().stream()
            .map(StadiumSectorCatalogDTO::id)
            .collect(Collectors.toSet());

        return getOrCreateStockForMatch(matchId, match).stream()
            .filter(stock -> currentSectors.contains(stock.getSectorId()))
            .map(stock -> {
                int total = stock.getTotalCapacity() == null ? 0 : stock.getTotalCapacity();
                int sold = stock.getSoldTickets() == null ? 0 : stock.getSoldTickets();
                return new StockResponseDTO(stock.getSectorId(), Math.max(0, total - sold));
            })
            .toList();
    }

    private List<Stock> getOrCreateStockForMatch(String matchId, MatchCatalogDTO match) {
        Map<String, Integer> capacities = match.stadium().sectors().stream()
            .collect(Collectors.toMap(
                StadiumSectorCatalogDTO::id,
                sector -> sector.capacity() == null ? 0 : sector.capacity(),
                (first, second) -> first));

        List<Stock> existing = new ArrayList<>(stockRepository.findByMatchId(matchId));
        Set<String> existingSectorIds = existing.stream()
            .map(Stock::getSectorId)
            .collect(Collectors.toCollection(HashSet::new));

        List<Stock> dirty = new ArrayList<>();
        for (Stock stock : existing) {
            Integer capacity = capacities.get(stock.getSectorId());
            if (capacity != null && !capacity.equals(stock.getTotalCapacity())) {
                stock.setTotalCapacity(capacity);
                dirty.add(stock);
            }
        }

        for (StadiumSectorCatalogDTO sector : match.stadium().sectors()) {
            if (existingSectorIds.contains(sector.id())) {
                continue;
            }
            Stock stock = new Stock();
            stock.setMatchId(matchId);
            stock.setSectorId(sector.id());
            stock.setTotalCapacity(sector.capacity() == null ? 0 : sector.capacity());
            stock.setSoldTickets(0);
            existing.add(stock);
            dirty.add(stock);
        }

        if (!dirty.isEmpty()) {
            stockRepository.saveAll(dirty);
        }
        return existing;
    }

    private MatchCatalogDTO getMatchFromCatalog(String matchId) {
        String url = "http://ms-catalog/api/catalog/matches/" + matchId;
        try {
            return restTemplate.getForObject(url, MatchCatalogDTO.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResourceNotFoundException("Match", matchId);
        }
    }

}
