package com.ctse.inventoryservice.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public class Order {

    @JsonProperty("orderId")
    private String orderId;

    @JsonProperty("item")
    private String item;

    @JsonProperty("quantity")
    private int quantity;

    public Order() {}

    public String getOrderId() { return orderId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }

    public String getItem() { return item; }
    public void setItem(String item) { this.item = item; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    @Override
    public String toString() {
        return "Order{orderId='" + orderId + "', item='" + item + "', quantity=" + quantity + "}";
    }
}

