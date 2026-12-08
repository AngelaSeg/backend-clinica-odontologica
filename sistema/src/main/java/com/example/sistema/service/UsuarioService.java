package com.example.sistema.service;

import com.example.sistema.dto.UsuarioDTO;
import com.example.sistema.entity.Empleado;
import com.example.sistema.entity.Rol;
import com.example.sistema.entity.Usuario;
import com.example.sistema.repository.EmpleadoRepository;
import com.example.sistema.repository.RolRepository;
import com.example.sistema.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class UsuarioService {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private RolRepository rolRepository;

    @Autowired
    private EmpleadoRepository empleadoRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // CREAR un nuevo usuario (SOLO ADMIN puede hacerlo)
    public UsuarioDTO crearUsuario(UsuarioDTO dto) {

        // 1. OBTENER QUIÉN ESTÁ HACIENDO LA PETICIÓN (el dueño del token JWT)
        String usernameActual = SecurityContextHolder.getContext().getAuthentication().getName();

        Usuario usuarioActual = usuarioRepository.findByNombreUsuario(usernameActual)
                .orElseThrow(() -> new RuntimeException("Usuario actual no encontrado"));

        // 2. VALIDAR QUE SOLO UN ADMIN PUEDA CREAR USUARIOS
        if (!usuarioActual.getRol().getNombre().equals("ADMIN")) {
            throw new RuntimeException("Acceso denegado: Solo los administradores pueden crear usuarios.");
        }

        // 3. Buscar el rol y el empleado (si no existen, tira error)
        Rol rol = rolRepository.findById(dto.getRolId())
                .orElseThrow(() -> new RuntimeException("Rol no encontrado"));

        Empleado empleado = empleadoRepository.findById(dto.getEmpleadoId())
                .orElseThrow(() -> new RuntimeException("Empleado no encontrado"));

        // 4. Verificar que el nombre de usuario no exista ya
        if (usuarioRepository.findByNombreUsuario(dto.getNombreUsuario()).isPresent()) {
            throw new RuntimeException("El nombre de usuario ya está en uso");
        }

        // 5. Armar el objeto Usuario
        Usuario usuario = new Usuario();
        usuario.setNombreUsuario(dto.getNombreUsuario());
        usuario.setPasswordHash(passwordEncoder.encode(dto.getPassword())); // Encriptamos la contraseña
        usuario.setEstado(true); // Por defecto, activo
        usuario.setRol(rol);
        usuario.setEmpleado(empleado);

        // 6. Guardar
        Usuario guardado = usuarioRepository.save(usuario);

        // 7. Convertir a DTO para devolver (sin password)
        return convertirADTO(guardado);
    }

    // LISTAR todos los usuarios
    public List<UsuarioDTO> listarUsuarios() {
        return usuarioRepository.findAll().stream()
                .map(this::convertirADTO)
                .collect(Collectors.toList());
    }

    // BUSCAR por ID
    public UsuarioDTO buscarPorId(Long id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
        return convertirADTO(usuario);
    }

    // DESACTIVAR (no borramos, solo cambiamos estado)
    public UsuarioDTO desactivarUsuario(Long id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
        usuario.setEstado(false);
        Usuario actualizado = usuarioRepository.save(usuario);
        return convertirADTO(actualizado);
    }

    // Método privado para convertir Entity → DTO (sin password)
    private UsuarioDTO convertirADTO(Usuario usuario) {
        UsuarioDTO dto = new UsuarioDTO();
        dto.setId(usuario.getId());
        dto.setNombreUsuario(usuario.getNombreUsuario());
        dto.setEstado(usuario.getEstado());
        dto.setNombreRol(usuario.getRol().getNombre());
        dto.setNombreEmpleado(usuario.getEmpleado().getNombres() + " " + usuario.getEmpleado().getApellidos());
        return dto;
    }
}