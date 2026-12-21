package com.example.PassDispatch.PassDispatch.repository;

import com.example.PassDispatch.PassDispatch.entity.CustomerType;
import com.example.PassDispatch.PassDispatch.entity.DispatchRule;
import com.example.PassDispatch.PassDispatch.entity.DispatcherServices;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DispatchRuleRepository extends JpaRepository<DispatchRule, Long> {
    List<DispatchRule> findByBankBankIdAndCustomerTypeAndActiveTrueOrderByPriorityAsc(Long bankId, CustomerType customerType);

    List<DispatchRule> findByBankIsNullAndCustomerTypeAndActiveTrueOrderByPriorityAsc(CustomerType customerType);

    Page<DispatchRule> findByBankIsNull(Pageable pageable);

    Page<DispatchRule> findByBankBankId(Long bankId, Pageable pageable);

    boolean existsByBankIsNullAndCustomerTypeAndPriorityAndActiveTrue(CustomerType customerType, int priority);

    boolean existsByBankIsNullAndCustomerTypeAndServiceTypeAndActiveTrue(CustomerType customerType, DispatcherServices serviceType);

    boolean existsByBankBankIdAndCustomerTypeAndPriorityAndActiveTrue(Long bankId, CustomerType customerType, int priority);

    boolean existsByBankBankIdAndCustomerTypeAndServiceTypeAndActiveTrue(Long bankId, CustomerType customerType, DispatcherServices serviceType);
}
