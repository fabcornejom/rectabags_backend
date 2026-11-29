package com.rectabags.backend.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.rectabags.backend.dto.UsuarioDTO;
import com.rectabags.backend.dto.UsuarioRequest;
import com.rectabags.backend.exception.NegocioException;
import com.rectabags.backend.model.Rol;
import com.rectabags.backend.model.Usuario;
import com.rectabags.backend.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class UsuarioFechaNacimientoTest {
    @Mock private UsuarioRepository usuarios;
    @Mock private PasswordEncoder encoder;
    private UsuarioService servicio;
    private Usuario existente;

    @BeforeEach
    void preparar() {
        servicio = new UsuarioService(usuarios, encoder);
        existente = new Usuario();
        existente.setIdUsuario(1L);
        existente.setRol(Rol.CLIENTE);
        existente.setFechaNacimiento(LocalDate.of(2000, 1, 1));
    }

    private UsuarioDTO ejecutar(String operacion, LocalDate fecha) {
        UsuarioRequest datos = new UsuarioRequest("123456785", "Ana", "Perez", "ana@gmail.com",
                "Clave123", null, null, null, null, Rol.CLIENTE, fecha);
        if (operacion.equals("perfil") || operacion.equals("admin")) {
            when(usuarios.findById(1L)).thenReturn(Optional.of(existente));
        }
        return switch (operacion) {
            case "registro" -> servicio.registrar(datos);
            case "alta" -> servicio.crear(datos);
            case "perfil" -> servicio.actualizarPerfil(1L, datos);
            case "admin" -> servicio.actualizar(1L, datos, 99L);
            default -> throw new IllegalArgumentException(operacion);
        };
    }

    @ParameterizedTest
    @ValueSource(strings = {"registro", "alta", "perfil", "admin"})
    void conservaUnaFechaValidaEnLaEntidadYLaRespuesta(String operacion) {
        LocalDate fecha = LocalDate.of(2000, 2, 29);
        when(usuarios.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
        assertEquals(fecha, ejecutar(operacion, fecha).fechaNacimiento());
        verify(usuarios).save(argThat(usuario -> fecha.equals(usuario.getFechaNacimiento())));
    }

    @ParameterizedTest
    @ValueSource(strings = {"registro", "alta", "perfil", "admin"})
    void permiteOmitirLaFechaYBorrarlaAlEditar(String operacion) {
        when(usuarios.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
        assertNull(ejecutar(operacion, null).fechaNacimiento());
        verify(usuarios).save(argThat(usuario -> usuario.getFechaNacimiento() == null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"registro", "alta", "perfil", "admin"})
    void rechazaFechasFuturasAntesDeGuardarOModificar(String operacion) {
        LocalDate futura = LocalDate.now(ZoneId.of("America/Santiago")).plusDays(1);
        NegocioException error = assertThrows(NegocioException.class, () -> ejecutar(operacion, futura));
        assertEquals("La fecha de nacimiento no puede ser futura.", error.getMessage());
        assertEquals(LocalDate.of(2000, 1, 1), existente.getFechaNacimiento());
        verify(usuarios, never()).save(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"registro", "alta", "perfil", "admin"})
    void aceptaHoySinImponerUnaEdadMinima(String operacion) {
        LocalDate hoy = LocalDate.now(ZoneId.of("America/Santiago"));
        when(usuarios.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
        assertEquals(hoy, ejecutar(operacion, hoy).fechaNacimiento());
    }
}
