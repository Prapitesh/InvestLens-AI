package com.investlens.entity;

import com.investlens.model.InvestmentProduct;
import com.investlens.model.RiskLevel;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "investment_products")
public class InvestmentProductEntity {

    @Id
    @Column(length = 40)
    private String id;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RiskLevel risk;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal minimumMonthly;

    private int minimumMonths;
    private int maximumMonths;
    private boolean earlyWithdrawalPossible;

    @Column(nullable = false, precision = 7, scale = 4)
    private BigDecimal baseRate;

    @Column(nullable = false, precision = 7, scale = 4)
    private BigDecimal adverseRate;

    @Column(nullable = false, precision = 7, scale = 4)
    private BigDecimal favorableRate;

    private int displayOrder;

    @ElementCollection
    @CollectionTable(name = "investment_platforms", joinColumns = @JoinColumn(name = "product_id"))
    @OrderColumn(name = "platform_order")
    @Column(name = "platform_name", nullable = false)
    private List<String> examplePlatforms = new ArrayList<>();

    protected InvestmentProductEntity() {
    }

    public InvestmentProductEntity(InvestmentProduct product, int displayOrder) {
        this.id = product.id();
        this.name = product.name();
        this.risk = product.risk();
        this.minimumMonthly = product.minimumMonthly();
        this.minimumMonths = product.minimumMonths();
        this.maximumMonths = product.maximumMonths();
        this.earlyWithdrawalPossible = product.earlyWithdrawalPossible();
        this.baseRate = product.baseRate();
        this.adverseRate = product.adverseRate();
        this.favorableRate = product.favorableRate();
        this.examplePlatforms = new ArrayList<>(product.examplePlatforms());
        this.displayOrder = displayOrder;
    }

    public InvestmentProduct toProduct() {
        return new InvestmentProduct(id, name, risk, minimumMonthly, minimumMonths, maximumMonths,
                earlyWithdrawalPossible, baseRate, adverseRate, favorableRate, examplePlatforms);
    }
}