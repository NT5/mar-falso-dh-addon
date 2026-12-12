package marfalso.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BatchRunnerTest {
    private final BatchRunner runner = new BatchRunner();

    @AfterEach
    void close() {
        runner.close();
    }

    private static List<Integer> items(int n) {
        return IntStream.range(0, n).boxed().collect(Collectors.toList());
    }

    @Test
    @DisplayName("cada elemento se procesa exactamente una vez, con varios hilos")
    void everyItemExactlyOnce() throws Exception {
        Set<Integer> seen = ConcurrentHashMap.newKeySet();
        AtomicInteger calls = new AtomicInteger();
        runner.run(items(20), 3, () -> false, (slot, item) -> {
            seen.add(item);
            calls.incrementAndGet();
            return 0;
        });
        assertEquals(20, calls.get(), "llamadas");
        assertEquals(Set.copyOf(items(20)), seen);
    }

    @Test
    @DisplayName("suma los resultados: 1 = hecho, -1 = fallo, 0 = nada")
    void tallyAddsUpOutcomes() throws Exception {
        // 0..9: multiplos de 5 (0 y 5) fallan, pares restantes (2,4,6,8) se hacen, el resto (1,3,7,9) nada
        BatchRunner.Tally tally = runner.run(items(10), 2, () -> false,
            (slot, item) -> item % 5 == 0 ? -1 : item % 2 == 0 ? 1 : 0);
        assertEquals(4, tally.done());
        assertEquals(2, tally.failed());
    }

    @Test
    @DisplayName("con un hilo todo va en orden y en la ranura 0")
    void oneThreadIsSequential() throws Exception {
        List<Integer> order = new ArrayList<>();
        Set<Integer> slots = new java.util.HashSet<>();
        runner.run(items(6), 1, () -> false, (slot, item) -> {
            order.add(item);
            slots.add(slot);
            return 0;
        });
        assertEquals(items(6), order);
        assertEquals(Set.of(0), slots);
    }

    @Test
    @DisplayName("el elemento i va a la ranura i % hilos (mismo reparto que Partition)")
    void itemsGoToTheirSlot() throws Exception {
        Map<Integer, Integer> slotOf = new ConcurrentHashMap<>();
        runner.run(items(7), 3, () -> false, (slot, item) -> {
            slotOf.put(item, slot);
            return 0;
        });
        for (int i = 0; i < 7; i++) assertEquals(i % 3, slotOf.get(i), "elemento " + i);
    }

    @Test
    @DisplayName("con mas hilos que elementos solo se usan tantas ranuras como elementos")
    void moreThreadsThanItems() throws Exception {
        Set<Integer> slots = ConcurrentHashMap.newKeySet();
        runner.run(items(2), 8, () -> false, (slot, item) -> {
            slots.add(slot);
            return 0;
        });
        assertEquals(Set.of(0, 1), slots);
    }

    @Test
    @DisplayName("una lista vacia no hace nada ni falla")
    void emptyBatch() throws Exception {
        BatchRunner.Tally tally = runner.run(List.<Integer>of(), 4, () -> false, (slot, item) -> 1);
        assertEquals(new BatchRunner.Tally(0, 0), tally);
    }

    @Test
    @DisplayName("la senal de parada se mira antes de cada elemento")
    void stopIsCheckedBeforeEachItem() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        runner.run(items(10), 1, () -> calls.get() >= 3, (slot, item) -> {
            calls.incrementAndGet();
            return 0;
        });
        assertEquals(3, calls.get());
    }

    @Test
    @DisplayName("los hilos trabajan de verdad a la vez: 4 tareas se esperan entre si")
    void threadsRunConcurrently() throws Exception {
        CountDownLatch together = new CountDownLatch(4);
        AtomicInteger met = new AtomicInteger();
        runner.run(items(4), 4, () -> false, (slot, item) -> {
            together.countDown();
            if (together.await(5, TimeUnit.SECONDS)) met.incrementAndGet();
            return 0;
        });
        assertEquals(4, met.get(), "las 4 tareas coincidieron en el tiempo");
    }

    @Test
    @DisplayName("una excepcion se propaga tal cual y no deja procesar el resto (1 hilo)")
    void exceptionPropagatesAndStopsTheSlice() {
        List<Integer> seen = Collections.synchronizedList(new ArrayList<>());
        IllegalStateException e = assertThrows(IllegalStateException.class, () ->
            runner.run(items(10), 1, () -> false, (slot, item) -> {
                seen.add(item);
                if (item == 7) throw new IllegalStateException("boom");
                return 0;
            }));
        assertEquals("boom", e.getMessage());
        assertEquals(items(8), seen, "no se procesa nada despues del 7");
    }

    @Test
    @DisplayName("una excepcion en un hilo frena a los demas")
    void exceptionStopsTheOtherThreads() {
        AtomicInteger calls = new AtomicInteger();
        assertThrows(IllegalStateException.class, () ->
            runner.run(items(2000), 2, () -> false, (slot, item) -> {
                calls.incrementAndGet();
                if (slot == 0 && item == 0) throw new IllegalStateException("boom");
                Thread.sleep(1);
                return 0;
            }));
        assertTrue(calls.get() < 1000, "el otro hilo siguio procesando: " + calls.get());
    }

    @Test
    @DisplayName("los hilos son daemon: no impiden cerrar el juego")
    void workersAreDaemonThreads() throws Exception {
        // un hilo hereda "daemon" de quien lo crea: se crea el runner desde un hilo que NO lo es
        List<Boolean> daemon = Collections.synchronizedList(new ArrayList<>());
        Thread caller = new Thread(() -> {
            try (BatchRunner own = new BatchRunner()) {
                own.run(items(2), 2, () -> false, (slot, item) -> {
                    daemon.add(Thread.currentThread().isDaemon());
                    return 0;
                });
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
        caller.setDaemon(false);
        caller.start();
        caller.join();
        assertEquals(List.of(true, true), daemon);
    }

    @Test
    @DisplayName("si fallan dos ranuras a la vez se relanza la primera (ranura 0)")
    void firstFailureWins() {
        CountDownLatch bothInside = new CountDownLatch(2);
        IllegalStateException e = assertThrows(IllegalStateException.class, () ->
            runner.run(items(2), 2, () -> false, (slot, item) -> {
                bothInside.countDown();
                bothInside.await(5, TimeUnit.SECONDS);
                throw new IllegalStateException("ranura " + slot);
            }));
        assertEquals("ranura 0", e.getMessage());
    }

    @Test
    @DisplayName("un Error (no solo una Exception) tambien se propaga")
    void errorsPropagateToo() {
        assertThrows(AssertionError.class, () ->
            runner.run(items(3), 1, () -> false, (slot, item) -> {
                throw new AssertionError("grave");
            }));
    }

    @Test
    @DisplayName("por grupos: todo un grupo lo procesa la misma ranura")
    void groupGoesToOneSlot() throws Exception {
        Map<Integer, Set<Integer>> slots = new ConcurrentHashMap<>();
        BatchRunner.Tally tally = runner.run(items(40), 4, item -> item / 10, () -> false, (slot, item) -> {
            slots.computeIfAbsent(item / 10, k -> ConcurrentHashMap.newKeySet()).add(slot);
            return 0;
        });
        assertEquals(List.of(1, 1, 1, 1), slots.values().stream().map(Set::size).toList());
        assertEquals(new BatchRunner.Tally(0, 0), tally);
    }
}
