package com.vedant.Auth_ServiceMicroservice.Dao;

import com.vedant.Auth_ServiceMicroservice.Entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Integer> {

    Optional<User> findByUsername(String username);

    boolean existsByRole(String role);

    long countByRole(String role);

    org.springframework.data.domain.Page<User> findByUsernameContainingIgnoreCase(
            String username, org.springframework.data.domain.Pageable pageable);

}
