package org.example.finbot.TrackingService.Entityes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class User {

    @Id
    @Column(name = "id")
    private long telegramId;

    @Column(name = "firstName")
    private String firstName;

    @Column(name = "userName")
    private String userName;

    @Column(name = "registeredAt")
    private LocalDateTime registeredAt;

    public User(long telegramId,
                String firstName,
                String userName) {
        this.telegramId = telegramId;
        this.firstName = firstName;
        this.userName = userName;
        this.registeredAt = LocalDateTime.now();
    }





}
