package com.assetsphere.financial;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

@Service
public class DepreciationService {

    /**
     * Straight line: max(residual, cost - annualDepreciation * elapsed complete years); convention is full-year, no monthly proration.
     */
    public BigDecimal bookValue(BigDecimal cost,
                                BigDecimal residual,
                                int usefulLifeYears,
                                LocalDate purchaseDate,
                                LocalDate asOf) {
        if (cost == null || residual == null || purchaseDate == null || asOf == null || usefulLifeYears < 1 || residual.signum() < 0 || cost.compareTo(
            residual) < 0)
            throw new IllegalArgumentException("Require cost >= residual >= 0, useful life >= 1, and dates");
        int elapsed = Math.max(0, java.time.Period.between(purchaseDate, asOf).getYears());
        BigDecimal annual = cost.subtract(residual).divide(BigDecimal.valueOf(usefulLifeYears),
            2,
            RoundingMode.HALF_UP);
        return cost.subtract(annual.multiply(BigDecimal.valueOf(Math.min(elapsed,
            usefulLifeYears)))).max(residual).setScale(2, RoundingMode.HALF_UP);
    }
}
