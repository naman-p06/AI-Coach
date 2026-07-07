package com.AI.Coach.auth.service;

import com.AI.Coach.auth.dto.AuthResponse;
import com.AI.Coach.auth.dto.LoginRequest;
import com.AI.Coach.auth.dto.RegisterRequest;
import com.AI.Coach.auth.entity.User;
import com.AI.Coach.auth.repository.UserRepository;
import com.AI.Coach.config.JwtUtil;
import lombok.RequiredArgsConstructor;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    @Transactional
    public AuthResponse register(RegisterRequest request){
        if(userRepository.findByEmail(request.getEmail()).isPresent()){
            throw new RuntimeException("email already exists");
        }
        User user=new User();
        user.setEmail(request.getEmail());
        user.setName(request.getName());
        user.setPassword(passwordEncoder.encode(request.getPassword()));

        userRepository.save(user);
        String token= jwtUtil.generateToken(user.getEmail());
        return new AuthResponse(token,user.getEmail(),user.getName());
    }


    public AuthResponse login(LoginRequest request){
        User user=userRepository.findByEmail(request.getEmail()).orElseThrow(()->new RuntimeException("user not found"));

        if(!passwordEncoder.matches(request.getPassword(), user.getPassword())){
            throw new RuntimeException("Invalid Password");
        }
        String token= jwtUtil.generateToken(user.getEmail());
        return new AuthResponse(token,user.getEmail(),user.getName());
    }
}
