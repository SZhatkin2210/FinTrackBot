package org.example.finbot.TrackingService;

import org.example.finbot.TrackingService.Entityes.Category;
import org.example.finbot.TrackingService.Entityes.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    @Query("""
        SELECT t
        FROM Transaction t
        WHERE t.userId = :userId 
            AND t.createdAt >= :startDay
            AND t.createdAt < :endDay  
        """)
    public List<Transaction> findByUserIdInToDay(
            @Param("userId") Long userId,
            @Param("startDay") LocalDateTime startDay,
            @Param("endDay") LocalDateTime endDay);
}
