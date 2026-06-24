package com.gimnasio.asistencias.service;

import com.gimnasio.asistencias.client.SocioClient;
import com.gimnasio.asistencias.client.SucursalClient;
import com.gimnasio.asistencias.dto.AsistenciaDTO;
import com.gimnasio.asistencias.dto.SocioRespuesta;
import com.gimnasio.asistencias.dto.SucursalRespuesta;
import com.gimnasio.asistencias.exception.ReglaNegocioException;
import com.gimnasio.asistencias.model.Asistencia;
import com.gimnasio.asistencias.repository.AsistenciaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AsistenciaService - pruebas unitarias")
class AsistenciaServiceTest {

    @Mock
    private AsistenciaRepository repo;
    @Mock
    private SocioClient socioClient;
    @Mock
    private SucursalClient sucursalClient;

    @InjectMocks
    private AsistenciaService service;

    private AsistenciaDTO dto;
    private SocioRespuesta socioActivo;
    private SucursalRespuesta sucursalActiva;

    @BeforeEach
    void setUp() {
        dto = new AsistenciaDTO();
        dto.setSocioId(10L);
        dto.setSucursalId(1L);

        socioActivo = new SocioRespuesta();
        socioActivo.setId(10L);
        socioActivo.setEstado("ACTIVO");

        sucursalActiva = new SucursalRespuesta();
        sucursalActiva.setId(1L);
        sucursalActiva.setActiva(true);
    }

    @Test
    @DisplayName("registra ingreso cuando socio activo, sucursal activa y sin ingreso abierto")
    void registraIngresoConDatosValidos() {
        when(socioClient.obtenerSocio(10L)).thenReturn(socioActivo);
        when(sucursalClient.obtenerSucursal(1L)).thenReturn(sucursalActiva);
        when(repo.findFirstBySocioIdAndFechaSalidaIsNullOrderByFechaIngresoDesc(10L))
                .thenReturn(Optional.empty());
        when(repo.save(any(Asistencia.class))).thenAnswer(inv -> {
            Asistencia a = inv.getArgument(0);
            a.setId(1L);
            return a;
        });

        Asistencia resultado = service.registrarIngreso(dto);

        assertThat(resultado.getFechaIngreso()).isNotNull();
        assertThat(resultado.getFechaSalida()).isNull();
    }

    @Test
    @DisplayName("rechaza si el socio ya tiene un ingreso abierto")
    void rechazaIngresoDuplicado() {
        Asistencia abierta = new Asistencia();
        abierta.setId(5L);
        when(socioClient.obtenerSocio(10L)).thenReturn(socioActivo);
        when(sucursalClient.obtenerSucursal(1L)).thenReturn(sucursalActiva);
        when(repo.findFirstBySocioIdAndFechaSalidaIsNullOrderByFechaIngresoDesc(10L))
                .thenReturn(Optional.of(abierta));

        assertThatThrownBy(() -> service.registrarIngreso(dto))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("5");

        verify(repo, never()).save(any());
    }

    @Test
    @DisplayName("rechaza si el socio no esta ACTIVO")
    void rechazaSocioInactivo() {
        socioActivo.setEstado("MOROSO");
        when(socioClient.obtenerSocio(10L)).thenReturn(socioActivo);

        assertThatThrownBy(() -> service.registrarIngreso(dto))
                .isInstanceOf(ReglaNegocioException.class);

        verify(repo, never()).save(any());
    }

    @Test
    @DisplayName("registrarSalida() cierra el ingreso abierto mas reciente")
    void registraSalidaCorrectamente() {
        Asistencia abierta = new Asistencia();
        abierta.setId(1L);
        abierta.setSocioId(10L);
        abierta.setFechaIngreso(LocalDateTime.now().minusHours(1));
        when(repo.findFirstBySocioIdAndFechaSalidaIsNullOrderByFechaIngresoDesc(10L))
                .thenReturn(Optional.of(abierta));
        when(repo.save(any(Asistencia.class))).thenAnswer(inv -> inv.getArgument(0));

        Asistencia resultado = service.registrarSalida(10L);

        assertThat(resultado.getFechaSalida()).isNotNull();
    }

    @Test
    @DisplayName("registrarSalida() rechaza si no hay ingreso abierto")
    void rechazaSalidaSinIngresoAbierto() {
        when(repo.findFirstBySocioIdAndFechaSalidaIsNullOrderByFechaIngresoDesc(10L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.registrarSalida(10L))
                .isInstanceOf(ReglaNegocioException.class);

        verify(repo, never()).save(any());
    }
}
