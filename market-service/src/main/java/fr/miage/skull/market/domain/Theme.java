package fr.miage.skull.market.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Theme {
    @Id
    private String code;
    private String name;
    private int price;
    private boolean base;

    protected Theme() {}

    public Theme(String code, String name, int price, boolean base) {
        this.code = code;
        this.name = name;
        this.price = price;
        this.base = base;
    }

    public String getCode() { return code; }
    public String getName() { return name; }
    public int getPrice() { return price; }
    public boolean isBase() { return base; }
}
