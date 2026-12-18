package com.matheus.patrimonio.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PersonNameTest {
    @Test
    fun primeiroEUltimoNome() {
        assertEquals("Matheus Martins", PersonName.short("MATHEUS HENRIQUE RIBEIRO MARTINS"))
        assertEquals("Ana Silva", PersonName.short("  ana   maria da silva "))
        assertEquals("Joao Souza", PersonName.short("JOAO P. SOUZA"))
        assertEquals("Maria Santos-Lima", PersonName.short("maria santos-lima"))
    }

    @Test
    fun pulaParticulasEAbreviacoesNoFim() {
        assertEquals("Carlos Pereira", PersonName.short("Carlos Pereira dos"))
        assertEquals("Carlos Pereira", PersonName.short("CARLOS PEREIRA R"))
    }

    @Test
    fun soUmNome() {
        assertEquals("Matheus", PersonName.short("MATHEUS"))
        assertEquals("M", PersonName.initials("MATHEUS"))
    }

    @Test
    fun iniciais() {
        assertEquals("MM", PersonName.initials("MATHEUS HENRIQUE RIBEIRO MARTINS"))
        assertEquals("AS", PersonName.initials("ana maria da silva"))
    }

    @Test
    fun semNome() {
        assertNull(PersonName.short(null))
        assertNull(PersonName.short("   "))
        assertNull(PersonName.initials(""))
    }
}
