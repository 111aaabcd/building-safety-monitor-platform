package com.example.safety.dto;

import com.example.safety.entity.Alarm;
import com.example.safety.entity.MonitorData;

public record IngestResult(MonitorData data, Alarm alarm, boolean alarmTriggered, boolean merged) {
}