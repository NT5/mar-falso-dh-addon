package marfalso.core;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

/** Procesa un lote repartido entre N hilos y espera a que todos terminen. */
public final class BatchRunner implements AutoCloseable {
    /** Trabajo sobre un elemento. Devuelve 1 = hecho, -1 = fallo, 0 = nada que hacer. */
    public interface Task<T> {
        int run(int slot, T item) throws Exception;
    }

    public record Tally(int done, int failed) {}

    private final ExecutorService pool = Executors.newCachedThreadPool(r -> {
        Thread thread = new Thread(r, "marfalso-worker");
        thread.setDaemon(true);
        return thread;
    });

    /**
     * El elemento i va a la ranura i % hilos (ver {@link Partition}); cada ranura recorre los suyos en orden.
     * Si alguna tarea lanza una excepcion, las demas ranuras paran entre elementos y se relanza la primera.
     */
    public <T> Tally run(List<T> items, int threads, BooleanSupplier stop, Task<T> task) throws Exception {
        return run(Partition.split(items, threads), stop, task);
    }

    /** Como el anterior, pero los elementos de un mismo grupo van a la misma ranura. */
    public <T> Tally run(List<T> items, int threads, Function<? super T, ?> group, BooleanSupplier stop, Task<T> task)
            throws Exception {
        return run(Partition.split(items, threads, group), stop, task);
    }

    private <T> Tally run(List<List<T>> parts, BooleanSupplier stop, Task<T> task) throws Exception {
        AtomicBoolean abort = new AtomicBoolean();
        List<Callable<Tally>> jobs = new ArrayList<>();
        for (int slot = 0; slot < parts.size(); slot++) {
            int s = slot;
            List<T> part = parts.get(slot);
            jobs.add(() -> runSlice(s, part, stop, abort, task));
        }
        int done = 0, failed = 0;
        Throwable error = null;
        for (Future<Tally> future : pool.invokeAll(jobs)) {
            try {
                Tally tally = future.get();
                done += tally.done();
                failed += tally.failed();
            } catch (ExecutionException e) {
                if (error == null) error = e.getCause();
            }
        }
        if (error instanceof Exception e) throw e;
        if (error != null) throw (Error) error;
        return new Tally(done, failed);
    }

    private static <T> Tally runSlice(int slot, List<T> part, BooleanSupplier stop, AtomicBoolean abort, Task<T> task)
            throws Exception {
        int done = 0, failed = 0;
        for (T item : part) {
            if (abort.get() || stop.getAsBoolean()) break;
            int outcome;
            try {
                outcome = task.run(slot, item);
            } catch (Exception | Error e) {
                abort.set(true);
                throw e;
            }
            if (outcome == 1) done++;
            else if (outcome == -1) failed++;
        }
        return new Tally(done, failed);
    }

    @Override
    public void close() {
        pool.shutdownNow();
    }
}
