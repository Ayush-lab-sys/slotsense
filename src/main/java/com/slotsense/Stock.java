package com.slotsense;

import jakarta.persistence.*;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"product_id", "bin_id"}))
public class Stock {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private Product product;
    @ManyToOne(optional = false)
    private Bin bin;
    private int quantity;

    protected Stock() {}
    public Stock(Product product, Bin bin) {
        this.product = product;
        this.bin = bin;
    }
    public void add(int amount) { quantity += amount; }

    public Long getId() { return id; }
    public Product getProduct() { return product; }
    public Bin getBin() { return bin; }
    public int getQuantity() { return quantity; }
}
