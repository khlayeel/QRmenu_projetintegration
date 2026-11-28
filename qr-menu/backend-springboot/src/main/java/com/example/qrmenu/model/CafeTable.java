package com.example.qrmenu.model;

import jakarta.persistence.*;
import java.util.*;

@Entity
@Table(name = "cafe_tables", uniqueConstraints = @UniqueConstraint(name = "uq_table_number_per_cafe", columnNames = {"cafe_id", "table_number"}))
public class CafeTable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "cafe_id", nullable = false)
    private Long cafeId;

    @Column(name = "table_number", nullable = false, length = 20)
    private String number;

    // Jeton secret imprimé dans le QR code (impossible à deviner, contrairement au numéro)
    @Column(nullable = false, unique = true, length = 64)
    private String qrToken;

    // Serveur responsable de cette table : c'est lui qui reçoit ses commandes
    @Column(name = "waiter_id")
    private Long waiterId;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getCafeId() { return cafeId; }
    public void setCafeId(Long cafeId) { this.cafeId = cafeId; }
    public String getNumber() { return number; }
    public void setNumber(String number) { this.number = number; }
    public String getQrToken() { return qrToken; }
    public void setQrToken(String qrToken) { this.qrToken = qrToken; }
    public Long getWaiterId() { return waiterId; }
    public void setWaiterId(Long waiterId) { this.waiterId = waiterId; }
}
