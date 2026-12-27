package com.clienthub.assignment;

import com.clienthub.common.Option;
import com.clienthub.common.Page;
import com.clienthub.common.RuleException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SkillService {

    private final SkillRepository skills;

    public SkillService(SkillRepository skills) {
        this.skills = skills;
    }

    @Transactional(readOnly = true)
    public Page<SkillRepository.SkillRow> list(int page) {
        return skills.list(page);
    }

    @Transactional(readOnly = true)
    public List<Option> options() {
        return skills.findAll().stream().map(s -> Option.of(s.getId(), s.getName())).toList();
    }

    public void save(Long id, String name) {
        skills.findByName(name).filter(other -> !other.getId().equals(id)).ifPresent(other -> {
            throw new RuleException("The skill " + name + " already exists");
        });
        if (id == null) {
            skills.save(new Skill(name));
        } else {
            skills.require(id).rename(name);
        }
    }

    public void delete(Long id) {
        Skill skill = skills.require(id);
        if (skills.isUsed(id)) {
            throw new RuleException(skill.getName() + " is still used by an engineer or a category");
        }
        skills.delete(skill);
    }
}
