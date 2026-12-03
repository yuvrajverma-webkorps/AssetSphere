package com.assetsphere.api;

import com.assetsphere.api.dto.ApiResponse;
import com.assetsphere.catalog.CatalogValue;
import com.assetsphere.catalog.CatalogValueRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class CatalogApiController {

    private final CatalogValueRepository values;

    public CatalogApiController(CatalogValueRepository values) {
        this.values = values;
    }

    @GetMapping("/{type:designations|locations|brands|asset-models}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','ASSET_MANAGER')")
    ApiResponse<?> list(@PathVariable String type) {
        return ApiResponse.ok("Catalog values", values.findByTypeAndActiveTrueOrderByName(key(type)));
    }

    @PostMapping("/{type:designations|locations|brands|asset-models}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN')")
    ApiResponse<?> create(@PathVariable String type, @RequestBody @Valid Input input) {
        return ApiResponse.ok("Catalog value created",
            values.save(new CatalogValue(key(type), input.name(), input.description())));
    }

    @PutMapping("/{type:designations|locations|brands|asset-models}/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN')")
    ApiResponse<?> update(@PathVariable String type, @PathVariable long id, @RequestBody @Valid Input input) {
        CatalogValue v = values.findById(id).orElseThrow();
        if (!v.getType().equals(key(type))) throw new IllegalArgumentException("Catalog type mismatch");
        v.setName(input.name());
        v.setDescription(input.description());
        return ApiResponse.ok("Catalog value updated", values.save(v));
    }

    @DeleteMapping("/{type:designations|locations|brands|asset-models}/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN')")
    ApiResponse<?> delete(@PathVariable String type, @PathVariable long id) {
        CatalogValue v = values.findById(id).orElseThrow();
        if (!v.getType().equals(key(type))) throw new IllegalArgumentException("Catalog type mismatch");
        v.setActive(false);
        values.save(v);
        return ApiResponse.ok("Catalog value deactivated", null);
    }

    private String key(String type) {
        return switch (type) {
            case "asset-models" -> "ASSET_MODEL";
            case "designations" -> "DESIGNATION";
            case "locations" -> "LOCATION";
            case "brands" -> "BRAND";
            default -> throw new IllegalArgumentException("Unknown catalog type");
        };
    }

    public record Input(@NotBlank String name, String description) {

    }
}
