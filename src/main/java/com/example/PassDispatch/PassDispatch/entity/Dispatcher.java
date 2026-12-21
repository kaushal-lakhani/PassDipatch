package com.example.PassDispatch.PassDispatch.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "dispatchers")
@Getter
@Setter
public class Dispatcher {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long dispatcherId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "api_baseurl")
    private String apiBaseURL;

    private String apiKey;

    @ElementCollection
    @CollectionTable(
            name = "dispatcher_services",
            joinColumns = @JoinColumn(name = "dispatcher_id")
    )
    @Enumerated(EnumType.STRING)
    @Column(name = "service")
    private Set<DispatcherServices> servicesOffered = new HashSet<>();

    @ElementCollection
    @CollectionTable(
            name = "dispatcher_serviceable_states",
            joinColumns = @JoinColumn(name = "dispatcher_id")
    )
    @Enumerated(EnumType.STRING)
    @Column(name = "state")
    private Set<States> serviceableStates = new HashSet<>();

    @Column(precision = 10, scale = 2, nullable = false)
    private BigDecimal avgOrderCost = BigDecimal.ZERO;

    @Column(nullable = false)
    private boolean active = true;
}
