package com.financial.www.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.financial.www.model.User;

@Repository
public interface UserRepository extends JpaRepository<User, Long>{

	long countByStatus(String status);

    @Query("SELECT COUNT(u) FROM User u")
    long countTotalUsers();
    List<User> findByStatus(String status);
    
    Optional<User> findByEmail(String email);
   
}
