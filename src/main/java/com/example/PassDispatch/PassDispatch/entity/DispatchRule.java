package com.example.PassDispatch.PassDispatch.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "dispatch_rules")
@Getter
@Setter
public class DispatchRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long ruleId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bank_id")
    private Bank bank;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CustomerType customerType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DispatcherServices serviceType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "preferred_dispatcher_id")
    private Dispatcher preferredDispatcher;

    @Column(nullable = false)
    private int priority = 1;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
