package com.firstclub.membership.controller;

import com.firstclub.membership.dto.response.TierResponse;
import com.firstclub.membership.service.TierService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/tiers")
@RequiredArgsConstructor
@Tag(name = "Tiers", description = "Browse membership tiers and their configured benefits")
public class TierController {

    private final TierService tierService;

    @Operation(summary = "List active tiers with their configured benefits",
            description = "Cached in-memory; see README Caching section. Ordered lowest-to-highest rank.")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "OK",
            content = @Content(array = @ArraySchema(schema = @Schema(implementation = TierResponse.class)))))
    @GetMapping
    public ResponseEntity<List<TierResponse>> getTiers() {
        return ResponseEntity.ok(tierService.getActiveTiers());
    }
}
