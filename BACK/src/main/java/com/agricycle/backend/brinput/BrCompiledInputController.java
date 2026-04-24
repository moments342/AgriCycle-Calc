package com.agricycle.backend.brinput;

import com.agricycle.backend.auth.AuthenticatedUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/br-compiled-inputs")
@Tag(name = "BR Compiled Inputs")
public class BrCompiledInputController {

    private final BrCompiledInputService brCompiledInputService;

    public BrCompiledInputController(BrCompiledInputService brCompiledInputService) {
        this.brCompiledInputService = brCompiledInputService;
    }

    @GetMapping("/{recordId}")
    public BrCompiledInput getByRecord(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @PathVariable UUID recordId
    ) {
        return brCompiledInputService.getByOperationalRecord(authenticatedUser.id(), recordId);
    }
}
