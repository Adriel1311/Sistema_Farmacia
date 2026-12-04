package com.medicalstore.pos.config;

import com.medicalstore.pos.entity.Rol;
import com.medicalstore.pos.entity.Usuario;
import com.medicalstore.pos.repository.RolRepository;
import com.medicalstore.pos.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Crea los roles del diccionario de datos y un usuario de arranque por rol.
 * En un despliegue real las claves se cambian desde M09 Usuarios.
 */
@Configuration
public class DataInitializer {
    
    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Value("${farmamed.bootstrap.demo-users-enabled:false}")
    private boolean demoUsersEnabled;

    @Value("${farmamed.bootstrap.demo-password:}")
    private String demoPassword;

    @Value("${farmamed.bootstrap.admin.username:}")
    private String bootstrapAdminUsername;

    @Value("${farmamed.bootstrap.admin.password:}")
    private String bootstrapAdminPassword;

    @Value("${farmamed.bootstrap.admin.nombres:Administrador}")
    private String bootstrapAdminNombres;

    @Value("${farmamed.bootstrap.admin.apellidos:FarmaMed}")
    private String bootstrapAdminApellidos;

    @Value("${farmamed.bootstrap.admin.correo:}")
    private String bootstrapAdminCorreo;
    
    @Bean
    public CommandLineRunner initData(RolRepository rolRepository,
                                      UsuarioRepository usuarioRepository,
                                      PasswordEncoder passwordEncoder,
                                      Environment environment) {
        return args -> {
            Rol jefe = crearRol(rolRepository, "JEFE_FARMACIA",
                    "Responsable de la farmacia. Aprueba pedidos, configura plazos y unica que autoriza excepcion FEFO.");
            Rol tecnico = crearRol(rolRepository, "TECNICO_FARMACIA",
                    "Registra inventario y atiende en caja. Los avisos solo los consulta.");
            Rol logistica = crearRol(rolRepository, "LOGISTICA",
                    "Maneja proveedores y pedidos, y atiende los avisos de stock. No dispensa.");
            Rol adminTi = crearRol(rolRepository, "ADMIN_TI",
                    "Crea usuarios y gestiona respaldos. No vende en caja ni toca inventario.");

            if (environment.acceptsProfiles(Profiles.of("prod", "production"))) {
                crearAdministradorInicial(usuarioRepository, passwordEncoder, adminTi);
                return;
            }

            if (!demoUsersEnabled) {
                return;
            }
            if (demoPassword == null || demoPassword.isBlank()) {
                throw new IllegalStateException(
                        "FARMAMED_BOOTSTRAP_DEMO_PASSWORD is required when demo user seeding is enabled");
            }

            String clave = passwordEncoder.encode(demoPassword);
            crearUsuario(usuarioRepository, "jefe", "Elena", "Quispe Rojas", "jefe@farmamed.pe", jefe, clave);
            crearUsuario(usuarioRepository, "tecnico", "Luis", "Ramirez Vega", "tecnico@farmamed.pe", tecnico, clave);
            crearUsuario(usuarioRepository, "logistica", "Maria", "Chavez Soto", "logistica@farmamed.pe", logistica, clave);
            crearUsuario(usuarioRepository, "admin", "Carlos", "Torres Diaz", "admin@farmamed.pe", adminTi, clave);
            
            log.info("FarmaMed: roles y usuarios de arranque verificados");
        };
    }

    private void crearAdministradorInicial(UsuarioRepository usuarioRepository,
                                           PasswordEncoder passwordEncoder,
                                           Rol adminTi) {
        if (bootstrapAdminUsername.isBlank()) {
            if (usuarioRepository.countByRolNombreAndActivoTrue("ADMIN_TI") > 0) {
                return;
            }
            throw new IllegalStateException(
                    "Configure FARMAMED_BOOTSTRAP_ADMIN_USERNAME, "
                            + "FARMAMED_BOOTSTRAP_ADMIN_PASSWORD and FARMAMED_BOOTSTRAP_ADMIN_EMAIL "
                            + "to create the first production administrator");
        }

        Usuario existente = usuarioRepository.findByUsuario(bootstrapAdminUsername).orElse(null);
        if (existente != null
                && "ADMIN_TI".equals(existente.getNombreRol())
                && Boolean.TRUE.equals(existente.getActivo())) {
            return;
        }
        if (existente != null) {
            throw new IllegalStateException(
                    "The configured bootstrap administrator already exists but is not an active ADMIN_TI");
        }
        if (bootstrapAdminPassword.isBlank() || bootstrapAdminCorreo.isBlank()) {
            throw new IllegalStateException(
                    "Configure FARMAMED_BOOTSTRAP_ADMIN_PASSWORD and FARMAMED_BOOTSTRAP_ADMIN_EMAIL "
                            + "to create the production administrator");
        }

        usuarioRepository.save(Usuario.builder()
                .usuario(bootstrapAdminUsername)
                .nombres(bootstrapAdminNombres)
                .apellidos(bootstrapAdminApellidos)
                .correo(bootstrapAdminCorreo)
                .passwordHash(passwordEncoder.encode(bootstrapAdminPassword))
                .rol(adminTi)
                .activo(true)
                .build());
        log.info("FarmaMed: initial production administrator created");
    }
    
    private Rol crearRol(RolRepository rolRepository, String nombre, String descripcion) {
        Rol rolExistente = rolRepository.findByNombre(nombre).orElse(null);
        if (rolExistente != null) {
            return rolExistente;
        }
        return rolRepository.save(Rol.builder()
                .nombre(nombre)
                .descripcion(descripcion)
                .activo(true)
                .build());
    }
    
    private void crearUsuario(UsuarioRepository usuarioRepository,
                              String usuario, String nombres, String apellidos,
                              String correo, Rol rol, String claveHash) {
        if (usuarioRepository.findByUsuario(usuario).isPresent()) {
            return;
        }
        usuarioRepository.save(Usuario.builder()
                .usuario(usuario)
                .nombres(nombres)
                .apellidos(apellidos)
                .correo(correo)
                .passwordHash(claveHash)
                .rol(rol)
                .activo(true)
                .build());
    }
}
