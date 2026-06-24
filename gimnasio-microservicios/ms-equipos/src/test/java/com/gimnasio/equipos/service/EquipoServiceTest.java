package com.gimnasio.equipos.service;

import com.gimnasio.equipos.client.SucursalClient;
import com.gimnasio.equipos.dto.EquipoDTO;
import com.gimnasio.equipos.dto.SucursalRespuesta;
import com.gimnasio.equipos.exception.ReglaNegocioException;
import com.gimnasio.equipos.model.Equipo;
import com.gimnasio.equipos.model.EstadoEquipo;
import com.gimnasio.equipos.repository.EquipoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("EquipoService - pruebas unitarias")
class EquipoServiceTest {

    @Mock
    private EquipoRepository repo;

    @Mock
    private SucursalClient sucursalClient;

    @InjectMocks
    private EquipoService service;

    private EquipoDTO dto;
    private SucursalRespuesta sucursalActiva;

    @BeforeEach
    void setUp() {
        dto = new EquipoDTO();
        dto.setNombre("Cinta de correr");
        dto.setTipo("Cardio");
        dto.setCodigoInterno("EQ-001");
        dto.setSucursalId(1L);
        dto.setFechaAdquisicion(LocalDate.now().minusMonths(2));
        dto.setEstado(EstadoEquipo.OPERATIVO);

        sucursalActiva = new SucursalRespuesta();
        sucursalActiva.setId(1L);
        sucursalActiva.setActiva(true);
    }

    @Test
    @DisplayName("crea equipo cuando codigo es unico y sucursal esta activa")
    void creaEquipoConDatosValidos() {
        when(repo.existsByCodigoInterno(dto.getCodigoInterno())).thenReturn(false);
        when(sucursalClient.obtenerSucursal(1L)).thenReturn(sucursalActiva);
        when(repo.save(any(Equipo.class))).thenAnswer(inv -> {
            Equipo e = inv.getArgument(0);
            e.setId(1L);
            return e;
        });

        Equipo resultado = service.crear(dto);

        assertThat(resultado.getId()).isEqualTo(1L);
        assertThat(resultado.getCodigoInterno()).isEqualTo("EQ-001");
    }

    @Test
    @DisplayName("rechaza codigo interno duplicado")
    void rechazaCodigoDuplicado() {
        when(repo.existsByCodigoInterno(dto.getCodigoInterno())).thenReturn(true);

        assertThatThrownBy(() -> service.crear(dto))
                .isInstanceOf(ReglaNegocioException.class);

        verify(repo, never()).save(any());
        verifyNoInteractions(sucursalClient);
    }

    @Test
    @DisplayName("rechaza si la sucursal remota no esta activa")
    void rechazaSucursalInactiva() {
        sucursalActiva.setActiva(false);
        when(repo.existsByCodigoInterno(dto.getCodigoInterno())).thenReturn(false);
        when(sucursalClient.obtenerSucursal(1L)).thenReturn(sucursalActiva);

        assertThatThrownBy(() -> service.crear(dto))
                .isInstanceOf(ReglaNegocioException.class);

        verify(repo, never()).save(any());
    }

    @Test
    @DisplayName("cambiarEstado() actualiza el estado del equipo")
    void cambiarEstadoActualiza() {
        Equipo existente = equipoGuardado(1L);
        when(repo.findById(1L)).thenReturn(Optional.of(existente));
        when(repo.save(any(Equipo.class))).thenAnswer(inv -> inv.getArgument(0));

        Equipo resultado = service.cambiarEstado(1L, EstadoEquipo.EN_MANTENIMIENTO);

        assertThat(resultado.getEstado()).isEqualTo(EstadoEquipo.EN_MANTENIMIENTO);
    }

    @Test
    @DisplayName("eliminar() borra el equipo existente")
    void eliminarEquipoExistente() {
        Equipo existente = equipoGuardado(1L);
        when(repo.findById(1L)).thenReturn(Optional.of(existente));

        service.eliminar(1L);

        verify(repo).delete(existente);
    }

    private Equipo equipoGuardado(Long id) {
        Equipo e = new Equipo();
        e.setId(id);
        e.setNombre("Bicicleta estatica");
        e.setTipo("Cardio");
        e.setCodigoInterno("EQ-099");
        e.setSucursalId(1L);
        e.setFechaAdquisicion(LocalDate.now().minusYears(1));
        e.setEstado(EstadoEquipo.OPERATIVO);
        return e;
    }
}
