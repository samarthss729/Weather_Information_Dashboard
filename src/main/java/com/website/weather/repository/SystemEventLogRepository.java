package com.website.weather.repository;

import com.website.weather.model.SystemEventLog;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SystemEventLogRepository extends JpaRepository<SystemEventLog, Long> {

	List<SystemEventLog> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
