package com.optomist.backend_app.repository;

import com.optomist.backend_app.model.User;
import java.util.UUID;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    User findByEmail(String email);
    List<User> findAllByRole(String role);

}
