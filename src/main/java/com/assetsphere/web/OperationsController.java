package com.assetsphere.web;

import com.assetsphere.asset.Asset;
import com.assetsphere.asset.AssetRepository;
import com.assetsphere.asset.AssetService;
import com.assetsphere.asset.AssetStatus;
import com.assetsphere.audit.AuditLogRepository;
import com.assetsphere.disposal.AssetDisposal;
import com.assetsphere.disposal.DisposalRepository;
import com.assetsphere.disposal.DisposalService;
import com.assetsphere.financial.DepreciationService;
import com.assetsphere.license.*;
import com.assetsphere.maintenance.MaintenanceRecord;
import com.assetsphere.maintenance.MaintenanceRepository;
import com.assetsphere.maintenance.MaintenanceService;
import com.assetsphere.notifications.NotificationService;
import com.assetsphere.procurement.ProcurementService;
import com.assetsphere.procurement.PurchaseOrderRepository;
import com.assetsphere.procurement.PurchaseRequest;
import com.assetsphere.procurement.PurchaseRequestRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
public class OperationsController {

    private final MaintenanceRepository maintenance;

    private final MaintenanceService maintenanceService;

    private final LicenseRepository licenses;

    private final LicenseAllocationRepository licenseAssignments;

    private final LicenseService licenseService;

    private final PurchaseRequestRepository purchases;

    private final PurchaseOrderRepository orders;

    private final ProcurementService procurement;

    private final DisposalRepository disposals;

    private final DisposalService disposalService;

    private final NotificationService notifications;

    private final AuditLogRepository audit;

    private final AssetRepository assets;

    private final DepreciationService depreciation;

    private final AssetService assetService;

    public OperationsController(MaintenanceRepository m,
                                MaintenanceService ms,
                                LicenseRepository l,
                                LicenseAllocationRepository la,
                                LicenseService ls,
                                PurchaseRequestRepository p,
                                PurchaseOrderRepository po,
                                ProcurementService ps,
                                DisposalRepository d,
                                DisposalService ds,
                                NotificationService n,
                                AuditLogRepository a,
                                AssetRepository ar,
                                DepreciationService dep,
                                AssetService assetService) {
        maintenance = m;
        maintenanceService = ms;
        licenses = l;
        licenseAssignments = la;
        licenseService = ls;
        purchases = p;
        orders = po;
        procurement = ps;
        disposals = d;
        disposalService = ds;
        notifications = n;
        audit = a;
        assets = ar;
        depreciation = dep;
        this.assetService = assetService;
    }

    @GetMapping("/maintenance")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN') or hasAuthority('PERM_MAINTENANCE_WRITE')")
    String maintenance(Model m) {
        m.addAttribute("records", maintenance.findAll());
        m.addAttribute("record", new MaintenanceRecord());
        m.addAttribute("assets", assets.findAll());
        return "maintenance";
    }

    @PostMapping("/maintenance")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN') or hasAuthority('PERM_MAINTENANCE_WRITE')")
    String schedule(@ModelAttribute MaintenanceRecord r, RedirectAttributes ra) {
        try {
            maintenanceService.schedule(r);
            ra.addFlashAttribute("message", "Maintenance scheduled");
        } catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/maintenance";
    }

    @PostMapping("/maintenance/{id}/complete")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN') or hasAuthority('PERM_MAINTENANCE_WRITE')")
    String completeMaintenance(@PathVariable long id) {
        maintenanceService.complete(id);
        return "redirect:/maintenance";
    }

    @GetMapping("/licenses")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN') or hasAuthority('PERM_LICENSE_ADMIN')")
    String licensePage(Model m) {
        m.addAttribute("licenses", licenses.findAll());
        m.addAttribute("assignments", licenseAssignments.findAllByOrderByAssignedOnDesc());
        m.addAttribute("license", new SoftwareLicense());
        m.addAttribute("assignment", new LicenseAllocation());
        return "licenses";
    }

    @PostMapping("/licenses")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN') or hasAuthority('PERM_LICENSE_ADMIN')")
    String saveLicense(@ModelAttribute @jakarta.validation.Valid SoftwareLicense l,
                       org.springframework.validation.BindingResult errors,
                       RedirectAttributes ra) {
        if (errors.hasErrors()) {
            ra.addFlashAttribute("error", "Enter a software name and at least one seat.");
            return "redirect:/licenses";
        }
        try {
            licenseService.save(l);
            ra.addFlashAttribute("message", "License saved");
        } catch (RuntimeException ex) {
            ra.addFlashAttribute("error", friendly(ex));
        }
        return "redirect:/licenses";
    }

    @PostMapping("/licenses/assign")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN') or hasAuthority('PERM_LICENSE_ADMIN')")
    String assignLicense(@ModelAttribute @jakarta.validation.Valid LicenseAllocation a,
                         org.springframework.validation.BindingResult errors,
                         RedirectAttributes ra) {
        if (errors.hasErrors()) {
            ra.addFlashAttribute("error", "Enter a license, employee name, and employee ID.");
            return "redirect:/licenses";
        }
        try {
            licenseService.assign(a);
            ra.addFlashAttribute("message", "Seat assigned");
        } catch (RuntimeException ex) {
            ra.addFlashAttribute("error", friendly(ex));
        }
        return "redirect:/licenses";
    }

    @PostMapping("/licenses/assignments/{id}/release")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN') or hasAuthority('PERM_LICENSE_ADMIN')")
    String releaseLicense(@PathVariable long id, RedirectAttributes ra) {
        try {
            licenseService.release(id);
            ra.addFlashAttribute("message", "License seat released");
        } catch (RuntimeException ex) {
            ra.addFlashAttribute("error", friendly(ex));
        }
        return "redirect:/licenses";
    }

    @GetMapping("/procurement")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','EMPLOYEE','FINANCE_ADMIN') or hasAuthority('PERM_PROCUREMENT_REQUEST') or hasAuthority('PERM_FINANCE_APPROVE')")
    String procurement(Authentication auth, Model m) {
        boolean employee = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_EMPLOYEE")) && !auth.getAuthorities().stream().anyMatch(
            a -> a.getAuthority().equals("ROLE_SUPER_ADMIN"));
        m.addAttribute("requests",
            employee ? purchases.findByRequestedByOrderByCreatedAtDesc(auth.getName()) : purchases.findAll());
        m.addAttribute("canApprove",
            auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN") || a.getAuthority().equals(
                "ROLE_FINANCE_ADMIN") || a.getAuthority().equals("PERM_FINANCE_APPROVE")));
        m.addAttribute("canReceive",
            auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN") || a.getAuthority().equals(
                "PERM_ASSET_WRITE")));
        m.addAttribute("orders", orders.findAll());
        m.addAttribute("request", new PurchaseRequest());
        return "procurement";
    }

    @GetMapping("/purchase-orders")
    @PreAuthorize("hasAuthority('PERM_FINANCE_APPROVE') or hasAnyRole('SUPER_ADMIN','IT_ADMIN','ASSET_MANAGER') or hasAuthority('PERM_ASSET_WRITE')")
    String purchaseOrders(Model m) {
        m.addAttribute("orders", orders.findAll());
        return "purchase-orders";
    }

    @PostMapping("/procurement")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','EMPLOYEE','FINANCE_ADMIN') or hasAuthority('PERM_PROCUREMENT_REQUEST') or hasAuthority('PERM_FINANCE_APPROVE')")
    String request(@ModelAttribute @jakarta.validation.Valid PurchaseRequest p,
                   org.springframework.validation.BindingResult errors,
                   RedirectAttributes ra) {
        if (errors.hasErrors()) {
            ra.addFlashAttribute("error", "Enter a description and a quantity greater than zero.");
            return "redirect:/procurement";
        }
        try {
            p.setRequestedBy(SecurityContextHolder.getContext().getAuthentication().getName());
            procurement.submit(p);
            ra.addFlashAttribute("message", "Purchase request submitted");
        } catch (RuntimeException ex) {
            ra.addFlashAttribute("error", friendly(ex));
        }
        return "redirect:/procurement";
    }

    @PostMapping("/procurement/{id}/decision")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FINANCE_ADMIN') or hasAuthority('PERM_FINANCE_APPROVE')")
    String decision(@PathVariable long id, @RequestParam boolean approve, RedirectAttributes ra) {
        try {
            procurement.decide(id, approve, SecurityContextHolder.getContext().getAuthentication().getName());
            ra.addFlashAttribute("message", approve ? "Request approved" : "Request rejected");
        } catch (RuntimeException ex) {
            ra.addFlashAttribute("error", friendly(ex));
        }
        return "redirect:/procurement";
    }

    @PostMapping("/procurement/{id}/receive")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','ASSET_MANAGER') or hasAuthority('PERM_ASSET_WRITE')")
    String receive(@PathVariable long id,
                   @RequestParam String category,
                   @RequestParam String location,
                   RedirectAttributes ra) {
        try {
            int count = procurement.receive(id, category, location);
            ra.addFlashAttribute("message", count + " assets created");
        } catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/procurement";
    }

    @GetMapping("/disposals")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','ASSET_MANAGER','FINANCE_ADMIN')")
    String disposalPage(Authentication auth, Model m) {
        m.addAttribute("disposals", disposals.findAll());
        m.addAttribute("disposal", new AssetDisposal());
        m.addAttribute("retired", assets.search(null, AssetStatus.RETIRED, PageRequest.of(0, 200)).getContent());
        var authorities = auth.getAuthorities().stream().map(org.springframework.security.core.GrantedAuthority::getAuthority).collect(
            java.util.stream.Collectors.toSet());
        m.addAttribute("canRequestDisposal",
            authorities.stream().anyMatch(a -> java.util.Set.of("ROLE_SUPER_ADMIN",
                "ROLE_IT_ADMIN",
                "ROLE_ASSET_MANAGER").contains(a)));
        m.addAttribute("canDecideDisposal",
            authorities.stream().anyMatch(a -> java.util.Set.of("ROLE_SUPER_ADMIN",
                "ROLE_FINANCE_ADMIN",
                "PERM_FINANCE_APPROVE").contains(a)));
        return "disposals";
    }

    @PostMapping("/disposals")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','ASSET_MANAGER')")
    String requestDisposal(@ModelAttribute AssetDisposal d, RedirectAttributes ra) {
        try {
            disposalService.request(d);
            ra.addFlashAttribute("message", "Disposal submitted for approval");
        } catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/disposals";
    }

    @PostMapping("/disposals/{id}/decision")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FINANCE_ADMIN') or hasAuthority('PERM_FINANCE_APPROVE')")
    String disposalDecision(@PathVariable long id, @RequestParam boolean approve) {
        disposalService.decide(id, approve, SecurityContextHolder.getContext().getAuthentication().getName());
        return "redirect:/disposals";
    }

    @GetMapping("/notifications")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','FINANCE_ADMIN','IT_SUPPORT')")
    String notifications(Model m) {
        m.addAttribute("notifications", notifications.all());
        m.addAttribute("logs",
            audit.findAll(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC,
                "createdAt")));
        return "notifications";
    }

    @PostMapping("/notifications/{id}/read")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','IT_ADMIN','FINANCE_ADMIN','IT_SUPPORT')")
    String markRead(@PathVariable long id) {
        notifications.markRead(id);
        return "redirect:/notifications";
    }

    @GetMapping("/depreciation")
    @PreAuthorize("hasAuthority('PERM_DEPRECIATION_ADMIN') or hasRole('SUPER_ADMIN')")
    String depreciation(Model m) {
        var values = assets.findAll().stream().map(a -> new Valuation(a,
            depreciation.bookValue(a.getPurchasePrice(),
                a.getResidualValue(),
                a.getUsefulLifeYears(),
                a.getPurchaseDate() == null ? LocalDate.now() : a.getPurchaseDate(),
                LocalDate.now()))).toList();
        m.addAttribute("values", values);
        m.addAttribute("assets", assets.findAll());
        return "depreciation";
    }

    @PostMapping("/assets/{id}/depreciation")
    @PreAuthorize("hasAuthority('PERM_DEPRECIATION_ADMIN') or hasRole('SUPER_ADMIN')")
    String saveDepreciation(@PathVariable long id,
                            @RequestParam int usefulLifeYears,
                            @RequestParam java.math.BigDecimal residualValue) {
        assetService.configureDepreciation(id, usefulLifeYears, residualValue);
        return "redirect:/depreciation";
    }

    private String friendly(RuntimeException ex) {
        return ex.getMessage() == null || ex.getMessage().isBlank() ? "The request could not be completed. Check the details and try again." : ex.getMessage();
    }

    public record Valuation(Asset asset, java.math.BigDecimal bookValue) {

    }
}
