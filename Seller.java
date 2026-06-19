package com.milkledger;

public class Seller {
    private int id;
    private String sellerNumber;
    private String name;
    private String phone;
    private String remarks;
    private double pricePerLiter;
    private String session;
    private String createdDate;
    private boolean isActive;

    public Seller(int id, String sellerNumber, String name, String phone, String remarks,
                  double pricePerLiter, String session, String createdDate, boolean isActive) {
        this.id = id;
        this.sellerNumber = sellerNumber;
        this.name = name;
        this.phone = phone;
        this.remarks = remarks;
        this.pricePerLiter = pricePerLiter;
        this.session = session;
        this.createdDate = createdDate;
        this.isActive = isActive;
    }

    public int getId() { return id; }
    public String getSellerNumber() { return sellerNumber; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public String getRemarks() { return remarks; }
    public double getPricePerLiter() { return pricePerLiter; }
    public String getSession() { return session; }
    public String getCreatedDate() { return createdDate; }
    public boolean isActive() { return isActive; }

    public void setPricePerLiter(double price) { this.pricePerLiter = price; }
}
