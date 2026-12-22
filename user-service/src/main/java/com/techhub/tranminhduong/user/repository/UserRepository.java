package com.techhub.tranminhduong.user.repository;

import com.techhub.tranminhduong.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
}
