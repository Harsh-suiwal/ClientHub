package com.clienthub.user;

import com.clienthub.assignment.EngineerSkill;
import com.clienthub.assignment.SkillRepository;
import com.clienthub.client.Client;
import com.clienthub.client.ClientRepository;
import com.clienthub.common.Option;
import com.clienthub.common.Page;
import com.clienthub.common.RuleException;
import java.util.List;
import java.util.Map;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UserService {

    private final UserRepository users;
    private final ClientRepository clients;
    private final SkillRepository skills;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository users, ClientRepository clients, SkillRepository skills,
                       PasswordEncoder passwordEncoder) {
        this.users = users;
        this.clients = clients;
        this.skills = skills;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public Page<UserRow> search(String text, int number) {
        Page<User> page = users.search(text, number);
        List<UserRow> rows = page.items().stream().map(u -> new UserRow(u.getId(), u.getFullName(), u.getEmail(),
                u.getRole(), u.getClient() == null ? null : u.getClient().getName(), u.isActive())).toList();
        return new Page<>(rows, page.number(), page.total());
    }

    @Transactional(readOnly = true)
    public List<Option> options(Role role) {
        return users.findActive(role).stream().map(u -> Option.of(u.getId(), u.getFullName())).toList();
    }

    @Transactional(readOnly = true)
    public UserForm form(Long id) {
        User user = users.require(id);
        UserForm form = new UserForm();
        form.setId(user.getId());
        form.setEmail(user.getEmail());
        form.setFullName(user.getFullName());
        form.setRole(user.getRole());
        form.setClientId(user.getClient() == null ? null : user.getClient().getId());
        form.setActive(user.isActive());
        skills.findByEngineer(id).forEach(s -> form.getSkillLevels().put(s.getSkill().getId(), s.getLevel()));
        return form;
    }

    public void save(UserForm form, CurrentUser me) {
        String email = form.getEmail().trim().toLowerCase();
        users.findByEmail(email).filter(other -> !other.getId().equals(form.getId())).ifPresent(other -> {
            throw new RuleException("Another user already has this email address");
        });
        Client client = form.getRole() == Role.CLIENT ? clients.require(form.getClientId()) : null;

        User user;
        if (form.getId() == null) {
            user = new User(email, passwordEncoder.encode(form.getPassword()), form.getFullName().trim(),
                    form.getRole(), client);
            users.save(user);
        } else {
            user = users.require(form.getId());
            if (user.getId().equals(me.getId()) && (form.getRole() != Role.ADMIN || !form.isActive())) {
                throw new RuleException("You can't remove your own administrator access");
            }
            if (form.getPassword() != null && !form.getPassword().isBlank()) {
                user.changePassword(passwordEncoder.encode(form.getPassword()));
            }
        }
        user.change(form.getFullName().trim(), form.getRole(), client, form.isActive());
        saveSkills(user, form.getSkillLevels());
    }

    private void saveSkills(User user, Map<Long, Integer> levels) {
        skills.deleteByEngineer(user.getId());
        if (user.getRole() != Role.ENGINEER) {
            return;
        }
        levels.forEach((skillId, level) -> {
            if (level != null && level > 0) {
                skills.saveEngineerSkill(new EngineerSkill(user, skills.require(skillId), level));
            }
        });
    }
}
