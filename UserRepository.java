package com.courseqa.repository;

import com.courseqa.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    List<User> findByRole_Name(String roleName);

    List<User> findByRole_NameAndActiveTrue(String roleName);

    List<User> findAllByOrderByFullNameAsc();

    long countByRole_Name(String roleName);

    long countByActiveTrue();

    long countByRole_NameAndActiveTrue(String roleName);
}
