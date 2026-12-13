package domain;

import java.math.BigDecimal;

public final class Sku {
    private final String code;
    private final String homeZone;
    private final boolean active;
    private final BigDecimal standardRateEur;

    public Sku(String code, String homeZone, boolean active, BigDecimal standardRateEur) {
        this.code = code;
        this.homeZone = homeZone;
        this.active = active;
        this.standardRateEur = standardRateEur;
    }

    public String getCode() {
        return code;
    }

    public String getHomeZone() {
        return homeZone;
    }

    public boolean isActive() {
        return active;
    }

    public boolean hasValidStandardRate() {
        return standardRateEur != null
                && standardRateEur.signum() > 0
                && standardRateEur.stripTrailingZeros().scale() <= 2;
    }
}
