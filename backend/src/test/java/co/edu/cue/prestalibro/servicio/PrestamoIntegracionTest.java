// Parcial individual: el uso de IA está prohibido por las reglas del curso.
package co.edu.cue.prestalibro.servicio;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import co.edu.cue.prestalibro.modelo.Estudiante;
import co.edu.cue.prestalibro.modelo.Libro;
import co.edu.cue.prestalibro.repositorio.EstudianteRepositorio;
import co.edu.cue.prestalibro.repositorio.LibroRepositorio;
import co.edu.cue.prestalibro.repositorio.PrestamoRepositorio;

@DataJpaTest
@Import({PrestamoServicio.class, CalculadoraMulta.class})
class PrestamoIntegracionTest {

    @Autowired
    private PrestamoServicio servicio;

    @Autowired
    private EstudianteRepositorio estudiantes;

    @Autowired
    private LibroRepositorio libros;

    @Autowired
    private PrestamoRepositorio prestamos;

    @Test
    void prestarGuardaElPrestamoConFechaLimiteASieteDiasYDescuentaUnEjemplar() {
        Estudiante ana = crearEstudiante("Ana María Gómez");
        Libro tunel = crearLibro("El túnel", 2);

        DetallePrestamo prestamo = servicio.prestar(ana.getId(), tunel.getId(), LocalDate.of(2026, 12, 1));

        assertThat(prestamo.fechaLimite()).isEqualTo(LocalDate.of(2026, 12, 8));
        assertThat(prestamo.estado()).isEqualTo("ACTIVO");
        assertThat(prestamos.findById(prestamo.id())).isPresent();
        assertThat(libros.findById(tunel.getId()).orElseThrow().getEjemplaresDisponibles()).isEqualTo(1);
    }

    @Test
void rechazaCuartoPrestamoActivo() {
    Estudiante estudiante = crearEstudiante("Carlos");
    Libro libro1 = crearLibro("Libro uno", 2);
    Libro libro2 = crearLibro("Libro dos", 2);
    Libro libro3 = crearLibro("Libro tres", 2);
    Libro libro4 = crearLibro("Libro cuatro", 2);

    LocalDate fecha = LocalDate.of(2026, 12, 1);

    servicio.prestar(estudiante.getId(), libro1.getId(), fecha);
    servicio.prestar(estudiante.getId(), libro2.getId(), fecha);
    servicio.prestar(estudiante.getId(), libro3.getId(), fecha);

    assertThatThrownBy(() ->
            servicio.prestar(estudiante.getId(), libro4.getId(), fecha))
            .isInstanceOf(OperacionNoPermitidaException.class)
            .hasMessage("El estudiante ya tiene 3 préstamos activos");

    assertThat(prestamos.countByEstudianteIdAndFechaDevolucionIsNull(
            estudiante.getId())).isEqualTo(3);
}

    @Test
    void calculaMultaYRespetaElTope() {
    Estudiante estudiante = crearEstudiante("Laura");
    Libro libro1 = crearLibro("Libro de Java", 2);
    Libro libro2 = crearLibro("Libro de pruebas", 2);

    LocalDate fecha = LocalDate.of(2026, 12, 1);

    DetallePrestamo prestamo1 = servicio.prestar(
            estudiante.getId(), libro1.getId(), fecha);

    DetallePrestamo prestamo2 = servicio.prestar(
            estudiante.getId(), libro2.getId(), fecha);

    DetallePrestamo devolucion1 = servicio.devolver(
            prestamo1.id(), LocalDate.of(2026, 12, 11));

    DetallePrestamo devolucion2 = servicio.devolver(
            prestamo2.id(), LocalDate.of(2027, 1, 15));

    assertThat(devolucion1.multa()).isEqualTo(3000);
    assertThat(devolucion1.estado()).isEqualTo("DEVUELTO");

    assertThat(devolucion2.multa()).isEqualTo(20000);
    assertThat(devolucion2.estado()).isEqualTo("DEVUELTO");
}

    @Test
void rechazaSegundaDevolucion() {
    Estudiante estudiante = crearEstudiante("Santiago");
    Libro libro = crearLibro("Libro de arquitectura", 2);

    DetallePrestamo prestamo = servicio.prestar(
            estudiante.getId(), libro.getId(),
            LocalDate.of(2026, 12, 1));

    servicio.devolver(
            prestamo.id(), LocalDate.of(2026, 12, 5));

    assertThatThrownBy(() ->
            servicio.devolver(
                    prestamo.id(), LocalDate.of(2026, 12, 20)))
            .isInstanceOf(OperacionNoPermitidaException.class)
            .hasMessage("El préstamo ya fue devuelto");

    assertThat(prestamos.findById(prestamo.id())
            .orElseThrow().getFechaDevolucion())
            .isEqualTo(LocalDate.of(2026, 12, 5));
}

// Verifica que devolver en la fecha limite no genere multa y reponga el ejemplar.

   @Test
void devuelveEnFechaLimiteSinMulta() {
    Estudiante estudiante = crearEstudiante("Daniela");
    Libro libro = crearLibro("Libro de programacion", 2);

    DetallePrestamo prestamo = servicio.prestar(
            estudiante.getId(), libro.getId(),
            LocalDate.of(2026, 12, 1));

    DetallePrestamo devolucion = servicio.devolver(
            prestamo.id(), LocalDate.of(2026, 12, 8));

    assertThat(devolucion.multa()).isEqualTo(0);
    assertThat(devolucion.estado()).isEqualTo("DEVUELTO");

    assertThat(libros.findById(libro.getId())
            .orElseThrow().getEjemplaresDisponibles())
            .isEqualTo(2);
}

    private Estudiante crearEstudiante(String nombre) {
        return estudiantes.save(new Estudiante("cod-" + nombre, nombre));
    }

    private Libro crearLibro(String titulo, int ejemplares) {
        return libros.save(new Libro("isbn-" + titulo, titulo, "Autor de prueba", ejemplares));
    }
}
