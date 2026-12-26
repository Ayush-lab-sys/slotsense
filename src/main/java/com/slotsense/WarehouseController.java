package com.slotsense;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class WarehouseController {
    private final ProductRepository products;
    private final BinRepository bins;
    private final StockRepository stocks;

    public WarehouseController(ProductRepository products, BinRepository bins, StockRepository stocks) {
        this.products = products;
        this.bins = bins;
        this.stocks = stocks;
    }

    record Receipt(Long productId, Long binId, int quantity) {}

    @GetMapping("/products")
    public List<Product> products() { return products.findAll(); }

    @GetMapping("/bins")
    public List<Bin> bins() { return bins.findAll(); }

    @GetMapping("/stock")
    public List<Stock> stock() { return stocks.findAll(); }

    @PostMapping("/stock/receive")
    @Transactional
    public Stock receive(@RequestBody Receipt r) {
        if (r.productId() == null || r.binId() == null || r.quantity() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid receipt");
        }
        Stock stock = stocks.findByProductIdAndBinId(r.productId(), r.binId())
                .orElseGet(() -> new Stock(
                        products.findById(r.productId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)),
                        bins.findById(r.binId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND))));
        stock.add(r.quantity());
        return stocks.save(stock);
    }
}
