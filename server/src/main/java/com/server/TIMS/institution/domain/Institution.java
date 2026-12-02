package com.server.TIMS.institution.domain;

import com.server.TIMS.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "institutions")
public class Institution extends BaseEntity {
    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @Column(nullable = false, length = 60)
    private String timezone;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "short_name", length = 30)
    private String shortName;

    @Column(length = 200)
    private String location;

    @Column(length = 180)
    private String email;

    @Column(length = 40)
    private String phone;

    @Column(length = 300)
    private String address;

    @Column(length = 10)
    private String locale;

    @Column(nullable = false)
    private boolean active = true;

    protected Institution() {
    }

    public Institution(String name, String code, String timezone, String currency) {
        this.name = name;
        this.code = code;
        this.timezone = timezone;
        this.currency = currency;
    }

    public String getName() { return name; }
    public String getCode() { return code; }
    public String getTimezone() { return timezone; }
    public String getCurrency() { return currency; }
    public boolean isActive() { return active; }
    public String getShortName() { return shortName; }
    public String getLocation() { return location; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getAddress() { return address; }
    public String getLocale() { return locale; }

    public void update(String name, String timezone, String currency, String shortName,
                       String location, String email, String phone, String address, String locale) {
        this.name = name;
        this.timezone = timezone;
        this.currency = currency;
        this.shortName = shortName;
        this.location = location;
        this.email = email;
        this.phone = phone;
        this.address = address;
        this.locale = locale;
    }
}
