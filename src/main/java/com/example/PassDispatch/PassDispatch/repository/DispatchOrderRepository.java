package com.example.PassDispatch.PassDispatch.repository;

import com.example.PassDispatch.PassDispatch.entity.DispatchOrder;
import com.example.PassDispatch.PassDispatch.entity.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface DispatchOrderRepository extends JpaRepository<DispatchOrder, Long> {
    boolean existsByBankOrderRef(String bankOrderRef);

    List<DispatchOrder> findByStatusInAndTrackingIdIsNotNull(Collection<OrderStatus> statuses);

    List<DispatchOrder> findByStatusAndDispatcherIsNotNull(OrderStatus status);

    long countByDispatcherDispatcherIdAndStatusIn(Long dispatcherId, Collection<OrderStatus> statuses);

    @Query(value = """
            SELECT AVG(EXTRACT(EPOCH FROM (delivered_on - COALESCE(dispatched_at, created_at))) / 86400.0)
            FROM dispatch_orders
            WHERE dispatcher_id = :dispatcherId
              AND delivered_on IS NOT NULL
            """, nativeQuery = true)
    Double getAverageDeliveryDaysByDispatcher(@Param("dispatcherId") Long dispatcherId);
}
