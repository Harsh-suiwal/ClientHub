package com.clienthub.ticket;

import com.clienthub.assignment.Skill;
import com.clienthub.assignment.SkillRepository;
import com.clienthub.common.Option;
import com.clienthub.common.Page;
import com.clienthub.common.RuleException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CategoryService {

    private final CategoryRepository categories;
    private final SkillRepository skills;

    public CategoryService(CategoryRepository categories, SkillRepository skills) {
        this.categories = categories;
        this.skills = skills;
    }

    @Transactional(readOnly = true)
    public Page<CategoryRepository.CategoryRow> list(int page) {
        return categories.list(page);
    }

    @Transactional(readOnly = true)
    public List<Option> options() {
        return categories.findAll().stream().map(c -> Option.of(c.getId(), c.getName())).toList();
    }

    public void save(Long id, String name, Long skillId) {
        categories.findByName(name).filter(other -> !other.getId().equals(id)).ifPresent(other -> {
            throw new RuleException("The category " + name + " already exists");
        });
        Skill skill = skillId == null ? null : skills.require(skillId);
        if (id == null) {
            categories.save(new TicketCategory(name, skill));
        } else {
            categories.require(id).change(name, skill);
        }
    }

    public void delete(Long id) {
        TicketCategory category = categories.require(id);
        if (categories.isUsed(id)) {
            throw new RuleException(category.getName() + " is used by tickets, so it can't be deleted");
        }
        categories.delete(category);
    }
}
