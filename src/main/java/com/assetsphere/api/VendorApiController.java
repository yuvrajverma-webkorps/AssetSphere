package com.assetsphere.api;

import com.assetsphere.admin.Vendor;
import com.assetsphere.admin.VendorRepository;
import com.assetsphere.api.dto.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/vendors")
@Validated
public class VendorApiController {

    private final VendorRepository vendors;

    public VendorApiController(VendorRepository vendors) {
        this.vendors = vendors;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','ASSET_MANAGER','FINANCE_ADMIN')")
    ApiResponse<?> list() {
        return ApiResponse.ok("Vendors", vendors.findAll());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','ASSET_MANAGER','FINANCE_ADMIN')")
    ApiResponse<?> get(@PathVariable long id) {
        return ApiResponse.ok("Vendor", vendors.findById(id).orElseThrow());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','FINANCE_ADMIN')")
    ResponseEntity<ApiResponse<Vendor>> create(@Valid @RequestBody VendorInput input) {
        Vendor vendor = new Vendor();
        apply(vendor, input);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Vendor created", vendors.save(vendor)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','FINANCE_ADMIN')")
    ApiResponse<?> update(@PathVariable long id, @Valid @RequestBody VendorInput input) {
        Vendor vendor = vendors.findById(id).orElseThrow();
        apply(vendor, input);
        return ApiResponse.ok("Vendor updated", vendors.save(vendor));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','FINANCE_ADMIN')")
    ApiResponse<?> status(@PathVariable long id, @RequestBody StatusInput input) {
        Vendor vendor = vendors.findById(id).orElseThrow();
        vendor.setActive(input.active());
        return ApiResponse.ok("Vendor status updated", vendors.save(vendor));
    }

    private void apply(Vendor vendor, VendorInput input) {
        vendor.setName(input.name().trim());
        vendor.setContactName(input.contactName());
        vendor.setEmail(input.email());
        vendor.setPhone(input.phone());
        vendor.setAddress(input.address());
    }

    public record VendorInput(@NotBlank String name, String contactName, @Email String email,
                              String phone, String address) {

    }

    public record StatusInput(boolean active) {

    }
}
