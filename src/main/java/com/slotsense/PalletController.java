package com.slotsense;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/pallets")
public class PalletController {
    private final PalletRepository pallets;
    private final StockRepository stocks;
    private final BinRepository bins;

    public PalletController(PalletRepository pallets, StockRepository stocks, BinRepository bins) {
        this.pallets = pallets;
        this.stocks = stocks;
        this.bins = bins;
    }

    record MoveRequest(String lpn, Long binId) {}

    @GetMapping
    public List<Pallet> list() { return pallets.findByQuantityGreaterThanOrderById(0); }

    @PostMapping("/move")
    @Transactional
    public Pallet move(@RequestBody MoveRequest r) {
        if (r.lpn() == null || r.binId() == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        Long productId = pallets.productIdOf(r.lpn()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        // Lock stock before pallets, in the same order as picking
        stocks.findByProductIdAndQuantityGreaterThanOrderByBinDistance(productId, -1);
        Pallet pallet = pallets.findByLpn(r.lpn()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        Bin target = bins.findById(r.binId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (pallet.getQuantity() == 0 || pallet.getBin().getId().equals(target.getId())) return pallet;

        stocks.findByProductIdAndBinId(productId, pallet.getBin().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT))
                .add(-pallet.getQuantity());
        Stock to = stocks.findByProductIdAndBinId(productId, target.getId())
                .orElseGet(() -> new Stock(pallet.getProduct(), target));
        to.add(pallet.getQuantity());
        stocks.save(to);
        pallet.moveTo(target);
        return pallet;
    }
}
