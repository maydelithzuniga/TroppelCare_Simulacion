package com.tuckersoft.tropelcare.controller;

import com.tuckersoft.tropelcare.dto.PagedResponseDto;
import com.tuckersoft.tropelcare.dto.TropelCreateRequest;
import com.tuckersoft.tropelcare.dto.TropelDiaryResponseDto;
import com.tuckersoft.tropelcare.dto.TropelResponseDto;
import com.tuckersoft.tropelcare.service.TropelService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/tropels")
public class TropelController {
    private final TropelService tropelService;

    public TropelController(TropelService tropelService) {
        this.tropelService = tropelService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TropelResponseDto create(@Valid @RequestBody TropelCreateRequest request) {
        return tropelService.create(request);
    }

    @GetMapping
    public PagedResponseDto<TropelResponseDto> findAll(
            @RequestParam(required = false) String species,
            @RequestParam(required = false) String vitalState,
            @RequestParam(required = false) Long sectorId,
            @RequestParam(required = false) Long guardianId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return tropelService.findAll(species, vitalState, sectorId, guardianId, page, size);
    }

    @GetMapping("/{id}")
    public TropelResponseDto findById(@PathVariable Long id) {
        return tropelService.findById(id);
    }

    @GetMapping("/{id}/diary")
    public TropelDiaryResponseDto diary(@PathVariable Long id) {
        return tropelService.diary(id);
    }
}
