package com.server.TIMS.procurement.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "procurement_asset_depreciation")
public class ProcurementAssetDepreciation extends InstitutionScopedEntity {
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "asset_id", nullable = false, length = 36)
    private UUID assetId;
    @Column(name = "useful_life_years", nullable = false)
    private int usefulLifeYears;
    @Column(name = "residual_value", nullable = false, precision = 19, scale = 4)
    private BigDecimal residualValue;
    @Column(name = "depreciation_method", nullable = false, length = 24)
    private String depreciationMethod = "STRAIGHT_LINE";
    @Column(name = "calculated_through", nullable = false)
    private LocalDate calculatedThrough;
    @Column(name = "accumulated_depreciation", nullable = false, precision = 19, scale = 4)
    private BigDecimal accumulatedDepreciation;
    @Column(name = "net_book_value", nullable = false, precision = 19, scale = 4)
    private BigDecimal netBookValue;

    protected ProcurementAssetDepreciation() {}

    public ProcurementAssetDepreciation(UUID assetId, int usefulLifeYears, BigDecimal residualValue,
        LocalDate calculatedThrough, BigDecimal accumulatedDepreciation, BigDecimal netBookValue) {
        this.assetId = assetId;
        this.usefulLifeYears = usefulLifeYears;
        this.residualValue = residualValue;
        this.calculatedThrough = calculatedThrough;
        this.accumulatedDepreciation = accumulatedDepreciation;
        this.netBookValue = netBookValue;
    }

    public UUID getAssetId() { return assetId; }
    public int getUsefulLifeYears() { return usefulLifeYears; }
    public BigDecimal getResidualValue() { return residualValue; }
    public String getDepreciationMethod() { return depreciationMethod; }
    public LocalDate getCalculatedThrough() { return calculatedThrough; }
    public BigDecimal getAccumulatedDepreciation() { return accumulatedDepreciation; }
    public BigDecimal getNetBookValue() { return netBookValue; }

    public void update(int usefulLifeYears, BigDecimal residualValue,
                       BigDecimal accumulatedDepreciation, BigDecimal netBookValue) {
        this.usefulLifeYears = usefulLifeYears;
        this.residualValue = residualValue;
        this.accumulatedDepreciation = accumulatedDepreciation;
        this.netBookValue = netBookValue;
    }
}
