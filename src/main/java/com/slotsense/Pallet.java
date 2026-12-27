package com.slotsense;

import jakarta.persistence.*;

@Entity
public class Pallet {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(unique = true)
    private String lpn; // license plate number
    @ManyToOne(optional = false)
    private Product product;
    @ManyToOne(optional = false)
    private Bin bin;
    private int quantity;

    protected Pallet() {}
    public Pallet(Product product, Bin bin, int quantity) {
        this.product = product;
        this.bin = bin;
        this.quantity = quantity;
    }
    public void assignLpn() { lpn = String.format("LPN-%06d", id); }
    public void take(int amount) { quantity -= amount; }
    public void moveTo(Bin target) { bin = target; }

    public Long getId() { return id; }
    public String getLpn() { return lpn; }
    public Product getProduct() { return product; }
    public Bin getBin() { return bin; }
    public int getQuantity() { return quantity; }
}
