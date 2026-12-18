package com.matheus.patrimonio.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccentContrastTest {
    private val white = 0xFFFFFFFF

    private fun check(what: String, a: Long, b: Long, min: Double) {
        val c = contrastRatio(a, b)
        assertTrue("$what: contraste %.2f abaixo de %.1f".format(c, min), c >= min)
    }

    @Test
    fun noveCoresComOsNomesPedidos() {
        assertEquals(
            listOf(
                "Roxo Nubank", "Laranja Inter", "Vermelho Santander", "Amarelo BB", "Verde PicPay",
                "Rosa claro slay 💅", "Marrom casca de árvore", "Azul bebê future bear 🐻", "Azul Itaú Uniclass",
            ),
            AppAccent.entries.map { it.label },
        )
        assertEquals(AppAccent.entries.size, AppAccent.entries.map { it.key }.toSet().size)
    }

    @Test
    fun corGuardadaVoltaIgualEPadraoSeDesconhecida() {
        AppAccent.entries.forEach { assertEquals(it, AppAccent.fromKey(it.key)) }
        assertEquals(AppAccent.INTER, AppAccent.fromKey(null))
        assertEquals(AppAccent.INTER, AppAccent.fromKey("cor-que-nao-existe"))
    }

    @Test
    fun textoDoTopoEscolheOTomQueMaisContrasta() {
        AppAccent.entries.forEach { a ->
            val withWhite = contrastRatio(white, a.brand)
            val withOn = contrastRatio(a.onBrand, a.brand)
            assertTrue("${a.label}: texto do topo deveria ser o de maior contraste", withOn >= withWhite)
            check("${a.label} topo (fim do degradê)", a.onBrand, a.brandDeep, 3.0)
        }
        assertTrue(AppAccent.BB.darkHeaderText && AppAccent.SLAY.darkHeaderText && AppAccent.BEAR.darkHeaderText)
        assertTrue(!AppAccent.NUBANK.darkHeaderText && !AppAccent.INTER.darkHeaderText)
    }

    @Test
    fun coresClarasLegiveisNoTemaClaro() {
        listOf(AppAccent.BB, AppAccent.SLAY, AppAccent.BEAR, AppAccent.PICPAY).forEach { a ->
            check("${a.label} destaque sobre branco", a.light.primary, white, 4.0)
            check("${a.label} texto sobre destaque", a.light.onPrimary, a.light.primary, 4.0)
            check("${a.label} topo (começo do degradê)", a.onBrand, a.brand, 2.9)
        }
    }

    @Test
    fun todasLegiveisNosDoisTemas() {
        AppAccent.entries.forEach { a ->
            check("${a.label} claro: texto no fundo de destaque", a.light.onContainer, a.light.container, 4.5)
            check("${a.label} escuro: texto sobre destaque", a.dark.onPrimary, a.dark.primary, 4.5)
            check("${a.label} escuro: texto no fundo de destaque", a.dark.onContainer, a.dark.container, 4.5)
        }
    }

    @Test
    fun destaquesLegiveisNoFundoDaPropriaCor() {
        AppAccent.entries.forEach { a ->
            val d = a.darkBase.tones
            check("${a.label} escuro: destaque sobre o cartão", a.dark.primary, d.surface, 4.5)
            check("${a.label} escuro: destaque sobre o fundo", a.dark.primary, d.background, 4.5)
            check("${a.label} escuro: destaque sobre o cinza", a.dark.primary, d.surfaceVariant, 4.5)
        }
        val tons = Neutrals.entries.map { "$it claro" to it.light } + DarkBase.entries.map { "$it escuro" to it.tones }
        tons.forEach { (nome, t) ->
            check("$nome: texto no fundo", t.onSurface, t.background, 7.0)
            check("$nome: texto secundário no cartão", t.onSurfaceVariant, t.surface, 4.5)
        }
    }

    @Test
    fun pretoDeCadaCor() {
        listOf(AppAccent.BEAR, AppAccent.NUBANK, AppAccent.PICPAY, AppAccent.UNICLASS).forEach { assertEquals(DarkBase.COOL, it.darkBase) }
        listOf(AppAccent.CASCA, AppAccent.INTER, AppAccent.BB).forEach { assertEquals(DarkBase.WARM, it.darkBase) }
        listOf(AppAccent.SANTANDER, AppAccent.SLAY).forEach { assertEquals(DarkBase.GRAPHITE, it.darkBase) }
        assertEquals(0xFF0E1013, DarkBase.COOL.tones.background)
        assertEquals(0xFF191716, DarkBase.WARM.tones.surface)
        assertEquals(0xFF18181A, DarkBase.GRAPHITE.tones.surface)
    }

    @Test
    fun temaGuardadoVoltaIgual() {
        ThemeMode.entries.forEach { assertEquals(it, ThemeMode.fromKey(it.key)) }
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey(null))
        assertTrue(ThemeMode.DARK.isDark(systemDark = false))
        assertTrue(!ThemeMode.LIGHT.isDark(systemDark = true))
        assertTrue(ThemeMode.SYSTEM.isDark(systemDark = true))
    }
}
