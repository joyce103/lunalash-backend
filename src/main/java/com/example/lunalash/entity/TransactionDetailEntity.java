package com.example.lunalash.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
@Table(name = "transaction_detail")
public class TransactionDetailEntity {
	// 交易明細編號
	@Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "transaction_detail_id")
    private Long transactionDetailId;
    
	// 交易單號
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transaction_id", nullable = false)
    private TransactionRecordEntity transaction;

    // 消費項目
    @Column(name = "item_name", nullable = false, length = 100)
    private String itemName;
    
    // 消費金額
    @Column(name = "item_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal itemPrice;
    
    // 消費數量
    @Column(name = "quantity", nullable = false)
    private Short quantity;
    
    // 消費折扣類型
    @Column(name = "discount_type", nullable = true, length = 30)
    private String discountType = "N"; 
    
    // 消費折扣（小數點）
    @Column(name = "discount_rate", nullable = true, precision = 4, scale = 3)
    private BigDecimal discountRate = BigDecimal.ONE;
    
    // 消費折扣（折錢）
    @Column(name = "discount_price", nullable = true, precision = 12, scale = 2)
    private BigDecimal discountPrice = BigDecimal.ZERO;
    
    // 折扣後價格
    @Column(name = "actual_price", precision = 12, scale = 2)
    private BigDecimal actualPrice;
    
    // ===== Getter / Setter =====

    public Long getTransactionDetailId() {
        return transactionDetailId;
    }

    public void setTransactionDetailId(Long transactionDetailId) {
        this.transactionDetailId = transactionDetailId;
    }
    
    public TransactionRecordEntity getTransaction() {
        return transaction;
    }

    public void setTransaction(TransactionRecordEntity transaction) {
        this.transaction = transaction;
    }
    
    public String getItemName () {
        return itemName;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName;
    }
    
    public BigDecimal getItemPrice () {
        return itemPrice;
    }

    public void setItemPrice(BigDecimal itemPrice) {
        this.itemPrice = itemPrice;
    }

    public Short getQuantity () {
        return quantity;
    }

    public void setQuantity(Short quantity) {
        this.quantity = quantity;
    }
    
    public String getDiscountType () {
    	return discountType;
    }
    
    public void setDiscountType (String discountType) {
    	this.discountType = discountType;
    }
    
    public BigDecimal getDiscountRate () {
    	return discountRate;
    }
    
    public void setDiscountRate (BigDecimal discountRate) {
    	this.discountRate = discountRate;
    }
    
    public BigDecimal getDiscountPrice () {
    	return discountPrice;
    }
    
    public void setDiscountPrice (BigDecimal discountPrice) {
    	this.discountPrice = discountPrice;
    }
    
    public BigDecimal getActualPrice() {
    	return actualPrice;
    }

    public void setActualPrice(BigDecimal actualPrice) {
    	this.actualPrice = actualPrice;
    }
    
    public void calculatePrices() {
        if (this.itemPrice == null) {
            this.actualPrice = BigDecimal.ZERO;
            return;
        }

        if (this.itemPrice.signum() < 0) {
            throw new IllegalArgumentException("項目「" + this.itemName + "」的價格不可為負數。");
        }
        // 原價只接受整數（500 或 500.00 可以，500.5 不行）
        if (this.itemPrice.stripTrailingZeros().scale() > 0) {
            throw new IllegalArgumentException("項目「" + this.itemName + "」的價格必須是整數。");
        }

        BigDecimal finalPrice = this.itemPrice;

        // 判斷折扣邏輯 R:打折 A:折錢
        // 不能只靠前端的 min/max 檢查，直接呼叫 API 也可能傳入不合理的折扣值
        if ("R".equalsIgnoreCase(this.discountType)) {
            // 折扣率必須大於 0 且不超過 1（例如 0.9 代表九折）
            if (this.discountRate == null
                    || this.discountRate.signum() <= 0
                    || this.discountRate.compareTo(BigDecimal.ONE) > 0) {
                throw new IllegalArgumentException("項目「" + this.itemName + "」的折扣率必須大於 0 且不超過 1。");
            }
            finalPrice = this.itemPrice.multiply(this.discountRate);
        } else if ("A".equalsIgnoreCase(this.discountType)) {
            // 折抵金額必須是正整數，且不可超過原價，避免折後價變成負的
            if (this.discountPrice == null
                    || this.discountPrice.signum() <= 0
                    || this.discountPrice.stripTrailingZeros().scale() > 0
                    || this.discountPrice.compareTo(this.itemPrice) > 0) {
                throw new IllegalArgumentException("項目「" + this.itemName + "」的折抵金額必須是正整數，且不可超過原價。");
            }
            finalPrice = this.itemPrice.subtract(this.discountPrice);
        } else {
            // 前端傳非定義值或沒傳時，統一標記為 N
            this.discountType = "N";
        }
        // 明細的折後價保留兩位小數（對應資料庫 DECIMAL(12,2)），
        // 整數的四捨五入統一在整筆交易的總額做，見 TransactionRecordEntity.syncAmounts()
        this.actualPrice = finalPrice.setScale(2, RoundingMode.HALF_UP);
    }
    
    public BigDecimal getDiscountTotal() {
        if (this.actualPrice == null || this.quantity == null) {
            return BigDecimal.ZERO;
        }
        // 小計公式：折後價*數量
        return this.actualPrice.multiply(new BigDecimal(this.quantity));
    }
    
    public BigDecimal getBeforeDiscountTotal() {
        if (this.itemPrice == null || this.quantity == null) {
            return BigDecimal.ZERO;
        }
        // 小計公式：原價*數量
        return this.itemPrice.multiply(new BigDecimal(this.quantity));
    }

}
