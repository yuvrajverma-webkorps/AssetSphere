package com.assetsphere.api;

import com.assetsphere.admin.Employee;
import com.assetsphere.admin.EmployeeRepository;
import com.assetsphere.api.dto.ApiResponse;
import com.assetsphere.asset.*;
import com.assetsphere.audit.AuditLogRepository;
import com.assetsphere.disposal.AssetDisposal;
import com.assetsphere.disposal.DisposalRepository;
import com.assetsphere.disposal.DisposalService;
import com.assetsphere.financial.DepreciationService;
import com.assetsphere.license.*;
import com.assetsphere.maintenance.MaintenanceRecord;
import com.assetsphere.maintenance.MaintenanceRepository;
import com.assetsphere.maintenance.MaintenanceService;
import com.assetsphere.notifications.NotificationRepository;
import com.assetsphere.notifications.NotificationService;
import com.assetsphere.procurement.ProcurementService;
import com.assetsphere.procurement.PurchaseRequest;
import com.assetsphere.procurement.PurchaseRequestRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@Validated
public class OperationsApiController {

    private final LifecycleService lifecycle;

    private final AllocationRepository allocations;

    private final AssetRepository assets;

    private final MaintenanceRepository maintenance;

    private final MaintenanceService maintenanceService;

    private final LicenseRepository licenses;

    private final LicenseAllocationRepository licenseAllocations;

    private final LicenseService licenseService;

    private final PurchaseRequestRepository purchases;

    private final ProcurementService procurement;

    private final DisposalRepository disposals;

    private final DisposalService disposalService;

    private final NotificationService notifications;

    private final NotificationRepository notificationRepository;

    private final AuditLogRepository audit;

    private final AssetService assetService;

    private final DepreciationService depreciation;

    private final EmployeeRepository employees;

    public OperationsApiController(LifecycleService lifecycle,
                                   AllocationRepository allocations,
                                   AssetRepository assets,
                                   MaintenanceRepository maintenance,
                                   MaintenanceService maintenanceService,
                                   LicenseRepository licenses,
                                   LicenseAllocationRepository licenseAllocations,
                                   LicenseService licenseService,
                                   PurchaseRequestRepository purchases,
                                   ProcurementService procurement,
                                   DisposalRepository disposals,
                                   DisposalService disposalService,
                                   NotificationService notifications,
                                   NotificationRepository notificationRepository,
                                   AuditLogRepository audit,
                                   AssetService assetService,
                                   DepreciationService depreciation,
                                   EmployeeRepository employees) {
        this.lifecycle = lifecycle;
        this.allocations = allocations;
        this.assets = assets;
        this.maintenance = maintenance;
        this.maintenanceService = maintenanceService;
        this.licenses = licenses;
        this.licenseAllocations = licenseAllocations;
        this.licenseService = licenseService;
        this.purchases = purchases;
        this.procurement = procurement;
        this.disposals = disposals;
        this.disposalService = disposalService;
        this.notifications = notifications;
        this.notificationRepository = notificationRepository;
        this.audit = audit;
        this.assetService = assetService;
        this.depreciation = depreciation;
        this.employees = employees;
    }

    @PostMapping("/allocations")
    @PreAuthorize("hasAuthority('PERM_ALLOCATION_WRITE') or hasRole('SUPER_ADMIN')")
    ApiResponse<?> allocate(@Valid @RequestBody AllocationInput x) {
        Allocation a = new Allocation();
        a.setAssetId(x.assetId());
        a.setEmployeeId(x.employeeId());
        a.setExpectedReturnDate(x.expectedReturnDate());
        a.setRemarks(x.remarks());
        return ApiResponse.ok("Asset allocated", lifecycle.allocate(a));
    }

    @GetMapping("/allocations")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','ASSET_MANAGER')")
    ApiResponse<?> allocations() {
        return ApiResponse.ok("Allocations", allocations.findAllByOrderByAllocationDateDesc());
    }

    @GetMapping("/allocations/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','ASSET_MANAGER')")
    ApiResponse<?> allocation(@PathVariable long id) {
        return ApiResponse.ok("Allocation", allocations.findById(id).orElseThrow());
    }

    @GetMapping("/allocations/employee/{employeeId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','ASSET_MANAGER','IT_SUPPORT')")
    ApiResponse<?> employeeAllocations(@PathVariable String employeeId) {
        return ApiResponse.ok("Employee allocations",
            allocations.findByEmployeeIdOrderByAllocationDateDesc(employeeId));
    }

    @PostMapping("/returns")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','ASSET_MANAGER')")
    ApiResponse<?> returnAsset(@Valid @RequestBody ReturnInput x) {
        return ApiResponse.ok("Asset returned", lifecycle.returnAsset(x.allocationId(), x.condition(), x.remarks()));
    }

    @GetMapping("/returns")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','ASSET_MANAGER')")
    ApiResponse<?> returns() {
        return ApiResponse.ok("Returns",
            allocations.findAllByOrderByAllocationDateDesc().stream().filter(a -> !a.isActive()).toList());
    }

    @PostMapping("/maintenance")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN') or hasAuthority('PERM_MAINTENANCE_WRITE')")
    ApiResponse<?> schedule(@Valid @RequestBody MaintenanceInput x) {
        MaintenanceRecord r = new MaintenanceRecord();
        r.setAssetId(x.assetId());
        r.setMaintenanceType(x.maintenanceType());
        r.setScheduledDate(x.scheduledDate());
        r.setServiceProvider(x.serviceProvider());
        r.setCost(x.cost());
        r.setDescription(x.description());
        return ApiResponse.ok("Maintenance scheduled", maintenanceService.schedule(r));
    }

    @GetMapping("/maintenance")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN') or hasAuthority('PERM_MAINTENANCE_WRITE')")
    ApiResponse<?> maintenance() {
        return ApiResponse.ok("Maintenance records", maintenance.findAll());
    }

    @GetMapping("/maintenance/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN') or hasAuthority('PERM_MAINTENANCE_WRITE')")
    ApiResponse<?> maintenance(@PathVariable long id) {
        return ApiResponse.ok("Maintenance record", maintenance.findById(id).orElseThrow());
    }

    @PostMapping("/maintenance/{id}/cancel")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN') or hasAuthority('PERM_MAINTENANCE_WRITE')")
    ApiResponse<?> cancelMaintenance(@PathVariable @Min(1) long id) {
        return ApiResponse.ok("Maintenance cancelled", maintenanceService.cancel(id));
    }

    @PostMapping("/maintenance/{id}/complete")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN') or hasAuthority('PERM_MAINTENANCE_WRITE')")
    ApiResponse<?> complete(@PathVariable long id) {
        return ApiResponse.ok("Maintenance completed", maintenanceService.complete(id));
    }

    @GetMapping("/licenses")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN') or hasAuthority('PERM_LICENSE_ADMIN')")
    ApiResponse<?> licenses() {
        return ApiResponse.ok("Licenses", licenses.findAll());
    }

    @GetMapping("/licenses/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN') or hasAuthority('PERM_LICENSE_ADMIN')")
    ApiResponse<?> license(@PathVariable @Min(1) long id) {
        return ApiResponse.ok("License", licenses.findById(id).orElseThrow());
    }

    @PostMapping("/licenses")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN') or hasAuthority('PERM_LICENSE_ADMIN')")
    ApiResponse<?> createLicense(@Valid @RequestBody LicenseInput x) {
        SoftwareLicense l = new SoftwareLicense();
        l.setSoftwareName(x.softwareName());
        l.setVendor(x.vendor());
        l.setLicenseKeyRef(x.licenseKeyRef());
        l.setTotalSeats(x.totalSeats());
        l.setExpiryDate(x.expiryDate());
        return ApiResponse.ok("License created", licenseService.save(l));
    }

    @PutMapping("/licenses/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN') or hasAuthority('PERM_LICENSE_ADMIN')")
    ApiResponse<?> updateLicense(@PathVariable @Min(1) long id, @Valid @RequestBody LicenseInput x) {
        SoftwareLicense l = licenses.findById(id).orElseThrow();
        l.setSoftwareName(x.softwareName());
        l.setVendor(x.vendor());
        l.setLicenseKeyRef(x.licenseKeyRef());
        l.setTotalSeats(x.totalSeats());
        l.setExpiryDate(x.expiryDate());
        return ApiResponse.ok("License updated", licenseService.save(l));
    }

    @PostMapping("/licenses/assignments")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN') or hasAuthority('PERM_LICENSE_ADMIN')")
    ApiResponse<?> assign(@RequestBody @Valid LicenseAssignmentInput input) {
        Employee employee = employees.findByEmployeeNumber(input.employeeId()).filter(Employee::isActive).orElseThrow(() -> new IllegalArgumentException(
            "Employee ID is unknown or inactive"));
        LicenseAllocation assignment = new LicenseAllocation();
        assignment.setLicenseId(input.licenseId());
        assignment.setEmployeeId(employee.getEmployeeNumber());
        assignment.setEmployeeName(employee.getFullName());
        return ApiResponse.ok("License seat assigned", licenseService.assign(assignment));
    }

    @PostMapping("/licenses/assignments/{id}/release")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN') or hasAuthority('PERM_LICENSE_ADMIN')")
    ApiResponse<?> release(@PathVariable long id) {
        return ApiResponse.ok("License seat released", licenseService.release(id));
    }

    @PostMapping("/purchase-requests")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','EMPLOYEE','FINANCE_ADMIN') or hasAuthority('PERM_PROCUREMENT_REQUEST')")
    ApiResponse<?> request(@RequestBody @Valid PurchaseRequest p, Authentication auth) {
        p.setRequestedBy(auth.getName());
        return ApiResponse.ok("Purchase request submitted", procurement.submit(p));
    }

    @GetMapping("/purchase-requests/mine")
    @PreAuthorize("isAuthenticated()")
    ApiResponse<?> myRequests(Authentication auth) {
        return ApiResponse.ok("My purchase requests", purchases.findByRequestedByOrderByCreatedAtDesc(auth.getName()));
    }

    @GetMapping("/purchase-requests")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','FINANCE_ADMIN') or hasAuthority('PERM_FINANCE_APPROVE')")
    ApiResponse<?> requests() {
        return ApiResponse.ok("Purchase requests", purchases.findAll());
    }

    @PostMapping("/purchase-requests/{id}/decision")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FINANCE_ADMIN') or hasAuthority('PERM_FINANCE_APPROVE')")
    ApiResponse<?> decide(@PathVariable long id, @RequestBody @Valid Decision d, Authentication auth) {
        return ApiResponse.ok("Purchase request reviewed", procurement.decide(id, d.approve(), auth.getName()));
    }

    @PostMapping("/purchase-requests/{id}/receive")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','ASSET_MANAGER') or hasAuthority('PERM_ASSET_WRITE')")
    ApiResponse<?> receive(@PathVariable long id, @RequestBody @Valid Receive r) {
        return ApiResponse.ok("Purchase received",
            Map.of("assetsCreated", procurement.receive(id, r.category(), r.location())));
    }

    @GetMapping("/disposals")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','ASSET_MANAGER','FINANCE_ADMIN')")
    ApiResponse<?> disposalQueue() {
        return ApiResponse.ok("Disposals", disposals.findAll());
    }

    @PostMapping("/disposals")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','ASSET_MANAGER')")
    ApiResponse<?> disposal(@RequestBody @Valid AssetDisposal d) {
        return ApiResponse.ok("Disposal requested", disposalService.request(d));
    }

    @PostMapping("/disposals/{id}/decision")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FINANCE_ADMIN') or hasAuthority('PERM_FINANCE_APPROVE')")
    ApiResponse<?> disposalDecision(@PathVariable long id, @RequestBody @Valid Decision d, Authentication a) {
        return ApiResponse.ok("Disposal reviewed", disposalService.decide(id, d.approve(), a.getName()));
    }

    @PutMapping("/assets/{id}/depreciation")
    @PreAuthorize("hasAuthority('PERM_DEPRECIATION_ADMIN') or hasRole('SUPER_ADMIN')")
    ApiResponse<?> configureDepreciation(@PathVariable long id, @RequestBody @Valid DepreciationInput d) {
        Asset a = assetService.configureDepreciation(id, d.usefulLifeYears(), d.residualValue());
        return ApiResponse.ok("Depreciation settings updated",
            Map.of("assetId",
                a.getId(),
                "bookValue",
                depreciation.bookValue(a.getPurchasePrice(),
                    a.getResidualValue(),
                    a.getUsefulLifeYears(),
                    a.getPurchaseDate() == null ? LocalDate.now() : a.getPurchaseDate(),
                    LocalDate.now())));
    }

    @GetMapping("/dashboard/summary")
    @PreAuthorize("hasAuthority('PERM_REPORT_READ') or hasRole('SUPER_ADMIN')")
    ApiResponse<?> dashboard() {
        return ApiResponse.ok("Dashboard summary", assetService.summary());
    }

    @GetMapping("/notifications")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','IT_SUPPORT','FINANCE_ADMIN')")
    ApiResponse<?> notificationList() {
        return ApiResponse.ok("Notifications", notifications.all());
    }

    @PostMapping("/notifications/{id}/read")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','IT_SUPPORT','FINANCE_ADMIN')")
    ApiResponse<?> markRead(@PathVariable long id) {
        notifications.markRead(id);
        return ApiResponse.ok("Notification marked read", null);
    }

    @GetMapping("/audit-logs")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('PERM_AUDIT_READ')")
    ApiResponse<?> auditLogs() {
        return ApiResponse.ok("Audit logs", audit.findAll());
    }

    public record AllocationInput(@NotNull Long assetId, @NotBlank String employeeId, LocalDate expectedReturnDate,
                                  String remarks) {

    }

    public record ReturnInput(@NotNull Long allocationId, @NotBlank String condition, String remarks) {

    }

    public record MaintenanceInput(@NotNull Long assetId, @NotBlank String maintenanceType,
                                   @NotNull LocalDate scheduledDate, String serviceProvider,
                                   @jakarta.validation.constraints.DecimalMin("0.0") BigDecimal cost,
                                   String description) {

    }

    public record LicenseInput(@NotBlank String softwareName, @NotBlank String vendor, String licenseKeyRef,
                               @Min(1) int totalSeats, LocalDate expiryDate) {

    }

    public record LicenseAssignmentInput(@NotNull Long licenseId, @NotBlank String employeeId) {

    }

    public record Decision(boolean approve) {

    }

    public record Receive(@NotBlank String category, @NotBlank String location) {

    }

    public record DepreciationInput(@Min(1) int usefulLifeYears, @NotNull BigDecimal residualValue) {

    }
}
