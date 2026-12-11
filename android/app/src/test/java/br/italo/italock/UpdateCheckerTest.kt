package br.italo.italock

import br.italo.italock.update.UpdateChecker
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {
    @Test fun newerVersions() {
        assertTrue(UpdateChecker.isNewer("1.10.1", "1.10.0"))
        assertTrue(UpdateChecker.isNewer("1.11", "1.10.9"))
        assertTrue(UpdateChecker.isNewer("2.0.0", "1.99.99"))
        assertTrue(UpdateChecker.isNewer("1.10.0.1", "1.10.0"))
    }

    @Test fun notNewer() {
        assertFalse(UpdateChecker.isNewer("1.10.0", "1.10.0"))
        assertFalse(UpdateChecker.isNewer("1.9.9", "1.10.0"))
        assertFalse(UpdateChecker.isNewer("1.10", "1.10.0"))
        assertFalse(UpdateChecker.isNewer("lixo", "1.10.0"))
    }
}
