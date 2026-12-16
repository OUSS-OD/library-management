
package com.project.library.dto;

import com.project.library.entity.User;
import java.time.LocalDateTime;

public record UserResponse(

        Long id,
        String email,
        String firstName,
        String lastName,
        LocalDateTime createdAt

) {

    public static UserResponse from(User user) {

        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getCreatedAt()
        );
    }
}
