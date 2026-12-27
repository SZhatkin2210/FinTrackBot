package org.example.finbot.TrackingService.Entityes;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "activeMessage")
@AllArgsConstructor
@NoArgsConstructor
@Setter
@Getter
public class ActiveMessageEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "text")
    private String text;

    @Column(name = "messageId")
    private Integer messageId;

    @Column(name = "userId")
    private Long userId;

    @Column(name = "transactionId")
    private Long transactionId;

    @Column(name = "expireAt")
    private LocalDateTime expiresAt;

    public ActiveMessageEntity(
            String text,
            Integer messageId,
            Long UserId,
            Long transactionId,
            LocalDateTime expiresAt) {
        this.text = text;
        this.messageId = messageId;
        this.userId = UserId;
        this.transactionId = transactionId;
        this.expiresAt = expiresAt;
    }

}
