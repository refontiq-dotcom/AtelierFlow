package com.atelierflow.repository;

import com.atelierflow.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    @Query("SELECT u FROM User u JOIN FETCH u.workshop WHERE u.phone = :identifier OR u.email = :identifier")
    Optional<User> findByPhoneOrEmailWithWorkshop(@Param("identifier") String identifier);

    boolean existsByPhone(String phone);

    boolean existsByEmail(String email);

    List<User> findAllByWorkshopIdAndDeletedAtIsNullOrderByCreatedAtAsc(UUID workshopId);

    Optional<User> findByIdAndWorkshopIdAndDeletedAtIsNull(UUID id, UUID workshopId);
}
