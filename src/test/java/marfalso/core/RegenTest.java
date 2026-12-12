package marfalso.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RegenTest {
    @ParameterizedTest(name = "ahora={0}/{1} antes={2}/{3} chunks={4} -> {5}")
    @CsvSource(nullValues = "null", value = {
        "SEMILLA, 1, null,    0, 0, NONE",   // sin registro
        "SEMILLA, 1, MEZCLA,  0, 0, NONE",   // registro vacio
        "SEMILLA, 1, SEMILLA, 1, 1, NONE",   // nada cambio
        "SEMILLA, 1, MEZCLA,  0, 1, CLEAN",
        "MEZCLA,  0, SEMILLA, 1, 1, CLEAN",
        "SEMILLA, 2, SEMILLA, 1, 1, CLEAN",  // otra semilla
        "MEZCLA,  2, MEZCLA,  1, 1, NONE",   // en mezcla la semilla no importa
    })
    void decide(GenMode mode, long seed, GenMode before, long beforeSeed, int chunks, Regen.Action expected) {
        Ledger previous = before == null ? null : new Ledger(before, beforeSeed);
        for (int i = 0; i < chunks; i++) previous.add(i);
        assertEquals(expected, Regen.decide(mode, seed, previous));
    }
}
