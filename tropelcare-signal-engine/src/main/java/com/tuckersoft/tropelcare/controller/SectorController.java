package com.tuckersoft.tropelcare.controller;

import com.tuckersoft.tropelcare.dto.SectorCreateRequest;
import com.tuckersoft.tropelcare.dto.SectorResponseDto;
import com.tuckersoft.tropelcare.service.SectorService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/sectors")
public class SectorController {
    private final SectorService sectorService;

    public SectorController(SectorService sectorService) {
        this.sectorService = sectorService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SectorResponseDto create(@Valid @RequestBody SectorCreateRequest request) {
        return sectorService.create(request);
    }

    @GetMapping
    public List<SectorResponseDto> findAll() {
        return sectorService.findAll();
    }

    @GetMapping("/{id}")
    public SectorResponseDto findById(@PathVariable Long id) {
        return sectorService.findById(id);
    }
}
