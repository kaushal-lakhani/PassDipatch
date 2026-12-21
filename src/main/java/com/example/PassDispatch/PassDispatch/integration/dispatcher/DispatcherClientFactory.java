package com.example.PassDispatch.PassDispatch.integration.dispatcher;

import com.example.PassDispatch.PassDispatch.entity.Dispatcher;
import com.example.PassDispatch.PassDispatch.exception.BaseException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DispatcherClientFactory {

    private final List<DispatcherClient> clients;

    public DispatcherClientFactory(List<DispatcherClient> clients) {
        this.clients = clients;
    }

    public DispatcherClient getClient(Dispatcher dispatcher) {
        return clients.stream()
                .filter(client -> client.supports(dispatcher))
                .findFirst()
                .orElseThrow(() -> new BaseException(
                        HttpStatus.NOT_IMPLEMENTED,
                        "No integration implementation found for dispatcher " + dispatcher.getName(),
                        "No DispatcherClient bean supports dispatcherId=" + dispatcher.getDispatcherId() + ", name=" + dispatcher.getName()
                ));
    }
}
