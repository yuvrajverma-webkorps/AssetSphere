package com.assetsphere.web;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class WorkspaceController {

    @GetMapping("/workspace")
    @PreAuthorize("isAuthenticated()")
    public String workspace() {
        return "workspace";
    }
}
