package com.borrowbox.controller;

import com.borrowbox.dto.ApiResponse;
import com.borrowbox.dto.CommonDtos;
import com.borrowbox.repository.LocationRepository;
import com.borrowbox.util.DtoMapper;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/locations")
public class LocationController {

    private final LocationRepository locationRepository;
    private final DtoMapper dtoMapper;

    public LocationController(LocationRepository locationRepository, DtoMapper dtoMapper) {
        this.locationRepository = locationRepository;
        this.dtoMapper = dtoMapper;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<CommonDtos.LocationDto>>> listLocations(
            @RequestParam(required = false) String city) {
        var list = (city != null && !city.isBlank())
                ? locationRepository.findByCityIgnoreCaseAndActiveTrueOrderByAreaAsc(city.trim())
                : locationRepository.findByActiveTrueOrderByCityAscAreaAsc();
        return ResponseEntity.ok(ApiResponse.ok(list.stream().map(dtoMapper::toLocationDto).toList()));
    }
}
