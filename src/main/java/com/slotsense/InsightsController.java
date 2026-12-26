package com.slotsense;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class InsightsController {
    private final CustomerOrderRepository orders;
    private final ProductRepository products;
    private final BinRepository bins;
    private final StockRepository stocks;

    public InsightsController(CustomerOrderRepository orders, ProductRepository products,
                              BinRepository bins, StockRepository stocks) {
        this.orders = orders;
        this.products = products;
        this.bins = bins;
        this.stocks = stocks;
    }

    record ProductRow(String name, String label, double score, List<Integer> weekly) {}
    record PairRow(String first, String second, int together, double lift) {}
    record MoveRow(String product, String from, String to, String swapWith, double netSaving) {}
    record Insights(List<ProductRow> products, List<PairRow> pairs, List<MoveRow> moves,
                    List<Engine.Result> simulation) {}

    @GetMapping("/insights")
    @Transactional(readOnly = true)
    public Insights insights(@RequestParam(defaultValue = "100") int moveCost,
                             @RequestParam(defaultValue = "4") int horizon,
                             @RequestParam(defaultValue = "15") int minPairs) {
        List<CustomerOrder> all = orders.findAll();
        LocalDateTime latest = all.stream().map(CustomerOrder::getCreatedAt)
                .max(Comparator.naturalOrder()).orElse(LocalDateTime.now());

        List<Set<Long>> baskets = new ArrayList<>();
        TreeMap<Long, Map<Long, Integer>> byWeek = new TreeMap<>(); // key: minus weeks ago
        for (CustomerOrder o : all) {
            Set<Long> basket = o.getPickList().stream().map(p -> p.getProduct().getId())
                    .collect(Collectors.toSet());
            baskets.add(basket);
            long ago = Duration.between(o.getCreatedAt(), latest).toDays() / 7;
            basket.forEach(id -> byWeek.computeIfAbsent(-ago, k -> new HashMap<>()).merge(id, 1, Integer::sum));
        }
        List<Map<Long, Integer>> weeks = new ArrayList<>();
        if (!byWeek.isEmpty())
            for (long w = byWeek.firstKey(); w <= 0; w++) weeks.add(byWeek.getOrDefault(w, Map.of()));

        Map<Long, Product> byId = products.findAll().stream()
                .collect(Collectors.toMap(Product::getId, p -> p));
        Map<Integer, String> binCodes = bins.findAll().stream()
                .collect(Collectors.toMap(Bin::getDistance, Bin::getCode, (a, b) -> a, TreeMap::new));
        List<Integer> distances = List.copyOf(binCodes.keySet());

        // 6. Cold start: a new product borrows the average of its category
        Map<Long, Double> demand = new HashMap<>();
        List<ProductRow> rows = new ArrayList<>();
        for (Product p : byId.values()) {
            String label = Engine.label(weeks, p.getId());
            double score = Engine.score(weeks, p.getId());
            if (label.equals("NEW")) {
                score = byId.values().stream()
                        .filter(q -> Objects.equals(q.getCategory(), p.getCategory()))
                        .filter(q -> !Engine.label(weeks, q.getId()).equals("NEW"))
                        .mapToDouble(q -> Engine.score(weeks, q.getId())).average().orElse(0);
            }
            demand.put(p.getId(), score);
            rows.add(new ProductRow(p.getName(), label, Math.round(score * 10) / 10.0,
                    weeks.stream().map(w -> w.getOrDefault(p.getId(), 0)).toList()));
        }

        Map<Long, Integer> layout = new HashMap<>();
        for (Stock s : stocks.findAll())
            if (s.getQuantity() > 0)
                layout.merge(s.getProduct().getId(), s.getBin().getDistance(), Math::min);

        List<PairRow> pairs = Engine.pairs(baskets, minPairs, 2.0).stream()
                .map(x -> new PairRow(byId.get(x.first()).getName(), byId.get(x.second()).getName(),
                        x.together(), x.lift()))
                .toList();
        List<MoveRow> moves = new ArrayList<>();
        Map<Long, Integer> current = new HashMap<>(layout);
        for (Engine.Move m : Engine.moves(layout, demand, distances, horizon, moveCost)) {
            Long other = current.entrySet().stream().filter(e -> e.getValue() == m.to())
                    .map(Map.Entry::getKey).findFirst().orElse(null);
            current.put(m.product(), m.to());
            if (other != null) current.put(other, m.from());
            moves.add(new MoveRow(byId.get(m.product()).getName(), binCodes.get(m.from()),
                    binCodes.get(m.to()), other == null ? null : byId.get(other).getName(),
                    Math.round(m.netSaving())));
        }
        return new Insights(rows, pairs, moves,
                Engine.simulate(layout, weeks, distances, horizon, moveCost));
    }
}
