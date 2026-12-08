package com.sapient.hfforderservice.repo;

import com.sapient.hfforderservice.dto.KeyCount;
import com.sapient.hfforderservice.dto.StatusCount;
import com.sapient.hfforderservice.dto.TrendingRestaurant;
import com.sapient.hfforderservice.model.Order;
import com.sapient.hfforderservice.model.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, String> {

    @EntityGraph(attributePaths = "items")
    Optional<Order> findWithItemsById(String id);

    Page<Order> findByUserIdOrderByCreatedAtDesc(String userId, Pageable pageable);

    Page<Order> findByRestaurantOwnerIdAndStatusInOrderByCreatedAtDesc(String ownerId, Collection<OrderStatus> statuses,
                                                                      Pageable pageable);

    List<Order> findByStatusAndCreatedAtBefore(OrderStatus status, Instant cutoff);

    @Query("""
            select new com.sapient.hfforderservice.dto.TrendingRestaurant(o.restaurantId, o.restaurantName, count(o))
            from CustomerOrder o
            where o.cityKey = :cityKey and o.createdAt >= :since and o.status in :statuses
            group by o.restaurantId, o.restaurantName
            order by count(o) desc""")
    List<TrendingRestaurant> trending(@Param("cityKey") String cityKey, @Param("since") Instant since,
                                      @Param("statuses") Collection<OrderStatus> statuses, Pageable pageable);

    @Query("""
            select new com.sapient.hfforderservice.dto.TrendingRestaurant(o.restaurantId, o.restaurantName, count(o))
            from CustomerOrder o
            where o.createdAt >= :since and o.status in :statuses
            group by o.restaurantId, o.restaurantName
            order by count(o) desc""")
    List<TrendingRestaurant> topRestaurants(@Param("since") Instant since,
                                            @Param("statuses") Collection<OrderStatus> statuses, Pageable pageable);

    @Query("""
            select new com.sapient.hfforderservice.dto.KeyCount(o.city, count(o), sum(o.totalAmount))
            from CustomerOrder o
            where o.createdAt >= :since and o.status in :statuses
            group by o.city
            order by sum(o.totalAmount) desc""")
    List<KeyCount> revenueByCity(@Param("since") Instant since, @Param("statuses") Collection<OrderStatus> statuses);

    @Query("""
            select new com.sapient.hfforderservice.dto.StatusCount(o.status, count(o), sum(o.totalAmount))
            from CustomerOrder o
            where o.createdAt >= :since
            group by o.status""")
    List<StatusCount> byStatus(@Param("since") Instant since);

    @Query("select count(distinct o.userId) from CustomerOrder o where o.createdAt >= :since and o.status in :statuses")
    long distinctCustomers(@Param("since") Instant since, @Param("statuses") Collection<OrderStatus> statuses);

    /** Light rows for the per-day chart; grouped in Java so the day boundary uses the app's timezone. */
    @Query("select o.createdAt, o.totalAmount from CustomerOrder o where o.createdAt >= :since and o.status in :statuses")
    List<Object[]> createdAndTotalSince(@Param("since") Instant since, @Param("statuses") Collection<OrderStatus> statuses);
}
