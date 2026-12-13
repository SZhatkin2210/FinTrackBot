package org.example.finbot.TrackingService;

import org.example.finbot.TrackingService.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TrackingRepository extends JpaRepository<User, Long> {

}
