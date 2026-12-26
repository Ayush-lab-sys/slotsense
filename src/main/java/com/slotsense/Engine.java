package com.slotsense;

import java.util.*;

/** All decision logic, in plain Java. Weeks are ordered oldest first. */
public final class Engine {
    public record Pair(long first, long second, int together, double lift) {}
    public record Move(long product, int from, int to, double netSaving) {}
    public record Result(String strategy, long walking, long moving, long total) {}

    // 1. Pairs bought together more often than chance explains
    public static List<Pair> pairs(List<Set<Long>> orders, int minCount, double minLift) {
        Map<Long, Integer> single = new HashMap<>();
        Map<List<Long>, Integer> both = new HashMap<>();
        for (Set<Long> order : orders) {
            List<Long> ids = new ArrayList<>(new TreeSet<>(order));
            for (int i = 0; i < ids.size(); i++) {
                single.merge(ids.get(i), 1, Integer::sum);
                for (int j = i + 1; j < ids.size(); j++)
                    both.merge(List.of(ids.get(i), ids.get(j)), 1, Integer::sum);
            }
        }
        List<Pair> result = new ArrayList<>();
        both.forEach((k, n) -> {
            double lift = (double) n * orders.size() / ((double) single.get(k.get(0)) * single.get(k.get(1)));
            if (n >= minCount && lift >= minLift)
                result.add(new Pair(k.get(0), k.get(1), n, Math.round(lift * 100) / 100.0));
        });
        result.sort(Comparator.comparingDouble(Pair::lift).reversed());
        return result;
    }

    private static int at(List<Map<Long, Integer>> weeks, int i, long id) {
        return weeks.get(i).getOrDefault(id, 0);
    }

    // 2. Behaviour over the last 4 weeks
    public static String label(List<Map<Long, Integer>> weeks, long id) {
        if (weeks.stream().noneMatch(w -> w.containsKey(id))) return "NEW";
        int n = weeks.size();
        if (n < 4) return "NOT ENOUGH DATA";
        double[] v = new double[4];
        for (int i = 0; i < 4; i++) v[i] = at(weeks, n - 4 + i, id);
        double mean = (v[0] + v[1] + v[2] + v[3]) / 4;
        if (v[2] + v[3] < 0.5 * (v[0] + v[1])) return "FADING";
        double variance = 0;
        for (double x : v) variance += (x - mean) * (x - mean) / 4;
        return mean == 0 || Math.sqrt(variance) / mean > 0.5 ? "SPIKY" : "STEADY";
    }

    // 3. Recent weeks count more: 40%, 30%, 20%, 10%
    public static double score(List<Map<Long, Integer>> weeks, long id) {
        double[] weight = {0.4, 0.3, 0.2, 0.1};
        double sum = 0, used = 0;
        for (int i = 0; i < Math.min(4, weeks.size()); i++) {
            sum += weight[i] * at(weeks, weeks.size() - 1 - i, id);
            used += weight[i];
        }
        return used == 0 ? 0 : sum / used;
    }

    // 4. Keep taking the best swap while it pays back the cost of moving
    public static List<Move> moves(Map<Long, Integer> layout, Map<Long, Double> demand,
                                   List<Integer> bins, int horizon, int moveCost) {
        Map<Long, Integer> now = new TreeMap<>(layout);
        List<Move> result = new ArrayList<>();
        while (true) {
            Move best = null;
            Long bestOther = null;
            for (long p : now.keySet()) {
                for (int target : bins) {
                    int from = now.get(p);
                    if (target == from) continue;
                    Long other = now.entrySet().stream().filter(e -> e.getValue() == target)
                            .map(Map.Entry::getKey).findFirst().orElse(null);
                    double saving = (demand.getOrDefault(p, 0.0)
                            - (other == null ? 0 : demand.getOrDefault(other, 0.0))) * (from - target);
                    double net = saving * horizon - (other == null ? moveCost : 2 * moveCost);
                    if (net > 0 && (best == null || net > best.netSaving())) {
                        best = new Move(p, from, target, net);
                        bestOther = other;
                    }
                }
            }
            if (best == null) return result;
            now.put(best.product(), best.to());
            if (bestOther != null) now.put(bestOther, best.from());
            result.add(best);
        }
    }

    // 5. Each week is judged on a layout chosen only from earlier weeks
    public static List<Result> simulate(Map<Long, Integer> start, List<Map<Long, Integer>> weeks,
                                        List<Integer> bins, int horizon, int moveCost) {
        List<Result> results = new ArrayList<>();
        for (String strategy : List.of("Never move", "Rearrange every week", "Move only if it pays off")) {
            Map<Long, Integer> layout = new HashMap<>(start);
            long walking = 0, moving = 0;
            for (int w = 1; w < weeks.size(); w++) {
                List<Map<Long, Integer>> past = weeks.subList(0, w);
                Map<Long, Double> demand = new HashMap<>();
                for (long id : layout.keySet())
                    demand.put(id, strategy.startsWith("Rearrange") ? at(past, w - 1, id) : score(past, id));
                if (!strategy.startsWith("Never")) {
                    // "Every week" ignores moving cost when deciding, but still pays it
                    int decisionCost = strategy.startsWith("Rearrange") ? 0 : moveCost;
                    for (Move m : moves(layout, demand, bins, horizon, decisionCost)) {
                        Long other = layout.entrySet().stream().filter(e -> e.getValue() == m.to())
                                .map(Map.Entry::getKey).findFirst().orElse(null);
                        layout.put(m.product(), m.to());
                        if (other != null) layout.put(other, m.from());
                        moving += (other == null ? 1L : 2L) * moveCost;
                    }
                }
                for (var e : layout.entrySet()) walking += (long) at(weeks, w, e.getKey()) * e.getValue();
            }
            results.add(new Result(strategy, walking, moving, walking + moving));
        }
        return results;
    }
}
