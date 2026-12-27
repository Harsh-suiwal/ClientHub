package com.clienthub.ticket;

import com.clienthub.assignment.AssignmentService;
import com.clienthub.assignment.EngineerCandidate;
import com.clienthub.common.AppTime;
import com.clienthub.common.Labels;
import com.clienthub.common.NotFoundException;
import com.clienthub.common.Page;
import com.clienthub.common.RuleException;
import com.clienthub.contract.Contract;
import com.clienthub.contract.ContractRepository;
import com.clienthub.notification.OutboxService;
import com.clienthub.sla.BusinessClock;
import com.clienthub.sla.Deadline;
import com.clienthub.sla.SlaPolicy;
import com.clienthub.sla.SlaState;
import com.clienthub.user.CurrentUser;
import com.clienthub.user.Role;
import com.clienthub.user.User;
import com.clienthub.user.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** All ticket use cases. Each public method is one transaction. */
@Service
@Transactional
public class TicketService {

    private static final int BOARD_LIMIT = 200;

    private final TicketRepository tickets;
    private final CategoryRepository categories;
    private final ContractRepository contracts;
    private final UserRepository users;
    private final AssignmentService assignment;
    private final OutboxService outbox;
    private final Clock clock;

    public TicketService(TicketRepository tickets, CategoryRepository categories, ContractRepository contracts,
                         UserRepository users, AssignmentService assignment, OutboxService outbox, Clock clock) {
        this.tickets = tickets;
        this.categories = categories;
        this.contracts = contracts;
        this.users = users;
        this.assignment = assignment;
        this.outbox = outbox;
        this.clock = clock;
    }

    // ---------- Reading ----------

    @Transactional(readOnly = true)
    public Page<TicketRow> search(TicketFilter filter, int page, CurrentUser me) {
        return tickets.search(scope(filter, me), clock.instant(), page);
    }

    /** Cards grouped by status, for the board view. */
    @Transactional(readOnly = true)
    public Map<TicketStatus, List<TicketRow>> board(TicketFilter filter, CurrentUser me) {
        Map<TicketStatus, List<TicketRow>> columns = new EnumMap<>(TicketStatus.class);
        for (TicketStatus status : TicketStatus.values()) {
            if (status != TicketStatus.CLOSED) {
                columns.put(status, new ArrayList<>());
            }
        }
        tickets.board(scope(filter, me), clock.instant(), BOARD_LIMIT)
                .forEach(row -> columns.get(row.status()).add(row));
        return columns;
    }

    @Transactional(readOnly = true)
    public TicketCounts counts(CurrentUser me) {
        return tickets.counts(me.getClientId(), clock.instant());
    }

    @Transactional(readOnly = true)
    public TicketView view(Long id, CurrentUser me) {
        Ticket t = tickets.requireWithDetails(id);
        checkVisible(t, me);
        return new TicketView(t.getId(), t.getTitle(), t.getDescription(), t.getPriority(), t.getStatus(),
                t.getClient().getName(), t.getContract().getName(), t.getCategory().getName(),
                t.getRequester().getFullName(), t.getAssignee() == null ? null : t.getAssignee().getFullName(),
                t.getCreatedAt(), response(t), resolution(t),
                tickets.comments(id, !me.isClient()), tickets.events(id), actions(t, me));
    }

    /** What the client's contract promises today, per priority. Empty when the priority is not covered. */
    @Transactional(readOnly = true)
    public Map<Priority, SlaPolicy> promises(CurrentUser me) {
        Map<Priority, SlaPolicy> promises = new EnumMap<>(Priority.class);
        for (Priority priority : Priority.values()) {
            contracts.findActive(me.getClientId(), priority, AppTime.today(clock))
                    .flatMap(contract -> contract.policy(priority))
                    .ifPresent(policy -> promises.put(priority, policy));
        }
        return promises;
    }

    // ---------- Changing ----------

    public Long create(TicketForm form, CurrentUser me) {
        User requester = users.require(me.getId());
        Contract contract = contracts.findActive(me.getClientId(), form.getPriority(), AppTime.today(clock))
                .orElseThrow(() -> new RuleException("Your company has no active contract that covers "
                        + Labels.of(form.getPriority()) + " priority. Choose another priority or contact us."));
        SlaPolicy policy = contract.policy(form.getPriority()).orElseThrow();
        Instant now = clock.instant();
        Ticket ticket = new Ticket(requester, contract, policy, categories.require(form.getCategoryId()),
                form.getTitle().trim(), form.getDescription().trim(), now);
        tickets.save(ticket);
        tickets.saveEvent(new TicketEvent(ticket, requester, EventType.CREATED,
                Labels.of(ticket.getPriority()) + " priority", now));
        for (User manager : users.findActive(Role.MANAGER)) {
            outbox.add(manager.getEmail(), "New ticket #" + ticket.getId(), ticket.getTitle());
        }
        return ticket.getId();
    }

    /**
     * If several engineers claim one ticket together, each reads the same version number.
     * The first commit wins. The others fail on @Version and get a 409 page.
     */
    public void claim(Long id, CurrentUser me) {
        User engineer = users.require(me.getId());
        Ticket ticket = tickets.require(id);
        ticket.start(engineer);
        addEvent(ticket, engineer, EventType.ASSIGNED, "Claimed by " + engineer.getFullName());
    }

    public void assign(Long id, Long engineerId, CurrentUser me) {
        Ticket ticket = tickets.require(id);
        User engineer = users.require(engineerId);
        if (engineer.getRole() != Role.ENGINEER || !engineer.isActive()) {
            throw new RuleException("Choose an active engineer");
        }
        if (ticket.getStatus() == TicketStatus.OPEN) {
            ticket.start(engineer);
        } else {
            ticket.reassign(engineer);
        }
        addEvent(ticket, users.require(me.getId()), EventType.ASSIGNED, "Assigned to " + engineer.getFullName());
        tellEngineer(ticket, engineer);
    }

    /** Returns the engineer's name, or empty when nobody fits. Then the ticket stays OPEN and managers are told. */
    public Optional<String> autoAssign(Long id, CurrentUser me) {
        Ticket ticket = tickets.require(id);
        if (ticket.getStatus() != TicketStatus.OPEN) {
            throw new RuleException("Only an open ticket can be assigned automatically");
        }
        TicketCategory category = ticket.getCategory();
        Optional<EngineerCandidate> choice =
                assignment.choose(category.getSkill() == null ? null : category.getSkill().getId());
        if (choice.isEmpty()) {
            for (User manager : users.findActive(Role.MANAGER)) {
                outbox.add(manager.getEmail(), "Nobody is free for ticket #" + id,
                        "No engineer with the right skill has free capacity: " + ticket.getTitle());
            }
            return Optional.empty();
        }
        User engineer = users.require(choice.get().id());
        ticket.start(engineer);
        addEvent(ticket, users.require(me.getId()), EventType.ASSIGNED,
                "Assigned to " + engineer.getFullName() + " automatically");
        tellEngineer(ticket, engineer);
        return Optional.of(engineer.getFullName());
    }

    public void move(Long id, TicketStatus target, CurrentUser me) {
        Ticket ticket = tickets.requireWithDetails(id);
        checkVisible(ticket, me);
        if (!ticket.getStatus().next().contains(target)) {
            throw new RuleException("A ticket can't go from " + Labels.of(ticket.getStatus()) + " to "
                    + Labels.of(target));
        }
        if (!moves(ticket, me).contains(target)) {
            throw new AccessDeniedException("This user can't move ticket " + id + " to " + target);
        }
        move(ticket, target, users.require(me.getId()));
    }

    public void comment(Long id, CommentForm form, CurrentUser me) {
        Ticket ticket = tickets.requireWithDetails(id);
        checkVisible(ticket, me);
        if (ticket.getStatus() == TicketStatus.CLOSED) {
            throw new RuleException("This ticket is closed. Please open a new one.");
        }
        if (!canWorkOn(ticket, me) && !me.isClient()) {
            throw new AccessDeniedException("Only the assigned engineer or a manager can comment");
        }
        User author = users.require(me.getId());
        boolean internal = form.isInternal() && !me.isClient();
        Instant now = clock.instant();
        tickets.saveComment(new TicketComment(ticket, author, form.getBody().trim(), internal, now));
        if (internal) {
            return;
        }
        if (me.isClient()) {
            if (ticket.getStatus() == TicketStatus.WAITING_CLIENT) {
                move(ticket, TicketStatus.IN_PROGRESS, author);
            }
            if (ticket.getAssignee() != null) {
                outbox.add(ticket.getAssignee().getEmail(), "Client reply on ticket #" + id, form.getBody().trim());
            }
        } else {
            ticket.recordStaffReply(now);
            outbox.add(ticket.getRequester().getEmail(), "Reply on your ticket #" + id, form.getBody().trim());
        }
    }

    // ---------- Rules ----------

    /** A client who asks for another company's ticket gets 404, so its existence isn't revealed. */
    private static void checkVisible(Ticket ticket, CurrentUser me) {
        if (me.isClient() && !ticket.getClient().getId().equals(me.getClientId())) {
            throw new NotFoundException("Ticket " + ticket.getId() + " belongs to another client");
        }
    }

    private static boolean canWorkOn(Ticket ticket, CurrentUser me) {
        return me.isManager() || (me.isEngineer() && ticket.isAssignedTo(me.getId()));
    }

    /** The moves this user may make now. An OPEN ticket moves only by claiming or assigning it. */
    private static List<TicketStatus> moves(Ticket ticket, CurrentUser me) {
        boolean allowed = switch (ticket.getStatus()) {
            case IN_PROGRESS, WAITING_CLIENT -> canWorkOn(ticket, me);
            case RESOLVED -> me.isClient() || me.isManager();
            case OPEN, CLOSED -> false;
        };
        return allowed ? ticket.getStatus().next().stream().sorted().toList() : List.of();
    }

    private static TicketView.Actions actions(Ticket ticket, CurrentUser me) {
        TicketStatus status = ticket.getStatus();
        boolean open = status == TicketStatus.OPEN;
        return new TicketView.Actions(
                me.isEngineer() && open,
                me.isManager() && (open || status == TicketStatus.IN_PROGRESS),
                status != TicketStatus.CLOSED && (me.isClient() || canWorkOn(ticket, me)),
                !me.isClient(),
                moves(ticket, me));
    }

    /** Clients always see only their own company, whatever the address says. */
    private static TicketFilter scope(TicketFilter filter, CurrentUser me) {
        if (me.isClient()) {
            filter.setClientId(me.getClientId());
        }
        return filter;
    }

    private void move(Ticket ticket, TicketStatus target, User actor) {
        TicketStatus before = ticket.getStatus();
        ticket.moveTo(target, clock.instant());
        addEvent(ticket, actor, EventType.STATUS_CHANGED, Labels.of(before) + " to " + Labels.of(target));
        if (target == TicketStatus.RESOLVED) {
            outbox.add(ticket.getRequester().getEmail(), "Ticket #" + ticket.getId() + " is resolved",
                    "Please close it, or reopen it if the problem is still there: " + ticket.getTitle());
        }
    }

    private void addEvent(Ticket ticket, User actor, EventType type, String detail) {
        tickets.saveEvent(new TicketEvent(ticket, actor, type, detail, clock.instant()));
    }

    private void tellEngineer(Ticket ticket, User engineer) {
        outbox.add(engineer.getEmail(), "Ticket #" + ticket.getId() + " is assigned to you", ticket.getTitle());
    }

    private TicketView.Sla response(Ticket t) {
        Instant due = t.getResponseDueAt();
        Instant done = t.getFirstRespondedAt();
        if (done != null) {
            return finished(due, done);
        }
        if (t.getResolvedAt() != null) {
            return finished(due, t.getResolvedAt());
        }
        BusinessClock hours = t.getContract().getCalendar().clock();
        long total = hours.between(t.getCreatedAt(), due).toMinutes();
        return running(Deadline.measure(hours, clock.instant(), due, total), false);
    }

    private TicketView.Sla resolution(Ticket t) {
        Instant due = t.getResolutionDueAt();
        if (t.getResolvedAt() != null) {
            return finished(due, t.getResolvedAt());
        }
        BusinessClock hours = t.getContract().getCalendar().clock();
        long total = t.getContract().policy(t.getPriority()).map(p -> (long) p.getResolutionMinutes())
                .orElseGet(() -> hours.between(t.getCreatedAt(), due).toMinutes());
        boolean paused = t.getStatus().isPaused();
        Instant at = paused ? t.getPausedAt() : clock.instant();
        return running(Deadline.measure(hours, at, due, total), paused);
    }

    private static TicketView.Sla finished(Instant due, Instant done) {
        return new TicketView.Sla(done.isAfter(due) ? SlaState.MISSED : SlaState.MET, due, 100, 0, done);
    }

    private static TicketView.Sla running(Deadline deadline, boolean paused) {
        SlaState state;
        if (deadline.passed()) {
            state = SlaState.OVERDUE;
        } else if (paused) {
            state = SlaState.PAUSED;
        } else {
            state = deadline.nearlyDue() ? SlaState.DUE_SOON : SlaState.ON_TRACK;
        }
        return new TicketView.Sla(state, deadline.dueAt(), deadline.percentUsed(), deadline.leftMinutes(), null);
    }
}
