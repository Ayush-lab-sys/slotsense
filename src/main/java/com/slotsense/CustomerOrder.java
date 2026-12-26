package com.slotsense;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
public class CustomerOrder {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private LocalDateTime createdAt = LocalDateTime.now();
    @OneToMany(cascade = CascadeType.ALL)
    private List<PickLine> pickList = new ArrayList<>();

    public CustomerOrder() {}
    public CustomerOrder(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public Long getId() { return id; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public List<PickLine> getPickList() { return pickList; }
}
