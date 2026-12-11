package com.dj.ems.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "code_sequences")
public class CodeSequence {
    @Id
    @Column(length = 30)
    private String name;

    @Column(name = "next_val", nullable = false)
    private long nextVal;

    protected CodeSequence() {}

    public long takeNextValue() {
        return nextVal++;
    }
}
