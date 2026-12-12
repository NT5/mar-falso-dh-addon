package marfalso.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PartitionTest {
    @Test
    @DisplayName("reparto por turnos: el 1.o a la lista 1, el 2.o a la 2, el 3.o a la 1...")
    void roundRobin() {
        assertEquals(List.of(List.of("a", "c", "e"), List.of("b", "d")),
            Partition.split(List.of("a", "b", "c", "d", "e"), 2));
    }

    @Test
    @DisplayName("con mas hilos que elementos no sobran listas vacias")
    void neverReturnsEmptyLists() {
        assertEquals(List.of(List.of("a"), List.of("b")), Partition.split(List.of("a", "b"), 5));
    }

    @Test
    @DisplayName("una lista vacia no produce trabajo")
    void emptyInputGivesNoParts() {
        assertEquals(List.of(), Partition.split(List.<String>of(), 3));
    }

    @Test
    @DisplayName("con un solo hilo el orden es el de siempre")
    void oneThreadKeepsTheOriginalOrder() {
        assertEquals(List.of(List.of("a", "b", "c")), Partition.split(List.of("a", "b", "c"), 1));
    }

    @Test
    @DisplayName("cero hilos es un error de uso, no una division por cero")
    void zeroPartsIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> Partition.split(List.of("a"), 0));
    }

    @Test
    @DisplayName("por grupos: los de un mismo grupo van juntos a la lista menos cargada")
    void groupsStayTogether() {
        assertEquals(List.of(List.of("a1", "a2", "a3"), List.of("b1", "c1")),
            Partition.split(List.of("a1", "b1", "a2", "c1", "a3"), 2, s -> s.charAt(0)));
    }

    @Test
    @DisplayName("con menos grupos que hilos no sobran listas vacias")
    void groupsNeverLeaveEmptyLists() {
        assertEquals(List.of(List.of("a1", "a2")), Partition.split(List.of("a1", "a2"), 4, s -> s.charAt(0)));
    }

    @Test
    @DisplayName("por grupos, cero hilos tambien es un error de uso")
    void zeroPartsIsRejectedWithGroups() {
        assertThrows(IllegalArgumentException.class, () -> Partition.split(List.of("a"), 0, s -> s));
    }

    @Test
    @DisplayName("por grupos, con un solo hilo va todo junto")
    void oneThreadTakesEveryGroup() {
        assertEquals(List.of(List.of("a1", "a2", "b1")),
            Partition.split(List.of("a1", "b1", "a2"), 1, s -> s.charAt(0)));
    }
}
