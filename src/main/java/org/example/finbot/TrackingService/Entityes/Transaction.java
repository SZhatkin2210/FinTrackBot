package org.example.finbot.TrackingService.Entityes;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.example.finbot.TrackingService.Category;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "transactionals")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private  Long id;

    @Column(name = "userId", nullable = false)
    private Long userId;

    @Column(name = "amount")
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "category")
    private Category category;

    @Column(name = "createdAt")
    private LocalDateTime createdAt;

    public Transaction(Long userId,
                       BigDecimal amount,
                       Category category) {
        this.userId = userId;
        this.amount = amount;
        this.category = category;
        this.createdAt = LocalDateTime.now();
    }

    @Override
    public String toString() {
        return "Transaction{" +
                "id=" + id +
                ", userId=" + userId +
                ", amount=" + amount +
                ", category=" + category +
                ", createdAt=" + createdAt +
                '}';
    }



}
