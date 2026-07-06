package com.quantummd.quantumledger.repository;

import com.quantummd.quantumledger.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

}
