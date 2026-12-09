package pe.kennyh.sgt.web;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import pe.kennyh.sgt.dto.Dtos.LoginRequest;
import pe.kennyh.sgt.dto.Dtos.LoginResponse;
import pe.kennyh.sgt.service.AuthService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req);
    }
}
