package com.example.qrmenu.security;

import com.example.qrmenu.exception.ApiException;
import com.example.qrmenu.model.User;
import org.springframework.http.HttpStatus;

/** Isolation entre cafés : chaque gérant / serveur n'agit que sur SON café. */
public final class CafeScope {
    private CafeScope() {}

    public static Long of(User user) {
        if (user.getCafeId() == null) throw new ApiException(HttpStatus.BAD_REQUEST, "Ce compte n'est lié à aucun café");
        return user.getCafeId();
    }
}
