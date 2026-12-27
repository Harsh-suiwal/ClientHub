package com.clienthub.client;

import com.clienthub.common.Option;
import com.clienthub.common.Page;
import com.clienthub.common.RuleException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ClientService {

    private final ClientRepository clients;

    public ClientService(ClientRepository clients) {
        this.clients = clients;
    }

    @Transactional(readOnly = true)
    public Page<ClientRow> list(int page) {
        return clients.search(page);
    }

    @Transactional(readOnly = true)
    public List<Option> options() {
        return clients.findAll().stream().map(c -> Option.of(c.getId(), c.getName())).toList();
    }

    @Transactional(readOnly = true)
    public ClientForm form(Long id) {
        Client client = clients.require(id);
        ClientForm form = new ClientForm();
        form.setId(client.getId());
        form.setCode(client.getCode());
        form.setName(client.getName());
        form.setBillingEmail(client.getBillingEmail());
        form.setActive(client.isActive());
        return form;
    }

    public void save(ClientForm form) {
        String code = form.getCode().trim().toUpperCase();
        clients.findByCode(code).filter(other -> !other.getId().equals(form.getId())).ifPresent(other -> {
            throw new RuleException("The code " + code + " is already used by " + other.getName());
        });
        if (form.getId() == null) {
            clients.save(new Client(code, form.getName().trim(), form.getBillingEmail().trim()));
        } else {
            clients.require(form.getId())
                    .change(code, form.getName().trim(), form.getBillingEmail().trim(), form.isActive());
        }
    }
}
