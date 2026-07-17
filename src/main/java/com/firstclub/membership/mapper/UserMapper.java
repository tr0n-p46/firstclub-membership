package com.firstclub.membership.mapper;

import com.firstclub.membership.dto.response.UserResponse;
import com.firstclub.membership.entity.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public UserResponse toResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .cohort(user.getCohort())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
