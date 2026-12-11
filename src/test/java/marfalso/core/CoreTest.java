package marfalso.core;

import static marfalso.core.Layer.Kind.OTHER;
import static marfalso.core.Layer.Kind.SAND;
import static marfalso.core.Layer.Kind.SPONGE;
import static marfalso.core.Layer.Kind.WATER;

import java.util.List;

public class CoreTest {
    public static void main(String[] args) {
        ring();
        cone();
        detector();
        System.out.println("OK");
    }

    private static void ring() {
        List<int[]> r = Ring.offsets(2, 4);
        int last = 0;
        for (int[] o : r) {
            check(o[2] == o[0] * o[0] + o[1] * o[1] && o[2] >= 4 && o[2] <= 16, "anillo fuera de limites");
            check(o[2] >= last, "anillo desordenado");
            last = o[2];
        }
        check(r.size() == 40, "tamano del anillo " + r.size());
    }

    private static void cone() {
        // yaw 0 mira a +Z (convencion de Minecraft)
        check(ViewCone.visible(0, 10, 0), "al frente");
        check(!ViewCone.visible(0, -10, 0), "detras");
        check(!ViewCone.visible(10, 0, 0), "de lado");
        check(ViewCone.visible(-10, 0, 90), "yaw 90 mira a -X");
        check(ViewCone.visible(0, 0, 0), "propio chunk");
    }

    private static Layer<String> layer(Layer.Kind kind, int bottom, int top) {
        return new Layer<>(kind, bottom, top, kind.name());
    }

    private static void detector() {
        check(FakeDetector.classify(List.of()) == Column.EMPTY, "vacio");
        check(FakeDetector.classify(List.of(layer(SAND, 48, 49), layer(WATER, 49, 63))) == Column.FAKE, "mar viejo");
        check(FakeDetector.classify(List.of(layer(OTHER, -64, 40), layer(SAND, 40, 49), layer(WATER, 49, 63)))
            == Column.REAL, "oceano real");
        check(FakeDetector.classify(List.of(layer(OTHER, 150, 160))) == Column.REAL, "isla flotante");
        check(FakeDetector.classify(List.of(layer(SPONGE, 48, 49), layer(OTHER, 49, 90))) == Column.FAKE, "marcador");
        check(FakeDetector.classify(List.of(layer(OTHER, -64, 48), layer(SPONGE, 48, 49))) == Column.REAL,
            "esponja sobre roca es real");
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }
}
