package com.morningleaf.mvc.config;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.OidcUserInfo;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;

import java.util.Collection;

/**
 * Wraps the Google OIDC user so {@link #getName()} returns the local Morning Leaf {@code Account.username}.
 * This ensures controllers looking up the current user by {@code principal.getName()} work for both
 * form-login and Google OAuth2 sessions.
 */
public class MorningLeafOidcUser extends DefaultOidcUser {

    private final String localUsername;

    public MorningLeafOidcUser(
            Collection<? extends GrantedAuthority> authorities,
            OidcIdToken idToken,
            OidcUserInfo userInfo,
            String localUsername) {
        super(authorities, idToken, userInfo);
        this.localUsername = localUsername;
    }

    @Override
    public String getName() {
        return localUsername;
    }
}
