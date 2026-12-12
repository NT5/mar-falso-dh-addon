package marfalso.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Una seccion de DH son 4x4 chunks alineados en 0, 4, 8... Desplazamientos {x, z, distancia^2}. */
class SectionsTest {
    private final Set<Long> done = new HashSet<>();

    private static List<String> names(List<int[]> chunks) {
        return chunks.stream().map(c -> c[0] + "," + c[1]).toList();
    }

    private static List<int[]> offsets(int... xs) {
        List<int[]> list = new ArrayList<>();
        for (int x : xs) list.add(new int[] {x, 0, x * x});
        return list;
    }

    private List<int[]> pick(List<int[]> offsets, int cx, int min, int max, int limit, int slots) {
        return Sections.pick(offsets, cx, 0, min, max, limit, slots, (dx, dz) -> true, done);
    }

    @Test
    @DisplayName("un candidato arrastra los 16 chunks de su seccion")
    void takesTheWholeSection() {
        List<int[]> chunks = pick(offsets(0), 0, 0, 100, 1, 1);
        assertEquals(16, chunks.size());
        assertEquals(List.of("0,0", "0,1", "0,2", "0,3", "1,0"), names(chunks).subList(0, 5));
        assertEquals("3,3", names(chunks).get(15));
        assertEquals(16, done.size());
    }

    @Test
    @DisplayName("la seccion se alinea tambien en negativos: el chunk -1 es de la seccion -4..-1")
    void alignsNegatives() {
        List<String> chunks = names(pick(offsets(0), -1, 0, 100, 1, 1));
        assertEquals("-4,0", chunks.get(0));
        assertEquals("-1,3", chunks.get(15));
    }

    @Test
    @DisplayName("el tercer numero es la distancia^2 al jugador")
    void reportsDistance() {
        List<int[]> chunks = pick(offsets(0), 1, 0, 100, 1, 1);
        assertEquals(1, chunks.get(0)[2]); // chunk (0,0), jugador en (1,0)
        assertEquals(13, chunks.get(15)[2]); // chunk (3,3): 2^2 + 3^2
    }

    @Test
    @DisplayName("lo que queda fuera del anillo no entra, ni por dentro ni por fuera")
    void respectsRing() {
        assertEquals(List.of("0,1", "0,2", "1,0", "1,1", "2,0"), names(pick(offsets(1), 0, 1, 2, 1, 1)));
    }

    @Test
    @DisplayName("lo que no se ve no entra ni se da por hecho")
    void respectsVisibility() {
        List<int[]> chunks = Sections.pick(offsets(1), 0, 0, 0, 100, 1, 1, (dx, dz) -> dx == 1, done);
        assertEquals(List.of("1,0", "1,1", "1,2", "1,3"), names(chunks));
        assertEquals(4, done.size());
    }

    @Test
    @DisplayName("lo ya hecho no se repite: la siguiente vez sale la seccion de al lado")
    void skipsDone() {
        pick(offsets(0, 4), 0, 0, 100, 1, 1);
        List<int[]> next = pick(offsets(0, 4), 0, 0, 100, 1, 1);
        assertEquals("4,0", names(next).get(0));
        assertEquals(16, next.size());
    }

    @Test
    @DisplayName("al llegar al limite no abre otra seccion, pero termina la que empezo")
    void stopsAtLimit() {
        assertEquals(32, pick(offsets(0, 4, 8), 0, 0, 100, 17, 1).size());
        assertEquals(16, pick(offsets(8, 12), 0, 0, 100, 16, 1).size());
    }

    @Test
    @DisplayName("toma un multiplo de secciones igual al numero de hilos, para que ninguno espere")
    void fillsEverySlot() {
        assertEquals(48, pick(offsets(0, 4, 8, 12), 0, 0, 100, 1, 3).size());
    }

    @Test
    @DisplayName("si no quedan candidatos devuelve lo que haya")
    void runsOut() {
        assertEquals(16, pick(offsets(0), 0, 0, 100, 500, 8).size());
        assertEquals(List.of(), pick(offsets(0), 0, 0, 100, 500, 8));
    }

    @Test
    @DisplayName("jugador y candidato lejos del origen tambien en z")
    void alignsInZ() {
        // jugador en (2,7), candidato a +3 en z: chunk (2,10), seccion x 0..3, z 8..11
        List<int[]> chunks = Sections.pick(List.of(new int[] {0, 3, 9}), 2, 7, 0, 100, 1, 1, (dx, dz) -> true, done);
        assertEquals("0,8", names(chunks).get(0));
        assertEquals("3,11", names(chunks).get(15));
        assertEquals(5, chunks.get(0)[2]); // (-2,1)
    }

    @Test
    @DisplayName("un candidato que no se ve no arrastra a sus vecinos visibles")
    void invisibleCandidateTakesNothing() {
        assertEquals(List.of(), Sections.pick(offsets(0), 0, 0, 0, 100, 1, 1, (dx, dz) -> dx == 1, done));
    }

    @Test
    @DisplayName("una seccion vista a medias se completa despues sin repetir chunks")
    void completesPartialSections() {
        Sections.pick(offsets(1), 0, 0, 0, 100, 1, 1, (dx, dz) -> dx == 1, done);
        assertEquals(12, pick(offsets(0), 0, 0, 100, 1, 1).size());
    }

    @Test
    @DisplayName("un candidato ya hecho no cuenta como seccion para los hilos")
    void doneCandidatesDoNotCountAsSections() {
        pick(offsets(0), 0, 0, 100, 1, 1);
        assertEquals(32, pick(offsets(0, 4, 8), 0, 0, 100, 1, 2).size());
    }

    @Test
    @DisplayName("los chunks de la misma seccion dan la misma clave y los de otra, no")
    void sectionKey() {
        assertEquals(Sections.of(0, 0), Sections.of(3, 3));
        assertNotEquals(Sections.of(3, 0), Sections.of(4, 0));
        assertNotEquals(Sections.of(0, 0), Sections.of(0, -1));
    }
}
