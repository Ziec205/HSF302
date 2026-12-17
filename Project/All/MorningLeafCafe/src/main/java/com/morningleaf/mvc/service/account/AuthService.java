package com.morningleaf.mvc.service.account;

import com.morningleaf.mvc.dto.account.request.RegisterDTO;
import com.morningleaf.mvc.entity.account.Account;

import java.util.Optional;

public interface AuthService {

    
    Optional<Account> findByUsername(String username);

    
    boolean registerCustomer(RegisterDTO dto);

    
    Account verifyEmail(String token);

    
    boolean resendVerificationEmail(String email);

    
    Account findOrCreateGoogleAccount(String email, String fullName);
}
