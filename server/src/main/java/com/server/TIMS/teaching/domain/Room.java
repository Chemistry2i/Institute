package com.server.TIMS.teaching.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "rooms", uniqueConstraints = @UniqueConstraint(name = "uq_rooms_tenant_code", columnNames = {"institution_id", "code"}))
public class Room extends InstitutionScopedEntity {
    @Column(nullable=false,length=24) private String code;
    @Column(nullable=false,length=150) private String name;
    @Column(length=200) private String location;
    @Column(nullable=false) private int capacity;
    @Column(nullable=false) private boolean active=true;
    protected Room(){}
    public Room(String code,String name,String location,int capacity){this.code=code;this.name=name;this.location=location;this.capacity=capacity;}
    public String getCode(){return code;} public String getName(){return name;} public String getLocation(){return location;}
    public int getCapacity(){return capacity;} public boolean isActive(){return active;}
}
