package com.app.service;

import java.util.List;

import com.app.dto.ClerkRequestDto;

public interface UserService {

    void createClerk(ClerkRequestDto dto);

    void deleteClerk(String username);

    List<String> getAllClerks();
}
