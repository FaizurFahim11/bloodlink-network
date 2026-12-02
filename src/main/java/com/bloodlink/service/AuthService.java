package com.bloodlink.service;

import com.bloodlink.dao.UserAccountDao;
import com.bloodlink.model.UserAccount;
import com.bloodlink.util.PasswordUtil;
import com.bloodlink.util.Validation;
import com.bloodlink.util.ValidationException;
import java.util.Optional;

/** Authentication and password management. */
public class AuthService {

    private final UserAccountDao users = new UserAccountDao();

    public Session login(String username, char[] password) {
        if (username == null || username.isBlank() || password == null || password.length == 0) {
            throw new ValidationException("Please enter your username and password.");
        }
        Optional<UserAccount> account = users.findByUsername(username.trim());
        String pw = new String(password);
        if (account.isEmpty() || !PasswordUtil.matches(pw, account.get().getSalt(), account.get().getPasswordHash())) {
            throw new ValidationException("Invalid username or password.");
        }
        UserAccount user = account.get();
        if (!user.isActive()) {
            throw new ValidationException("This account has been deactivated. Contact your administrator.");
        }
        users.updateLastLogin(user.getId());
        return new Session(user);
    }

    public void changePassword(Session session, char[] current, char[] next, char[] confirm) {
        UserAccount user = users.findById(session.getUserId())
                .orElseThrow(() -> new ValidationException("Your account no longer exists."));
        if (!PasswordUtil.matches(new String(current), user.getSalt(), user.getPasswordHash())) {
            throw new ValidationException("Current password is incorrect.");
        }
        String newPw = Validation.password(new String(next));
        if (!newPw.equals(new String(confirm))) {
            throw new ValidationException("New password and confirmation do not match.");
        }
        String salt = PasswordUtil.newSalt();
        user.setSalt(salt);
        user.setPasswordHash(PasswordUtil.hash(newPw, salt));
        users.update(user);
    }

    public void updateProfile(Session session, String firstName, String lastName, String email, String phone) {
        UserAccount user = users.findById(session.getUserId())
                .orElseThrow(() -> new ValidationException("Your account no longer exists."));
        user.getEmployee().setFirstName(Validation.name(firstName, "First name"));
        user.getEmployee().setLastName(Validation.name(lastName, "Last name"));
        user.getEmployee().setEmail(Validation.optionalEmail(email));
        user.getEmployee().setPhone(Validation.optionalPhone(phone));
        users.update(user);
        session.getUser().setEmployee(user.getEmployee());
    }
}
