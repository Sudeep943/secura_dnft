package com.secura.dnft.entity;

import java.io.Serializable;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SecuraDesignationId implements Serializable {
    private static final long serialVersionUID = 1L;

    private String apartmentId;
    private String designationId;
}
