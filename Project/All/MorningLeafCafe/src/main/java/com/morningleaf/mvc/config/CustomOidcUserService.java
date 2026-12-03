package com.morningleaf.mvc.config;

import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.service.account.AuthService;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;

import java.util.List;

/** Maps a Google OIDC login to a local Morning Leaf Cafe {@link Account} and assigns its role. */
@Service
public class CustomOidcUserService extends OidcUserService {

    private final AuthService authService;

    public CustomOidcUserService(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public OidcUser loadUser(OidcUserRequest userRequest) throws OAuth2AuthenticationException {
        OidcUser oidcUser = super.loadUser(userRequest);
        String email = oidcUser.getEmail();
        String fullName = oidcUser.getFullName();

        Account account = authService.findOrCreateGoogleAccount(email, fullName);
        if (account.isLocked()) {
            throw new OAuth2AuthenticationException(
                    new OAuth2Error("account_locked", "Your account has been locked.", null));
        }

        List<SimpleGrantedAuthority> authorities = List.of(
                new SimpleGrantedAuthority("ROLE_" + account.getRole().name()));
        return new MorningLeafOidcUser(
                authorities,
                oidcUser.getIdToken(),
                oidcUser.getUserInfo(),
                account.getUsername());
    }
}
