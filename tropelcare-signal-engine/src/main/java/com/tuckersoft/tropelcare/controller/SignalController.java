package com.tuckersoft.tropelcare.controller;

import com.tuckersoft.tropelcare.dto.*;
import com.tuckersoft.tropelcare.service.SignalService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/signals")
public class SignalController {
    private final SignalService signalService;

    public SignalController(SignalService signalService) {
        this.signalService = signalService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SignalResponseDto create(@Valid @RequestBody SignalCreateRequest request) {
        return signalService.create(request);
    }

    @GetMapping
    public PagedResponseDto<SignalResponseDto> findAll(
            @RequestParam(required = false) String signalType,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long tropelId,
            @RequestParam(required = false) Long guardianId,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return signalService.findAll(signalType, severity, status, tropelId, guardianId, from, to, page, size);
    }

    @GetMapping("/{id}")
    public SignalResponseDto findById(@PathVariable Long id) {
        return signalService.findById(id);
    }

    @GetMapping("/{id}/care-response")
    public CareResponseDto findCareResponse(@PathVariable Long id) {
        return signalService.findCareResponse(id);
    }

    @GetMapping("/{id}/notifications")
    public List<NotificationLogDto> findNotificationLogs(@PathVariable Long id) {
        return signalService.findNotificationLogs(id);
    }
}
