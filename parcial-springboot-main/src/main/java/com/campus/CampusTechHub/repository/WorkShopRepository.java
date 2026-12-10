package com.campus.CampusTechHub.repository;

import com.campus.CampusTechHub.entity.WorkShop;
import com.campus.CampusTechHub.entity.WorkShopStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface WorkShopRepository extends JpaRepository<WorkShop, Long> {

    List<WorkShop> findByStatus(WorkShopStatus status);

    List<WorkShop> findByCategoryIgnoreCase(String category);

    List<WorkShop> findByStatusAndCategoryIgnoreCase(
            WorkShopStatus status,
            String category
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from WorkShop w where w.id = :id")
    Optional<WorkShop> findByIdForUpdate(@Param("id") Long id);
}