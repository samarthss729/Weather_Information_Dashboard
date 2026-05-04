package com.website.weather.service;

import com.website.weather.model.SystemEventLog;
import com.website.weather.repository.SystemEventLogRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SystemLogService {

	private final SystemEventLogRepository logRepository;

	public SystemLogService(SystemEventLogRepository logRepository) {
		this.logRepository = logRepository;
	}

	@Transactional
	public void log(SystemEventLog.Level level, String source, String message) {
		SystemEventLog row = new SystemEventLog();
		row.setLevel(level);
		row.setSource(source);
		row.setMessage(message);
		logRepository.save(row);
	}

	public List<SystemEventLog> recent(int max) {
		return logRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, max));
	}
}
