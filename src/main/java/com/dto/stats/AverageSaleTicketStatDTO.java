package com.dto.stats;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AverageSaleTicketStatDTO {

    @Builder.Default
    private BigDecimal averageTicket = BigDecimal.valueOf(0.0);
    @Builder.Default
    private Long extraSoldUnits = 0L;

    public AverageSaleTicketStatDTO(Double averageTicket, Long extraSoldUnits) {

        this.averageTicket = BigDecimal.valueOf(averageTicket);
        this.extraSoldUnits = extraSoldUnits;
    }
}
