package com.example.smartcart;

public class Product {
    String name;
    String brand;
    String barcode;
    double price;
    int quantity;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getBrand() {
        return brand;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public String getBarcode() {
        return barcode;
    }

    public void setBarcode(String barcode) {
        this.barcode = barcode;
    }

    public Product(String name, String brand, String barcode, double price) {
        this.name = name;
        this.brand = brand;
        this.barcode = barcode;
        this.price = price;
        this.quantity = 1;
    }

    public double getTotalPrice() {
        return quantity * price;
    }

}
