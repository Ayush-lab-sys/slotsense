package com.slotsense;

import java.time.LocalDateTime;
import java.util.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/** Creates 8 weeks of made-up order history. Stock is not changed. */
@RestController
public class DemoController {
    private static final Map<Long, Long> BIN_OF = Map.of(1L, 6L, 2L, 2L, 3L, 1L, 4L, 5L, 5L, 3L);

    private final CustomerOrderRepository orders;
    private final ProductRepository products;
    private final BinRepository bins;

    public DemoController(CustomerOrderRepository orders, ProductRepository products, BinRepository bins) {
        this.orders = orders;
        this.products = products;
        this.bins = bins;
    }

    @PostMapping("/api/demo")
    @Transactional
    public String seed() {
        if (orders.count() > 0) return "Orders already exist, nothing added";
        LocalDateTime now = LocalDateTime.now();
        for (int week = 0; week < 8; week++) {
            boolean flip = (week / 2) % 2 == 0; // demand swaps every 2 weeks
            add(now, week, 20, 1L, 4L);   // cable + charger, bought together
            add(now, week, flip ? 25 : 8, 2L);
            add(now, week, flip ? 8 : 25, 3L);
            add(now, week, 10, 5L);
        }
        return "Demo history created";
    }

    private void add(LocalDateTime now, int weeksAgo, int count, Long... ids) {
        for (int i = 0; i < count; i++) {
            CustomerOrder order = new CustomerOrder(now.minusWeeks(weeksAgo));
            for (Long id : ids) {
                Bin bin = bins.findById(BIN_OF.get(id)).orElseThrow();
                order.getPickList().add(new PickLine(products.findById(id).orElseThrow(), bin, 1));
            }
            orders.save(order);
        }
    }
}
