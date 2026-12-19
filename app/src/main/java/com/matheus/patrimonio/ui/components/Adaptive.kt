package com.matheus.patrimonio.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Telas largas (computador, tablet deitado). Em celular nada daqui muda o desenho.

/** Largura máxima do conteúdo das abas. */
val WIDE_CONTENT = 1120.dp

/** Largura máxima de uma coluna só: formulários, listas e textos. */
val READABLE_CONTENT = 720.dp

/** A partir desta largura os cartões ficam em duas colunas. */
private val TWO_COLUMNS_FROM = 840.dp

/** Espaço lateral que cada cartão já traz (ver SectionCard). */
private val CARD_SIDE = 16.dp

/** Ocupa a largura toda até [max]; daí em diante fica centralizado. */
fun Modifier.contentWidth(max: Dp = WIDE_CONTENT): Modifier =
    fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = max).fillMaxWidth()

/** Em que coluna cada cartão ficou. Só a medição lê e escreve, por isso não é estado do Compose. */
private class ColumnPlan { var sides = IntArray(0) }

/**
 * Cartões empilhados no celular e em duas colunas em tela larga, cada um na coluna mais curta.
 * A escolha só é refeita se a quantidade de cartões mudar: expandir um cartão não faz os outros trocarem de lado.
 */
@Composable
fun CardColumns(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val plan = remember { ColumnPlan() }
    Layout(content, modifier.contentWidth()) { measurables, constraints ->
        val width = constraints.maxWidth
        val two = width >= TWO_COLUMNS_FROM.roundToPx() && measurables.size > 1
        // As colunas se sobrepõem na margem dos cartões, para o vão do meio não ficar dobrado
        val colW = if (two) (width + CARD_SIDE.roundToPx()) / 2 else width
        val cards = measurables.map { it.measure(Constraints.fixedWidth(colW)) }
        val heights = IntArray(2)
        if (two && plan.sides.size != cards.size) {
            plan.sides = IntArray(cards.size) { i ->
                val side = if (heights[1] < heights[0]) 1 else 0
                heights[side] += cards[i].height
                side
            }
            heights.fill(0)
        }
        val ys = IntArray(cards.size) { i ->
            val side = if (two) plan.sides[i] else 0
            heights[side].also { heights[side] += cards[i].height }
        }
        layout(width, maxOf(heights[0], heights[1])) {
            cards.forEachIndexed { i, c -> c.place(if (two && plan.sides[i] == 1) width - colW else 0, ys[i]) }
        }
    }
}
