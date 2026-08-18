package com.mca.video.model;

import jakarta.persistence.*;

/**
 * Entity representing a video processing capability type (e.g. Encode, Watermark, Filter).
 * Dynamically registered process types are presented as action options to users.
 */
@Entity
@Table(name = "process_types")
public class ProcessType {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true, length = 50)
    private String name;

    public ProcessType() {
    }

    public ProcessType(String name) {
        this.name = name;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
