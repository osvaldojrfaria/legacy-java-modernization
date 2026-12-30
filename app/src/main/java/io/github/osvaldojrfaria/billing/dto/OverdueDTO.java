package io.github.osvaldojrfaria.billing.dto;

public class OverdueDTO {

    private Long customerId;
    private String customerName;
    private Integer invoices = 0;
    private Double upTo30 = 0.0;
    private Double upTo60 = 0.0;
    private Double upTo90 = 0.0;
    private Double over90 = 0.0;
    private Double lateFee = 0.0;
    private Double total = 0.0;

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public Integer getInvoices() {
        return invoices;
    }

    public void setInvoices(Integer invoices) {
        this.invoices = invoices;
    }

    public Double getUpTo30() {
        return upTo30;
    }

    public void setUpTo30(Double upTo30) {
        this.upTo30 = upTo30;
    }

    public Double getUpTo60() {
        return upTo60;
    }

    public void setUpTo60(Double upTo60) {
        this.upTo60 = upTo60;
    }

    public Double getUpTo90() {
        return upTo90;
    }

    public void setUpTo90(Double upTo90) {
        this.upTo90 = upTo90;
    }

    public Double getOver90() {
        return over90;
    }

    public void setOver90(Double over90) {
        this.over90 = over90;
    }

    public Double getLateFee() {
        return lateFee;
    }

    public void setLateFee(Double lateFee) {
        this.lateFee = lateFee;
    }

    public Double getTotal() {
        return total;
    }

    public void setTotal(Double total) {
        this.total = total;
    }
}
