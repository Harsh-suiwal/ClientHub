package com.clienthub.contract;

import com.clienthub.client.ClientRepository;
import com.clienthub.common.AppTime;
import com.clienthub.common.Option;
import com.clienthub.common.Page;
import com.clienthub.common.RuleException;
import com.clienthub.sla.BusinessCalendar;
import com.clienthub.sla.CalendarRepository;
import com.clienthub.sla.SlaPolicy;
import com.clienthub.ticket.Priority;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ContractService {

    public record ContractRow(Long id, String clientName, String name, String calendarName, LocalDate startsOn,
                              LocalDate endsOn, BigDecimal hourlyRate, List<Priority> priorities, String state) {
    }

    private final ContractRepository contracts;
    private final ClientRepository clients;
    private final CalendarRepository calendars;
    private final Clock clock;

    public ContractService(ContractRepository contracts, ClientRepository clients, CalendarRepository calendars,
                           Clock clock) {
        this.contracts = contracts;
        this.clients = clients;
        this.calendars = calendars;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Page<ContractRow> list(int number) {
        LocalDate today = AppTime.today(clock);
        Page<Contract> page = contracts.list(number);
        List<ContractRow> rows = page.items().stream().map(k -> new ContractRow(k.getId(), k.getClient().getName(),
                k.getName(), k.getCalendar().getName(), k.getStartsOn(), k.getEndsOn(), k.getHourlyRate(),
                k.getPolicies().stream().map(SlaPolicy::getPriority).sorted().toList(), state(k, today))).toList();
        return new Page<>(rows, page.number(), page.total());
    }

    @Transactional(readOnly = true)
    public List<Option> options() {
        return contracts.findAllWithClient().stream()
                .map(k -> Option.of(k.getId(), k.getClient().getName() + " / " + k.getName())).toList();
    }

    @Transactional(readOnly = true)
    public ContractForm form(Long id) {
        Contract contract = contracts.require(id);
        ContractForm form = new ContractForm();
        form.setId(contract.getId());
        form.setClientId(contract.getClient().getId());
        form.setCalendarId(contract.getCalendar().getId());
        form.setName(contract.getName());
        form.setStartsOn(contract.getStartsOn());
        form.setEndsOn(contract.getEndsOn());
        form.setHourlyRate(contract.getHourlyRate());
        for (SlaPolicy policy : contract.getPolicies()) {
            form.getPolicies().get(policy.getPriority()).setResponseMinutes(policy.getResponseMinutes());
            form.getPolicies().get(policy.getPriority()).setResolutionMinutes(policy.getResolutionMinutes());
        }
        return form;
    }

    public void save(ContractForm form) {
        BusinessCalendar calendar = calendars.require(form.getCalendarId());
        Contract contract;
        if (form.getId() == null) {
            contract = new Contract(clients.require(form.getClientId()), calendar, form.getName().trim(),
                    form.getStartsOn(), form.getEndsOn(), form.getHourlyRate());
            contracts.save(contract);
        } else {
            contract = contracts.require(form.getId());
            if (!contract.getClient().getId().equals(form.getClientId())) {
                throw new RuleException("A contract can't move to another client. Create a new contract instead.");
            }
            contract.change(calendar, form.getName().trim(), form.getStartsOn(), form.getEndsOn(),
                    form.getHourlyRate());
        }
        form.getPolicies().forEach((priority, policy) -> {
            if (policy.getResponseMinutes() == null) {
                contract.removePolicy(priority);
            } else {
                contract.setPolicy(priority, policy.getResponseMinutes(), policy.getResolutionMinutes());
            }
        });
    }

    private static String state(Contract contract, LocalDate today) {
        if (today.isBefore(contract.getStartsOn())) {
            return "Upcoming";
        }
        return today.isAfter(contract.getEndsOn()) ? "Ended" : "Active";
    }
}
