package com.slotsense;

import java.util.Comparator;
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
    private final PalletRepository pallets;

    public WarehouseController(ProductRepository products, BinRepository bins, StockRepository stocks,
                               PalletRepository pallets) {
        this.pallets = pallets;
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

    // Creates a pallet with its own LPN. Without a bin, the system chooses one (putaway).
    @PostMapping("/stock/receive")
    @Transactional
    public Pallet receive(@RequestBody Receipt r) {
        if (r.productId() == null || r.quantity() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid receipt");
        }
        Product product = products.findById(r.productId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        Bin bin = r.binId() == null ? putawayBin(product.getId())
                : bins.findById(r.binId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        Stock stock = stocks.findByProductIdAndBinId(product.getId(), bin.getId())
                .orElseGet(() -> new Stock(product, bin));
        stock.add(r.quantity());
        stocks.save(stock);
        Pallet pallet = pallets.save(new Pallet(product, bin, r.quantity()));
        pallet.assignLpn();
        return pallet;
    }

    // Nearest bin already holding the product, else the nearest empty bin
    private Bin putawayBin(Long productId) {
        List<Stock> used = stocks.findAll().stream().filter(s -> s.getQuantity() > 0).toList();
        return used.stream().filter(s -> s.getProduct().getId().equals(productId)).map(Stock::getBin)
                .min(Comparator.comparingInt(Bin::getDistance))
                .or(() -> bins.findAll().stream()
                        .filter(b -> used.stream().noneMatch(s -> s.getBin().getId().equals(b.getId())))
                        .min(Comparator.comparingInt(Bin::getDistance)))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "No empty bin"));
    }
}
