package com.slotsense;

import jakarta.persistence.*;

@Entity
public class Bin {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(unique = true, nullable = false)
    private String code;
    private int rowNo;
    private int colNo;
    private int distance; // steps from the dispatch area

    public Long getId() { return id; }
    public String getCode() { return code; }
    public int getRowNo() { return rowNo; }
    public int getColNo() { return colNo; }
    public int getDistance() { return distance; }
}
