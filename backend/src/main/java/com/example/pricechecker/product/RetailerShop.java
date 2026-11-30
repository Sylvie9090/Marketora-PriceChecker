package com.example.pricechecker.product;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "retailer_shops")
public class RetailerShop {
    @Id
    @Column(name = "account_email", length = 254, nullable = false)
    private String accountEmail;

    @Column(name = "shop_name", length = 160, nullable = false)
    private String shopName;

    @Column(name = "phone_number", length = 32, nullable = false)
    private String phoneNumber;

    @Column(length = 240, nullable = false)
    private String address;

    @Column(length = 100, nullable = false)
    private String city;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected RetailerShop() {
    }

    public RetailerShop(String accountEmail, String shopName, String phoneNumber, String address, String city) {
        this.accountEmail = accountEmail;
        update(shopName, phoneNumber, address, city);
    }

    public void update(String shopName, String phoneNumber, String address, String city) {
        this.shopName = shopName.trim();
        this.phoneNumber = phoneNumber.trim();
        this.address = address.trim();
        this.city = city.trim();
        this.updatedAt = Instant.now();
    }

    public String getAccountEmail() { return accountEmail; }
    public String getShopName() { return shopName; }
    public String getPhoneNumber() { return phoneNumber; }
    public String getAddress() { return address; }
    public String getCity() { return city; }
    public Instant getUpdatedAt() { return updatedAt; }
}
