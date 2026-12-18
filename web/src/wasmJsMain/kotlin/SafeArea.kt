package com.matheus.patrimonio.web

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// No navegador, WindowInsets.statusBars e navigationBars do Compose valem zero. No iPhone, com o
// site na Tela de Início, a página vai até o topo, embaixo da barra de horas, e até embaixo, sobre
// a barrinha de voltar ao início. Aqui lemos essas margens do próprio navegador
// (env(safe-area-inset-*)) e as telas do app usam estas versões de statusBarsPadding e
// navigationBarsPadding (o build troca os imports na cópia das telas; ver web/build.gradle.kts).

@JsFun("""(cb) => {
  const probe = document.createElement('div');
  probe.style.cssText = 'position:fixed;top:0;left:0;width:0;height:0;visibility:hidden;pointer-events:none;' +
    'padding-top:env(safe-area-inset-top);padding-bottom:env(safe-area-inset-bottom)';
  document.body.appendChild(probe);
  const read = () => {
    const s = getComputedStyle(probe);
    cb(parseFloat(s.paddingTop) || 0, parseFloat(s.paddingBottom) || 0);
  };
  read();
  window.addEventListener('resize', read);
  window.addEventListener('orientationchange', () => setTimeout(read, 300));
}""")
private external fun watchSafeArea(onChange: (Double, Double) -> Unit)

object SafeArea {
    var top: Dp by mutableStateOf(0.dp)
        private set
    var bottom: Dp by mutableStateOf(0.dp)
        private set

    fun start() {
        // 1 dp do Compose no navegador = 1 px do CSS.
        watchSafeArea { t, b ->
            top = t.toFloat().dp
            bottom = b.toFloat().dp
        }
    }
}

fun Modifier.statusBarsPadding(): Modifier = this.padding(top = SafeArea.top)

fun Modifier.navigationBarsPadding(): Modifier = this.padding(bottom = SafeArea.bottom)
