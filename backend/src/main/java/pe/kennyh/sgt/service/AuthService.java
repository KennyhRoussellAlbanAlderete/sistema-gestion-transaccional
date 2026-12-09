package pe.kennyh.sgt.service;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import pe.kennyh.sgt.domain.Usuario;
import pe.kennyh.sgt.dto.Dtos.LoginRequest;
import pe.kennyh.sgt.dto.Dtos.LoginResponse;
import pe.kennyh.sgt.repository.UsuarioRepository;
import pe.kennyh.sgt.security.JwtService;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UsuarioRepository usuarios;
    private final JwtService jwtService;

    public AuthService(AuthenticationManager authenticationManager, UsuarioRepository usuarios,
                       JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.usuarios = usuarios;
        this.jwtService = jwtService;
    }

    public LoginResponse login(LoginRequest req) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.username(), req.password()));
        Usuario u = usuarios.findByUsername(req.username()).orElseThrow();
        String token = jwtService.generar(u.getUsername(), u.getRol().name());
        return new LoginResponse(token, u.getUsername(), u.getNombreCompleto(), u.getRol(),
                jwtService.getExpiracionSegundos());
    }
}
