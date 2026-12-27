package com.clienthub.user;

import java.util.function.Predicate;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.stereotype.Service;

/** Ends open sessions, so that a changed role or a switched-off account counts at once. */
@Service
public class SessionService {

    private final SessionRegistry sessions;

    public SessionService(SessionRegistry sessions) {
        this.sessions = sessions;
    }

    public void logOut(Predicate<CurrentUser> who) {
        for (Object principal : sessions.getAllPrincipals()) {
            if (principal instanceof CurrentUser user && who.test(user)) {
                sessions.getAllSessions(user, false).forEach(SessionInformation::expireNow);
            }
        }
    }
}
