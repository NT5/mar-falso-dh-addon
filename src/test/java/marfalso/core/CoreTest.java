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
        blend();
        limits();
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
        // yaw 60 mira hacia (-0.87, 0.5): (8, 10) queda a un lado, fuera del cono
        check(!ViewCone.visible(8, 10, 60), "yaw oblicuo");
        check(ViewCone.visible(-10, 5, 60), "yaw oblicuo, dentro");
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
        // el fondo del mar viejo puede quedar hasta 8 bloques bajo FLOOR (48): 40 aun es falso, 39 ya no
        check(FakeDetector.classify(List.of(layer(SAND, 40, 49), layer(WATER, 49, 63))) == Column.FAKE, "limite 40");
        check(FakeDetector.classify(List.of(layer(SAND, 39, 49), layer(WATER, 49, 63))) == Column.REAL, "limite 39");
    }

    private static TerrainBlend.Sample<String> sample(int x, int z, int height, String block) {
        return new TerrainBlend.Sample<>(x, z, height, block);
    }

    private static void blend() {
        TerrainBlend.Result<String> none = TerrainBlend.column(0, 0, List.<TerrainBlend.Sample<String>>of());
        check(none.height() == 48 && none.block() == null, "sin muestras es mar");
        int near = TerrainBlend.column(0, 0, List.of(sample(-8, 0, 100, "grass"))).height();
        check(near >= 98 && near <= 100, "pegada a la muestra: " + near);
        check(TerrainBlend.column(0, 0, List.of(sample(-384, 0, 100, "grass"))).height() == 48, "lejos es fondo");
        int mid = TerrainBlend.column(8, 8, List.of(sample(-8, 8, 100, "a"), sample(24, 8, 70, "b"))).height();
        check(mid > 75 && mid < 95, "intermedia: " + mid);
        check(TerrainBlend.column(15, 8, List.of(sample(-8, 8, 100, "a"), sample(24, 8, 70, "b"))).block().equals("b"),
            "bloque de la mas cercana");
        check(TerrainBlend.column(0, 0, List.of(sample(-8, 0, 400, "a"))).height() == 319, "tope del mundo");
        // la distancia cuenta tambien en Z: a(0,-8,100) a 12 de (0,4), b(0,24,70) a 20; ponderado por 1/d2 = 90.68
        check(TerrainBlend.column(0, 4, List.of(sample(0, -8, 100, "a"), sample(0, 24, 70, "b"))).height() == 91,
            "distancia en Z");
        // una muestra justo encima pesa 1, no mas: con otra a 2 bloques da 91.89
        check(TerrainBlend.column(0, 0, List.of(sample(0, 0, 100, "a"), sample(2, 0, 60, "b"))).height() == 92,
            "muestra encima");
        check(TerrainBlend.column(0, 0, List.of(sample(-8, 0, 100, "a"), sample(8, 0, 100, "b"))).block().equals("a"),
            "empate: gana la primera");
        // a media distancia del alcance (192 de 384 bloques) queda a medio camino del fondo: (100 + 48) / 2
        check(TerrainBlend.column(0, 0, List.of(sample(-192, 0, 100, "a"))).height() == 74, "mitad del alcance");
        // una muestra bajo el fondo, muy lejos, no sube el terreno por encima del fondo
        check(TerrainBlend.column(0, 0, List.of(sample(-576, 0, 30, "a"))).height() == 48, "muestra bajo el fondo");
    }

    private static void limits() {
        // radio minimo de la config: siempre queda un anillo que rellenar fuera de la zona que manda el servidor
        check(Ring.offsets(Limits.SAFE_RADIUS, Limits.RADIUS_MIN).size() == 188, "anillo con el radio minimo");
        check(Limits.RADIUS_MAX == 256 && Limits.RADIUS_DEFAULT == Limits.RADIUS_MAX, "alcance por defecto: todo");
        // Thread.sleep(negativo) lanza; un lote de 0 chunks no avanza nunca
        check(Limits.PAUSE_MIN >= 0, "pausa negativa");
        check(Limits.BATCH_MIN >= 1, "lote vacio");
        check(inRange(Limits.RADIUS_DEFAULT, Limits.RADIUS_MIN, Limits.RADIUS_MAX), "radio por defecto");
        check(inRange(Limits.PAUSE_DEFAULT, Limits.PAUSE_MIN, Limits.PAUSE_MAX), "pausa por defecto");
        check(inRange(Limits.BATCH_DEFAULT, Limits.BATCH_MIN, Limits.BATCH_MAX), "lote por defecto");
    }

    private static boolean inRange(int value, int min, int max) {
        return min <= value && value <= max;
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }
}
