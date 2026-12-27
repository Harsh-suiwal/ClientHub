package com.clienthub.config;

import com.clienthub.assignment.EngineerSkill;
import com.clienthub.assignment.Skill;
import com.clienthub.client.Client;
import com.clienthub.common.AppTime;
import com.clienthub.common.Labels;
import com.clienthub.contract.Contract;
import com.clienthub.invoice.Invoice;
import com.clienthub.invoice.InvoiceStatus;
import com.clienthub.project.Milestone;
import com.clienthub.project.Project;
import com.clienthub.project.ProjectStatus;
import com.clienthub.sla.BusinessCalendar;
import com.clienthub.sla.CalendarHours;
import com.clienthub.ticket.EventType;
import com.clienthub.ticket.Priority;
import com.clienthub.ticket.Ticket;
import com.clienthub.ticket.TicketCategory;
import com.clienthub.ticket.TicketComment;
import com.clienthub.ticket.TicketEvent;
import com.clienthub.ticket.TicketStatus;
import com.clienthub.timesheet.TimeEntry;
import com.clienthub.user.Role;
import com.clienthub.user.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Made-up companies and people for local runs. All dates are relative to today. */
@Component
public class DemoData {

    private static final String PASSWORD = "Demo@123";

    @PersistenceContext
    private EntityManager em;

    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public DemoData(PasswordEncoder passwordEncoder, Clock clock) {
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    /** Runs inside the transaction of StartupData, and only when there are no users yet. */
    public void create() {
        Instant now = clock.instant();
        LocalDate today = AppTime.today(clock);
        String hash = passwordEncoder.encode(PASSWORD);

        // Companies and people
        Client saffron = save(new Client("SAFFRON", "Saffron Retail", "billing@saffron.test"));
        Client bluepeak = save(new Client("BLUEPEAK", "Bluepeak Logistics", "accounts@bluepeak.test"));
        save(new User("admin@clienthub.test", hash, "Anita Desai", Role.ADMIN, null));
        User manager = save(new User("manager@clienthub.test", hash, "Rohan Mehta", Role.MANAGER, null));
        User asha = save(new User("asha@clienthub.test", hash, "Asha Rao", Role.ENGINEER, null));
        User vikram = save(new User("vikram@clienthub.test", hash, "Vikram Singh", Role.ENGINEER, null));
        User neha = save(new User("neha@clienthub.test", hash, "Neha Iyer", Role.ENGINEER, null));
        User priya = save(new User("priya@saffron.test", hash, "Priya Kapoor", Role.CLIENT, saffron));
        User arjun = save(new User("arjun@bluepeak.test", hash, "Arjun Nair", Role.CLIENT, bluepeak));

        // Skills and categories
        Skill network = save(new Skill("Networking"));
        Skill database = save(new Skill("Databases"));
        Skill web = save(new Skill("Web applications"));
        Skill cloud = save(new Skill("Cloud"));
        save(new EngineerSkill(asha, web, 5));
        save(new EngineerSkill(asha, database, 3));
        save(new EngineerSkill(vikram, network, 5));
        save(new EngineerSkill(vikram, cloud, 4));
        save(new EngineerSkill(neha, database, 5));
        save(new EngineerSkill(neha, cloud, 3));
        TicketCategory networkIssue = save(new TicketCategory("Network and VPN", network));
        TicketCategory dataIssue = save(new TicketCategory("Database and reports", database));
        TicketCategory webIssue = save(new TicketCategory("Website or app", web));
        TicketCategory hosting = save(new TicketCategory("Servers and hosting", cloud));
        TicketCategory question = save(new TicketCategory("General question", null));

        // Working hours, contracts and promises
        List<LocalDate> holidays = List.of(LocalDate.of(today.getYear(), 1, 26), LocalDate.of(today.getYear(), 8, 15),
                LocalDate.of(today.getYear(), 10, 2), LocalDate.of(today.getYear(), 12, 25),
                LocalDate.of(today.getYear() + 1, 1, 26));
        BusinessCalendar office = save(new BusinessCalendar("India office hours", "Asia/Kolkata",
                officeHours(), holidays));
        BusinessCalendar always = save(new BusinessCalendar("24 x 7 support", "Asia/Kolkata",
                Arrays.stream(DayOfWeek.values()).map(d -> new CalendarHours(d, 0, 1440)).toList(), List.of()));
        Contract saffronCare = contract(saffron, office, "Retail care plan", today, "1500.00");
        saffronCare.setPolicy(Priority.LOW, 480, 2400);
        saffronCare.setPolicy(Priority.MEDIUM, 240, 1440);
        saffronCare.setPolicy(Priority.HIGH, 120, 480);
        saffronCare.setPolicy(Priority.CRITICAL, 30, 240);
        Contract bluepeakCare = contract(bluepeak, always, "Always-on support", today, "2200.00");
        bluepeakCare.setPolicy(Priority.MEDIUM, 240, 2880);
        bluepeakCare.setPolicy(Priority.HIGH, 60, 720);
        bluepeakCare.setPolicy(Priority.CRITICAL, 15, 240);

        // Tickets that need work now
        ticket(priya, saffronCare, Priority.HIGH, webIssue, "Checkout page shows a blank screen",
                "Since this morning, customers on Android see a white page after they press Pay.",
                now.minus(minutes(35)));
        ticket(arjun, bluepeakCare, Priority.CRITICAL, networkIssue, "Pune warehouse has lost its VPN connection",
                "All scanners at the Pune site are offline. We can't dispatch any trucks.", now.minus(minutes(8)));
        ticket(priya, saffronCare, Priority.LOW, question, "How do we add a new store manager?",
                "We are opening a store in Jaipur and need one more login.", now.minus(minutes(150)));
        ticket(arjun, bluepeakCare, Priority.MEDIUM, dataIssue, "Monthly delivery report has two missing days",
                "The report for last month skips the 11th and the 12th.", now.minus(minutes(95)));

        Ticket slow = ticket(priya, saffronCare, Priority.MEDIUM, dataIssue, "Stock report takes ten minutes to open",
                "The daily stock report used to open in a few seconds.", at(today, 3, 11));
        start(slow, neha, at(today, 3, 12));
        reply(slow, neha, "Thanks, I can see the slow query. I am checking the index on the stock table.",
                at(today, 3, 13), false);
        reply(slow, neha, "The index was dropped in the last release. Rebuild it after 20:00.", at(today, 3, 15), true);

        Ticket late = ticket(arjun, bluepeakCare, Priority.HIGH, hosting, "Tracking server restarts every night",
                "The live tracking map is down for about 15 minutes at 02:00.", at(today, 2, 9));
        start(late, vikram, at(today, 2, 10));
        reply(late, vikram, "The server runs out of memory during the backup. I am moving the backup job.",
                at(today, 2, 10).plus(minutes(20)), false);

        Ticket labels = ticket(arjun, bluepeakCare, Priority.MEDIUM, webIssue, "Label printing cuts off long addresses",
                "Addresses with more than four lines lose the PIN code.", now.minus(minutes(600)));
        start(labels, asha, now.minus(minutes(560)));
        reply(labels, asha, "I can reproduce it with your sample. A fix is in progress.", now.minus(minutes(520)),
                false);

        Ticket coupon = ticket(priya, saffronCare, Priority.HIGH, webIssue, "Coupon FESTIVE20 gives no discount",
                "The coupon is accepted, but the total stays the same.", at(today, 4, 10));
        start(coupon, asha, at(today, 4, 10).plus(minutes(25)));
        reply(coupon, asha, "Could you send the order number of one affected customer?", at(today, 4, 11), false);
        move(coupon, asha, TicketStatus.WAITING_CLIENT, at(today, 4, 11).plus(minutes(2)));

        // Finished work
        Ticket wifi = ticket(priya, saffronCare, Priority.MEDIUM, networkIssue,
                "Billing counter Wi-Fi drops every hour",
                "Counter 3 loses the connection and has to restart the billing app.", at(today, 7, 10));
        start(wifi, vikram, at(today, 7, 11));
        reply(wifi, vikram, "The access point changes channel every hour. I fixed the channel now.",
                at(today, 7, 12), false);
        move(wifi, vikram, TicketStatus.RESOLVED, at(today, 6, 15));

        String[][] history = {
                {"Password reset email never arrives", "WEB"}, {"Export orders to Excel fails", "DATA"},
                {"Branch office can't open the intranet", "NET"}, {"SSL certificate warning on the shop", "HOST"},
                {"Wrong GST rate on two products", "WEB"}, {"Nightly backup did not run", "HOST"},
                {"Duplicate customers after import", "DATA"}, {"Slow file transfer to the Delhi hub", "NET"},
                {"Search ignores product codes", "WEB"}, {"Disk almost full on the report server", "HOST"},
                {"Driver app logs out every hour", "WEB"}, {"New printer can't be found on the network", "NET"}};
        List<Ticket> closed = new ArrayList<>();
        for (int n = 0; n < history.length; n++) {
            boolean forSaffron = n % 2 == 0;
            User engineer = switch (history[n][1]) {
                case "WEB" -> asha;
                case "DATA" -> neha;
                default -> vikram;
            };
            TicketCategory category = switch (history[n][1]) {
                case "WEB" -> webIssue;
                case "DATA" -> dataIssue;
                case "NET" -> networkIssue;
                default -> hosting;
            };
            int daysAgo = 9 + n * 4;
            Instant created = at(today, daysAgo, 10);
            Ticket ticket = ticket(forSaffron ? priya : arjun, forSaffron ? saffronCare : bluepeakCare,
                    n % 3 == 0 ? Priority.HIGH : Priority.MEDIUM, category, history[n][0],
                    "Please check this when you can. It affects our daily work.", created);
            start(ticket, engineer, created.plus(minutes(20 + n * 3L)));
            reply(ticket, engineer, "I found the cause and I am working on a fix.", created.plus(minutes(35 + n * 9L)),
                    false);
            // Every fourth ticket took too long
            move(ticket, engineer, TicketStatus.RESOLVED,
                    created.plus(n % 4 == 3 ? Duration.ofDays(6) : minutes(180 + n * 10L)));
            move(ticket, ticket.getRequester(), TicketStatus.CLOSED, created.plus(Duration.ofDays(7)));
            closed.add(ticket);
        }

        // Projects
        Project shop = save(new Project(saffronCare, manager, "Online store redesign", ProjectStatus.ACTIVE,
                today.minusDays(60), today.plusDays(45)));
        shop.addMember(asha);
        shop.addMember(neha);
        milestone(shop, "Design approved", today.minusDays(40), true);
        milestone(shop, "New checkout live", today.minusDays(3), false);
        milestone(shop, "Launch", today.plusDays(40), false);
        Project moving = save(new Project(bluepeakCare, manager, "Move tracking to the cloud", ProjectStatus.ACTIVE,
                today.minusDays(35), today.plusDays(70)));
        moving.addMember(vikram);
        moving.addMember(neha);
        milestone(moving, "Test environment ready", today.minusDays(15), true);
        milestone(moving, "First site moved", today.plusDays(12), false);
        Project audit = save(new Project(saffronCare, manager, "Security review", ProjectStatus.PLANNED,
                today.plusDays(20), today.plusDays(50)));
        audit.addMember(vikram);
        save(new Project(bluepeakCare, manager, "Driver app 1.0", ProjectStatus.COMPLETED,
                today.minusDays(200), today.minusDays(70)));

        // Time: old entries are approved, last week's are submitted, and the newest are drafts
        List<TimeEntry> saffronTime = new ArrayList<>();
        List<TimeEntry> bluepeakTime = new ArrayList<>();
        for (Ticket ticket : closed) {
            LocalDate day = ticket.getCreatedAt().atZone(AppTime.ZONE).toLocalDate();
            TimeEntry entry = save(new TimeEntry(ticket.getAssignee(), ticket, null, day, 95, true,
                    "Found and fixed the cause"));
            entry.submit();
            entry.approve(manager, now);
            (ticket.getClient() == saffron ? saffronTime : bluepeakTime).add(entry);
        }
        String[] shopWork = {"Product page layout", "Checkout form", "Search filters", "Code review", "Bug fixes"};
        String[] cloudWork = {"Server setup", "Data copy test", "Monitoring", "Network rules", "Team meeting"};
        for (int daysAgo = 40; daysAgo >= 0; daysAgo--) {
            LocalDate day = today.minusDays(daysAgo);
            if (day.getDayOfWeek().getValue() > 5) {
                continue;
            }
            int n = daysAgo % 5;
            TimeEntry first = save(new TimeEntry(daysAgo % 2 == 0 ? asha : neha, null, shop, day, 150 + n * 30,
                    n != 3, shopWork[n]));
            TimeEntry second = save(new TimeEntry(vikram, null, moving, day, 120 + n * 45, n != 4, cloudWork[n]));
            if (daysAgo > 1) {
                first.submit();
                second.submit();
            }
            if (daysAgo > 7) {
                first.approve(manager, now);
                second.approve(manager, now);
                saffronTime.add(first);
                bluepeakTime.add(second);
            } else if (daysAgo == 3 || daysAgo == 4) {
                first.reject(manager, "Please say which page you worked on", now);
            }
        }

        // Invoices: the newest approved time stays unbilled, so you can create one yourself
        invoice(saffron, saffronCare, saffronTime, today.minusDays(56), today.minusDays(29), InvoiceStatus.PAID, now);
        invoice(saffron, saffronCare, saffronTime, today.minusDays(28), today.minusDays(15), InvoiceStatus.ISSUED, now);
        invoice(bluepeak, bluepeakCare, bluepeakTime, today.minusDays(56), today.minusDays(29), InvoiceStatus.ISSUED,
                now);
        invoice(bluepeak, bluepeakCare, bluepeakTime, today.minusDays(28), today.minusDays(15), InvoiceStatus.DRAFT,
                now);
    }

    private static List<CalendarHours> officeHours() {
        List<CalendarHours> hours = new ArrayList<>();
        for (DayOfWeek day : DayOfWeek.values()) {
            if (day.getValue() <= 5) {
                hours.add(new CalendarHours(day, 9 * 60, 13 * 60));
                hours.add(new CalendarHours(day, 14 * 60, 18 * 60));
            }
        }
        return hours;
    }

    private Contract contract(Client client, BusinessCalendar calendar, String name, LocalDate today, String rate) {
        return save(new Contract(client, calendar, name, today.minusMonths(8), today.plusMonths(10),
                new BigDecimal(rate)));
    }

    private Ticket ticket(User requester, Contract contract, Priority priority, TicketCategory category, String title,
                          String description, Instant created) {
        Ticket ticket = save(new Ticket(requester, contract, contract.policy(priority).orElseThrow(), category, title,
                description, created));
        save(new TicketEvent(ticket, requester, EventType.CREATED, "New request", created));
        return ticket;
    }

    private void start(Ticket ticket, User engineer, Instant when) {
        ticket.start(engineer);
        save(new TicketEvent(ticket, engineer, EventType.ASSIGNED, "Claimed by " + engineer.getFullName(), when));
    }

    private void reply(Ticket ticket, User author, String text, Instant when, boolean internal) {
        save(new TicketComment(ticket, author, text, internal, when));
        if (!internal) {
            ticket.recordStaffReply(when);
        }
    }

    private void move(Ticket ticket, User actor, TicketStatus target, Instant when) {
        ticket.moveTo(target, when);
        save(new TicketEvent(ticket, actor, EventType.STATUS_CHANGED, "Moved to " + Labels.of(target), when));
    }

    private void milestone(Project project, String name, LocalDate dueOn, boolean done) {
        Milestone milestone = save(new Milestone(project, name, dueOn));
        if (done) {
            milestone.toggle(dueOn);
        }
    }

    private void invoice(Client client, Contract contract, List<TimeEntry> time, LocalDate from, LocalDate to,
                         InvoiceStatus status, Instant now) {
        Invoice invoice = new Invoice(client, from, to, new BigDecimal("18.00"), now);
        time.stream().filter(TimeEntry::isBillable)
                .filter(e -> !e.getWorkDate().isBefore(from) && !e.getWorkDate().isAfter(to))
                .sorted(Comparator.comparing(TimeEntry::getWorkDate))
                .forEach(e -> invoice.addLine(e, e.getWorkDate() + " | " + (e.getTicket() != null
                        ? "Ticket #" + e.getTicket().getId() + " " + e.getTicket().getTitle()
                        : "Project " + e.getProject().getName()) + " | " + e.getUser().getFullName(),
                        contract.getHourlyRate()));
        save(invoice);
        invoice.assignNumber();
        if (status != InvoiceStatus.DRAFT) {
            invoice.moveTo(InvoiceStatus.ISSUED);
        }
        if (status == InvoiceStatus.PAID) {
            invoice.moveTo(InvoiceStatus.PAID);
        }
    }

    private static Instant at(LocalDate today, int daysAgo, int hour) {
        return today.minusDays(daysAgo).atTime(hour, 0).atZone(AppTime.ZONE).toInstant();
    }

    private static Duration minutes(long minutes) {
        return Duration.ofMinutes(minutes);
    }

    private <T> T save(T entity) {
        em.persist(entity);
        return entity;
    }
}
