package pe.kennyh.sgt.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pe.kennyh.sgt.domain.Enums.Rol;
import pe.kennyh.sgt.domain.Usuario;
import pe.kennyh.sgt.repository.UsuarioRepository;

/**
 * Crea los usuarios iniciales si no existen. Las contraseñas se leen de variables de entorno
 * (nunca se versionan credenciales de producción) y se guardan con BCrypt.
 */
@Component
@Order(1)
public class UsuarioInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(UsuarioInitializer.class);

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final String adminPassword;
    private final String analistaPassword;

    public UsuarioInitializer(UsuarioRepository usuarios, PasswordEncoder encoder,
                              @Value("${app.seed.admin-password}") String adminPassword,
                              @Value("${app.seed.analista-password}") String analistaPassword) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.adminPassword = adminPassword;
        this.analistaPassword = analistaPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        crear("admin", adminPassword, "Administrador del Sistema", Rol.ADMIN);
        crear("analista", analistaPassword, "Analista de Operaciones", Rol.ANALISTA);
    }

    private void crear(String username, String password, String nombre, Rol rol) {
        if (!usuarios.existsByUsername(username)) {
            usuarios.save(new Usuario(username, encoder.encode(password), nombre, rol));
            log.info("Usuario inicial '{}' creado con rol {}", username, rol);
        }
    }
}
