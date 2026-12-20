package com.worldcupticket.ms_sales.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.worldcupticket.ms_sales.enums.Status;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "orders")
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long userId;
    @Column(name = "user_email")
    private String userEmail;
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
    private List<OrderItem> items;
    private Status status;
    private BigDecimal price;
    private LocalDateTime expiresAt;
    private Long paymentId;
    private Boolean refunded = Boolean.FALSE;
    private Boolean refundPending = Boolean.FALSE;
    private LocalDateTime refundedAt;

    public Order(Long userId, String userEmail, List<OrderItem> items, Status status, BigDecimal price) {
        this.userId = userId;
        this.userEmail = userEmail;
        this.items = items;
        this.status = status;
        this.price = price;
    }

}
