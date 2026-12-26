package com.slotsense;

import java.util.*;
import java.util.stream.Collectors;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SlottingController {
    private final PickLineRepository pickLines;
    private final StockRepository stocks;
    private final BinRepository bins;

    public SlottingController(PickLineRepository pickLines, StockRepository stocks, BinRepository bins) {
        this.pickLines = pickLines;
        this.stocks = stocks;
        this.bins = bins;
    }

    record Suggestion(String product, long picks, String currentBin, String suggestedBin) {}
    record Report(List<Suggestion> suggestions, long before, long after, double savedPercent) {}
    private record Demand(Product product, long picks, Bin current) {}

    @GetMapping("/api/slotting")
    @Transactional(readOnly = true)
    public Report slotting() {
        // How many times each product has been picked
        Map<Long, Long> picks = pickLines.findAll().stream()
                .collect(Collectors.groupingBy(p -> p.getProduct().getId(), Collectors.counting()));

        // Nearest bin currently holding each product
        Map<Long, Stock> nearest = new HashMap<>();
        for (Stock s : stocks.findAll()) {
            if (s.getQuantity() > 0) {
                nearest.merge(s.getProduct().getId(), s,
                        (a, b) -> a.getBin().getDistance() <= b.getBin().getDistance() ? a : b);
            }
        }

        // Busiest products first, closest bins first (one product per bin)
        List<Demand> demand = nearest.values().stream()
                .map(s -> new Demand(s.getProduct(), picks.getOrDefault(s.getProduct().getId(), 0L), s.getBin()))
                .sorted(Comparator.comparingLong(Demand::picks).reversed()
                        .thenComparingInt(d -> d.current().getDistance()))
                .toList();
        List<Bin> closest = bins.findAll().stream()
                .sorted(Comparator.comparingInt(Bin::getDistance)).toList();

        List<Suggestion> result = new ArrayList<>();
        long before = 0, after = 0;
        for (int i = 0; i < Math.min(demand.size(), closest.size()); i++) {
            Demand d = demand.get(i);
            Bin target = closest.get(i);
            before += d.picks() * d.current().getDistance();
            after += d.picks() * target.getDistance();
            result.add(new Suggestion(d.product().getName(), d.picks(), d.current().getCode(), target.getCode()));
        }
        double saved = before == 0 ? 0 : Math.round((before - after) * 1000.0 / before) / 10.0;
        return new Report(result, before, after, saved);
    }
}
