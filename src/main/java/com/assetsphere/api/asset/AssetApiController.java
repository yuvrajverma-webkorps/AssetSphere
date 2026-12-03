package com.assetsphere.api.asset;

import com.assetsphere.api.dto.ApiResponse;
import com.assetsphere.asset.Asset;
import com.assetsphere.asset.AssetRepository;
import com.assetsphere.asset.AssetService;
import com.assetsphere.asset.AssetStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/assets")
@Validated
public class AssetApiController {

    private final AssetService service;

    private final AssetRepository repository;

    public AssetApiController(AssetService service, AssetRepository repository) {
        this.service = service;
        this.repository = repository;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('PERM_ASSET_WRITE') or hasRole('SUPER_ADMIN')")
    ResponseEntity<ApiResponse<AssetResponse>> create(@Valid @RequestBody AssetRequest request) {
        Asset saved = service.save(request.toEntity());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Asset created",
            AssetResponse.from(saved)));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('PERM_ASSET_READ') or hasRole('SUPER_ADMIN')")
    ApiResponse<?> list(@RequestParam(required = false) String q,
                        @RequestParam(required = false) AssetStatus status,
                        @RequestParam(defaultValue = "0") @Min(0) int page,
                        @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
                        @RequestParam(defaultValue = "createdAt") String sortBy,
                        @RequestParam(defaultValue = "DESC") Sort.Direction direction) {
        var result = service.search(q, status, PageRequest.of(page, size, Sort.by(direction, sortBy)))
            .map(AssetResponse::from);
        return ApiResponse.ok("Assets", result);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('PERM_ASSET_READ') or hasRole('SUPER_ADMIN')")
    ApiResponse<AssetResponse> get(@PathVariable long id) {
        return ApiResponse.ok("Asset", AssetResponse.from(repository.findById(id).orElseThrow()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('PERM_ASSET_WRITE') or hasRole('SUPER_ADMIN')")
    ApiResponse<AssetResponse> update(@PathVariable long id, @Valid @RequestBody AssetRequest request) {
        Asset asset = repository.findById(id).orElseThrow();
        request.apply(asset);
        return ApiResponse.ok("Asset updated", AssetResponse.from(service.save(asset)));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('PERM_ASSET_WRITE') or hasRole('SUPER_ADMIN')")
    ApiResponse<AssetResponse> status(@PathVariable long id, @RequestBody Map<String, AssetStatus> body) {
        AssetStatus next = body.get("status");
        if (next == null) throw new IllegalArgumentException("status is required");
        return ApiResponse.ok("Asset status updated", AssetResponse.from(service.transition(id, next)));
    }
}
