package com.togglecover.user.controller;

import com.togglecover.common.dto.ApiResponse;
import com.togglecover.user.dto.DailyToggleDTO;
import com.togglecover.user.dto.ToggleRequest;
import com.togglecover.user.service.DailyToggleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/users/toggle")
@RequiredArgsConstructor
@Tag(name = "Daily Toggle", description = "Daily coverage toggle management")
public class DailyToggleController {

    private final DailyToggleService toggleService;

    @Operation(summary = "Toggle ON coverage")
    @PostMapping("/on")
    public ResponseEntity<ApiResponse<DailyToggleDTO>> toggleOn(
            @RequestHeader("X-User-Id") String userId,
            @Valid @RequestBody ToggleRequest request) {
        request.setUserId(userId);
        DailyToggleDTO toggle = toggleService.toggleOn(request);
        return ResponseEntity.ok(ApiResponse.success("Coverage activated", toggle));
    }

    @Operation(summary = "Toggle OFF coverage")
    @PostMapping("/off")
    public ResponseEntity<ApiResponse<DailyToggleDTO>> toggleOff(
            @RequestHeader("X-User-Id") String userId,
            @Valid @RequestBody ToggleRequest request) {
        request.setUserId(userId);
        DailyToggleDTO toggle = toggleService.toggleOff(userId, request);
        return ResponseEntity.ok(ApiResponse.success("Coverage deactivated", toggle));
    }

    @Operation(summary = "Get today's toggle status")
    @GetMapping("/today")
    public ResponseEntity<ApiResponse<DailyToggleDTO>> getTodayToggle(
            @RequestHeader("X-User-Id") String userId) {
        DailyToggleDTO toggle = toggleService.getTodayToggle(userId);
        return ResponseEntity.ok(ApiResponse.success(toggle));
    }

    @Operation(summary = "Get toggle history")
    @GetMapping("/history")
    public ResponseEntity<ApiResponse<List<DailyToggleDTO>>> getToggleHistory(
            @RequestHeader("X-User-Id") String userId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        List<DailyToggleDTO> history = toggleService.getToggleHistory(userId, startDate, endDate);
        return ResponseEntity.ok(ApiResponse.success(history));
    }

    @Operation(summary = "Get current streak")
    @GetMapping("/streak")
    public ResponseEntity<ApiResponse<Integer>> getCurrentStreak(
            @RequestHeader("X-User-Id") String userId) {
        Integer streak = toggleService.getCurrentStreak(userId);
        return ResponseEntity.ok(ApiResponse.success(streak));
    }

    @Operation(summary = "Get monthly premium")
    @GetMapping("/premium/monthly")
    public ResponseEntity<ApiResponse<Double>> getMonthlyPremium(
            @RequestHeader("X-User-Id") String userId,
            @RequestParam int year,
            @RequestParam int month) {
        Double premium = toggleService.getMonthlyPremium(userId, year, month);
        return ResponseEntity.ok(ApiResponse.success(premium));
    }
}