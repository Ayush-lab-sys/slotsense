package com.slotsense;

import jakarta.persistence.*;

@Entity
public class PickLine {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private Product product;
    @ManyToOne(optional = false)
    private Bin bin;
    private int quantity;
    @Column(length = 1000)
    private String lpns; // which pallets to pick from

    protected PickLine() {}
    public PickLine(Product product, Bin bin, int quantity) {
        this.product = product;
        this.bin = bin;
        this.quantity = quantity;
    }

    public Product getProduct() { return product; }
    public Bin getBin() { return bin; }
    public void setLpns(String lpns) { this.lpns = lpns; }
    public String getLpns() { return lpns; }
    public int getQuantity() { return quantity; }
}
