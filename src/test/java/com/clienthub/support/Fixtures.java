package com.clienthub.support;

import com.clienthub.assignment.EngineerSkill;
import com.clienthub.assignment.Skill;
import com.clienthub.client.Client;
import com.clienthub.contract.Contract;
import com.clienthub.sla.BusinessCalendar;
import com.clienthub.sla.CalendarHours;
import com.clienthub.ticket.Priority;
import com.clienthub.ticket.TicketCategory;
import com.clienthub.ticket.TicketForm;
import com.clienthub.ticket.TicketService;
import com.clienthub.timesheet.TimeForm;
import com.clienthub.timesheet.TimesheetService;
import com.clienthub.user.CurrentUser;
import com.clienthub.user.Role;
import com.clienthub.user.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

/** Makes new records for each test, so the tests don't depend on each other. */
public class Fixtures {

    /** A client with a contract that covers every priority, one client user and one category with its own skill. */
    public record Company(Client client, Contract contract, CurrentUser person, TicketCategory category, Skill skill) {
    }

    /** Starts at the current millisecond, so a second run on the same database makes new names again. */
    private static final AtomicLong NUMBER = new AtomicLong(System.currentTimeMillis());

    @PersistenceContext
    private EntityManager em;

    private final TransactionTemplate transaction;
    private final TicketService tickets;
    private final TimesheetService timesheets;
    private final JdbcTemplate jdbc;

    public Fixtures(TransactionTemplate transaction, TicketService tickets, TimesheetService timesheets,
                    JdbcTemplate jdbc) {
        this.transaction = transaction;
        this.tickets = tickets;
        this.timesheets = timesheets;
        this.jdbc = jdbc;
    }

    /** Open from 9:00 to 18:00 on weekdays. High priority: reply in 2 hours, fix in 8 hours. 1000.00 an hour. */
    public Company company() {
        long n = NUMBER.incrementAndGet();
        return transaction.execute(status -> {
            Client client = save(new Client("T" + n, "Company " + n, "billing" + n + "@x.test"));
            BusinessCalendar calendar = save(new BusinessCalendar("Calendar " + n, "Asia/Kolkata",
                    Arrays.stream(DayOfWeek.values()).limit(5).map(day -> new CalendarHours(day, 540, 1080)).toList(),
                    List.of()));
            Contract contract = save(new Contract(client, calendar, "Contract " + n, LocalDate.of(2026, 1, 1),
                    LocalDate.of(2026, 12, 31), new BigDecimal("1000.00")));
            for (Priority priority : Priority.values()) {
                contract.setPolicy(priority, 120, 480);
            }
            Skill skill = save(new Skill("Skill " + n));
            TicketCategory category = save(new TicketCategory("Category " + n, skill));
            return new Company(client, contract, person(Role.CLIENT, client), category, skill);
        });
    }

    public CurrentUser engineer() {
        return transaction.execute(status -> person(Role.ENGINEER, null));
    }

    public CurrentUser manager() {
        return transaction.execute(status -> person(Role.MANAGER, null));
    }

    public CurrentUser admin() {
        return transaction.execute(status -> person(Role.ADMIN, null));
    }

    public CurrentUser engineerWith(Skill skill, int level) {
        CurrentUser engineer = engineer();
        transaction.executeWithoutResult(status -> save(new EngineerSkill(em.find(User.class, engineer.getId()),
                em.find(Skill.class, skill.getId()), level)));
        return engineer;
    }

    public Long ticket(Company company) {
        TicketForm form = new TicketForm();
        form.setTitle("Something is broken");
        form.setDescription("Please help");
        form.setCategoryId(company.category().getId());
        form.setPriority(Priority.HIGH);
        return tickets.create(form, company.person());
    }

    public Long ticketOf(Company company, CurrentUser engineer) {
        Long id = ticket(company);
        tickets.claim(id, engineer);
        return id;
    }

    public TimeForm time(Long ticketId, LocalDate day, int minutes) {
        TimeForm form = new TimeForm();
        form.setTarget("T" + ticketId);
        form.setWorkDate(day);
        form.setMinutes(minutes);
        form.setNote("Work");
        return form;
    }

    /** Logs, submits and approves billable time on a new ticket. */
    public void approvedTime(Company company, LocalDate day, int... minutes) {
        CurrentUser engineer = engineer();
        Long ticket = ticketOf(company, engineer);
        for (int m : minutes) {
            timesheets.save(time(ticket, day, m), engineer);
        }
        timesheets.submitWeek(day, engineer);
        timesheets.approve(jdbc.queryForList("select id from time_entry where user_id = ?", Long.class,
                engineer.getId()), manager());
    }

    private CurrentUser person(Role role, Client client) {
        long n = NUMBER.incrementAndGet();
        return new CurrentUser(save(new User("user" + n + "@x.test", "{noop}secret", "User " + n, role, client)));
    }

    private <T> T save(T entity) {
        em.persist(entity);
        return entity;
    }
}
