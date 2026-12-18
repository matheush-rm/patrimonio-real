package com.matheus.patrimonio.ui.components

import androidx.compose.runtime.Composable

/**
 * Botão "Colar" para pôr no fim de um campo de texto.
 *
 * No Android colar já funciona pelo próprio campo (segurar → Colar), então aqui não há botão.
 * A versão web (pasta web/) troca este arquivo por um que mostra o botão, porque no navegador
 * os campos não têm o menu de colar.
 */
fun pasteButton(onPaste: (String) -> Unit): (@Composable () -> Unit)? = null
