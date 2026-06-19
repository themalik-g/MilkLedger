package com.milkledger;

public class OldSeller {
    private int id;
    private String sellerNumber;
    private String name;
    private String phone;
    private String remarks;
    private double pricePerLiter;
    private String session;
    private String removedDate;
    private double finalBalance;

    public OldSeller(int id, String sellerNumber, String name, String phone, String remarks,
                     double pricePerLiter, String session, String removedDate, double finalBalance) {
        this.id = id;
        this.sellerNumber = sellerNumber;
        this.name = name;
        this.phone = phone;
        this.remarks = remarks;
        this.pricePerLiter = pricePerLiter;
        this.session = session;
        this.removedDate = removedDate;
        this.finalBalance = finalBalance;
    }

    public int getId() { return id; }
    public String getSellerNumber() { return sellerNumber; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public String getRemarks() { return remarks; }
    public double getPricePerLiter() { return pricePerLiter; }
    public String getSession() { return session; }
    public String getRemovedDate() { return removedDate; }
    public double getFinalBalance() { return finalBalance; }
}
