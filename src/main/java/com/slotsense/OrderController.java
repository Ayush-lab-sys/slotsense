package com.slotsense;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final StockRepository stocks;
    private final CustomerOrderRepository orders;
    private final PalletRepository pallets;

    public OrderController(StockRepository stocks, CustomerOrderRepository orders,
                           PalletRepository pallets) {
        this.pallets = pallets;
        this.stocks = stocks;
        this.orders = orders;
    }

    record Item(Long productId, int quantity) {}
    record OrderRequest(List<Item> items) {}

    @PostMapping
    @Transactional
    public CustomerOrder create(@RequestBody OrderRequest request) {
        if (request.items() == null || request.items().isEmpty()
                || request.items().stream().anyMatch(i -> i.productId() == null || i.quantity() <= 0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid order");
        }
        CustomerOrder order = new CustomerOrder();
        // Always lock products in the same sequence to reduce deadlocks
        for (Item item : request.items().stream().sorted(Comparator.comparing(Item::productId)).toList()) {
            int needed = item.quantity();
            for (Stock s : stocks.findByProductIdAndQuantityGreaterThanOrderByBinDistance(item.productId(), 0)) {
                if (needed == 0) break;
                int take = Math.min(needed, s.getQuantity());
                s.add(-take);
                needed -= take;
                PickLine line = new PickLine(s.getProduct(), s.getBin(), take);
                line.setLpns(takeFromPallets(s, take));
                order.getPickList().add(line);
            }
            if (needed > 0) {
                // Throwing here rolls back the whole order
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Not enough stock");
            }
        }
        order.getPickList().sort(Comparator.comparingInt((PickLine p) -> p.getBin().getDistance()));
        return orders.save(order);
    }

    private String takeFromPallets(Stock stock, int needed) {
        List<String> used = new ArrayList<>();
        for (Pallet p : pallets.findByProductIdAndBinIdAndQuantityGreaterThanOrderById(
                stock.getProduct().getId(), stock.getBin().getId(), 0)) {
            if (needed == 0) break;
            int take = Math.min(needed, p.getQuantity());
            p.take(take);
            needed -= take;
            used.add(p.getLpn() + " (" + take + ")");
        }
        if (needed > 0) throw new ResponseStatusException(HttpStatus.CONFLICT, "Pallet stock mismatch");
        return String.join(", ", used);
    }
}
