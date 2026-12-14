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

    @Column(name = "theme_primary_color", nullable = false, length = 7)
    private String themePrimaryColor = "#174A84";

    @Column(name = "theme_secondary_color", nullable = false, length = 7)
    private String themeSecondaryColor = "#16856B";

    @Column(name = "theme_success_color", nullable = false, length = 7)
    private String themeSuccessColor = "#15803D";

    @Column(name = "theme_warning_color", nullable = false, length = 7)
    private String themeWarningColor = "#B45309";

    @Column(name = "theme_danger_color", nullable = false, length = 7)
    private String themeDangerColor = "#B91C1C";

    @Column(name = "theme_info_color", nullable = false, length = 7)
    private String themeInfoColor = "#0369A1";

    @Column(name = "theme_mode", nullable = false, length = 5)
    private String themeMode = "light";

    @Column(name = "logo_data_url", columnDefinition = "MEDIUMTEXT")
    private String logoDataUrl;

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
    public String getThemePrimaryColor() { return themePrimaryColor; }
    public String getThemeSecondaryColor() { return themeSecondaryColor; }
    public String getThemeSuccessColor() { return themeSuccessColor; }
    public String getThemeWarningColor() { return themeWarningColor; }
    public String getThemeDangerColor() { return themeDangerColor; }
    public String getThemeInfoColor() { return themeInfoColor; }
    public String getThemeMode() { return themeMode; }
    public String getLogoDataUrl() { return logoDataUrl; }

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

    public void updateAppearance(String primaryColor, String secondaryColor, String successColor,
                                 String warningColor, String dangerColor, String infoColor, String mode) {
        this.themePrimaryColor = primaryColor;
        this.themeSecondaryColor = secondaryColor;
        this.themeSuccessColor = successColor;
        this.themeWarningColor = warningColor;
        this.themeDangerColor = dangerColor;
        this.themeInfoColor = infoColor;
        this.themeMode = mode;
    }

    public void updateLogoDataUrl(String logoDataUrl) {
        this.logoDataUrl = logoDataUrl;
    }
}
