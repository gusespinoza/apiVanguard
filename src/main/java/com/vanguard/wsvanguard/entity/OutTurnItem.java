package com.vanguard.wsvanguard.entity;

import java.io.Serializable;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class OutTurnItem implements Serializable {
    private String itemUniqueId;
    private Integer pieces;
    private Double weight;
    private Double volume;
    private String marks;
    private String description;
    private String cfsComments;
    private String containerNo;
}
