package com.example.PassDispatch.PassDispatch.repository;

import com.example.PassDispatch.PassDispatch.entity.Dispatcher;
import com.example.PassDispatch.PassDispatch.entity.DispatcherServices;
import com.example.PassDispatch.PassDispatch.entity.States;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DispatcherRepository extends JpaRepository<Dispatcher, Long> {
    List<Dispatcher> findByActiveTrueAndServicesOfferedContainingAndServiceableStatesContaining(
            DispatcherServices serviceType,
            States state
    );

    List<Dispatcher> findByActiveTrueAndServiceableStatesContaining(States state);
}
