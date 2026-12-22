package com.techhub.tranminhduong.user;

import com.techhub.tranminhduong.user.entity.User;
import com.techhub.tranminhduong.user.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class UserDataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;

    public UserDataInitializer(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() == 0) {
            userRepository.saveAll(List.of(
                    new User("Nguyen Van A", "a@gmail.com", "0900000001"),
                    new User("Tran Thi B", "b@gmail.com", "0900000002")
            ));
        }
    }
}
