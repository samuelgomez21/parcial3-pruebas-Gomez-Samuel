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

    private Estudiante crearEstudiante(String nombre) {
        return estudiantes.save(new Estudiante("cod-" + nombre, nombre));
    }

    private Libro crearLibro(String titulo, int ejemplares) {
        return libros.save(new Libro("isbn-" + titulo, titulo, "Autor de prueba", ejemplares));
    }
}
