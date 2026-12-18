package com.matheus.patrimonio.ui.theme

/** Tons de destaque de um modo (claro ou escuro), em ARGB. */
class AccentTones(
    val primary: Long,
    val onPrimary: Long,
    val secondary: Long,
    val container: Long,
    val onContainer: Long,
)

/**
 * Cores do app que dá para escolher em Ajustes.
 *
 * [brand] e [brandDeep] pintam o topo, o menu e os botões flutuantes; [onBrand] é o texto em cima deles
 * (escuro nas cores claras: amarelo, rosa e azul bebê). [light] e [dark] são os destaques do tema claro
 * e do escuro: no claro, o primary das cores claras é um tom mais fechado para dar para ler sobre o branco.
 * O fundo de cada uma vem de [neutrals]. Ficam em Long (ARGB) para os testes de contraste rodarem sem Compose.
 */
enum class AppAccent(
    val key: String,
    val label: String,
    val brand: Long,
    val brandDeep: Long,
    val onBrand: Long,
    /** Tom claro do "previsto" nos gráficos, ao lado do primary. */
    val projected: Long,
    val light: AccentTones,
    val dark: AccentTones,
) {
    NUBANK(
        "nubank", "Roxo Nubank",
        brand = 0xFF820AD1, brandDeep = 0xFF5A0794, onBrand = 0xFFFFFFFF, projected = 0xFFC68AF0,
        light = AccentTones(0xFF820AD1, 0xFFFFFFFF, 0xFF5A0794, 0xFFF3E6FC, 0xFF3E0066),
        dark = AccentTones(0xFFC58AF5, 0xFF2E0050, 0xFFDDB8FA, 0xFF4B0A78, 0xFFF1DEFF),
    ),
    INTER(
        "inter", "Laranja Inter",
        brand = 0xFFFF7A00, brandDeep = 0xFFD95F00, onBrand = 0xFFFFFFFF, projected = 0xFFFFB877,
        light = AccentTones(0xFFFF7A00, 0xFFFFFFFF, 0xFFD95F00, 0xFFFFEEDD, 0xFF8A3A00),
        dark = AccentTones(0xFFFF9A3D, 0xFF3D1A00, 0xFFFFC48F, 0xFF5C2800, 0xFFFFE1C7),
    ),
    SANTANDER(
        "santander", "Vermelho Santander",
        brand = 0xFFEC0000, brandDeep = 0xFFB30000, onBrand = 0xFFFFFFFF, projected = 0xFFFF8A80,
        light = AccentTones(0xFFEC0000, 0xFFFFFFFF, 0xFFB30000, 0xFFFFE3E1, 0xFF7A0000),
        dark = AccentTones(0xFFFF6B60, 0xFF3F0000, 0xFFFFB3AD, 0xFF6E0000, 0xFFFFDAD6),
    ),
    BB(
        "bb", "Amarelo BB",
        brand = 0xFFFAE128, brandDeep = 0xFFF2C200, onBrand = 0xFF1A2B5F, projected = 0xFFF2D95C,
        light = AccentTones(0xFF8C6D00, 0xFFFFFFFF, 0xFF6E5600, 0xFFFFF6C2, 0xFF4D3D00),
        dark = AccentTones(0xFFFAE128, 0xFF2B2400, 0xFFFFE97A, 0xFF4D4000, 0xFFFFF3B0),
    ),
    PICPAY(
        "picpay", "Verde PicPay",
        brand = 0xFF17AD52, brandDeep = 0xFF0E8C43, onBrand = 0xFFFFFFFF, projected = 0xFF8BE0AA,
        light = AccentTones(0xFF0F8F45, 0xFFFFFFFF, 0xFF0B7F3A, 0xFFDDF7E6, 0xFF00532A),
        dark = AccentTones(0xFF4BDB82, 0xFF00391A, 0xFF9FEDBB, 0xFF00552B, 0xFFC6F7D7),
    ),
    SLAY(
        "slay", "Rosa claro slay 💅",
        brand = 0xFFFFB3D9, brandDeep = 0xFFF57FB8, onBrand = 0xFF5A0B35, projected = 0xFFFFB3D9,
        light = AccentTones(0xFFC2266F, 0xFFFFFFFF, 0xFF9E1A59, 0xFFFFE4F1, 0xFF6B0E3F),
        dark = AccentTones(0xFFFFA3CF, 0xFF4A0A2C, 0xFFFFC9E2, 0xFF6E1A45, 0xFFFFD9EB),
    ),
    CASCA(
        "casca", "Marrom casca de árvore",
        brand = 0xFF7A5236, brandDeep = 0xFF4E3322, onBrand = 0xFFFFFFFF, projected = 0xFFC49A78,
        light = AccentTones(0xFF7A5236, 0xFFFFFFFF, 0xFF4E3322, 0xFFF3E7DD, 0xFF3B2414),
        dark = AccentTones(0xFFD7A983, 0xFF3A2212, 0xFFE8C9AE, 0xFF5A3B26, 0xFFFBE6D5),
    ),
    BEAR(
        "bear", "Azul bebê future bear 🐻",
        brand = 0xFFA8DAF7, brandDeep = 0xFF6BB9EA, onBrand = 0xFF0B3150, projected = 0xFFA8DAF7,
        light = AccentTones(0xFF2A78AD, 0xFFFFFFFF, 0xFF1D5F8C, 0xFFE1F2FD, 0xFF0B3A5C),
        dark = AccentTones(0xFF9ED3F5, 0xFF08304D, 0xFFC6E6FA, 0xFF164A6E, 0xFFD6EEFD),
    );

    /**
     * Fundo que acompanha a cor, pela teoria das cores: cores quentes e vivas (laranja, vermelho, amarelo
     * e o rosa) ganham um preto frio, do lado oposto do círculo cromático, para o destaque saltar;
     * cores frias (roxo, verde, azul bebê) ganham um preto do mesmo tom, em harmonia análoga;
     * o marrom, que é um tom terroso, fica com o preto quente de antes.
     */
    val neutrals: Neutrals get() = when (this) {
        NUBANK -> Neutrals.VIOLET
        INTER, BB, SLAY, BEAR -> Neutrals.BLUE
        SANTANDER -> Neutrals.SLATE
        PICPAY -> Neutrals.PINE
        CASCA -> Neutrals.WARM
    }

    /** Texto escuro no topo: a barra de status também precisa de ícones escuros. */
    val darkHeaderText: Boolean get() = relativeLuminance(onBrand) < 0.5

    companion object {
        /** Cor de quem nunca escolheu: o laranja que o app já usava. */
        val DEFAULT = INTER

        fun fromKey(key: String?): AppAccent = entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

/** Fundos, superfícies e textos neutros de um modo, em ARGB. */
class NeutralTones(
    val background: Long,
    val surface: Long,
    val surfaceVariant: Long,
    val outline: Long,
    val onSurface: Long,
    val onSurfaceVariant: Long,
)

/** Família de neutros (o "preto" do tema escuro e o branco levemente tingido do claro). */
enum class Neutrals(val light: NeutralTones, val dark: NeutralTones) {
    /** Puxado para o marrom: o de antes. */
    WARM(
        light = NeutralTones(0xFFF8F6F4, 0xFFFFFFFF, 0xFFF4EFEA, 0xFFE8E0D8, 0xFF1E1B19, 0xFF766D66),
        dark = NeutralTones(0xFF131110, 0xFF1F1C1A, 0xFF2D2926, 0xFF403A36, 0xFFF0ECE9, 0xFFBCB2AA),
    ),
    /** Puxado para o azul-marinho. */
    BLUE(
        light = NeutralTones(0xFFF5F7FA, 0xFFFFFFFF, 0xFFEDF1F6, 0xFFDCE3EC, 0xFF161A22, 0xFF636C7C),
        dark = NeutralTones(0xFF0D1118, 0xFF171C25, 0xFF232A36, 0xFF363E4C, 0xFFECF0F6, 0xFFA7B1C2),
    ),
    /** Puxado para o violeta, bem de leve. */
    VIOLET(
        light = NeutralTones(0xFFF7F5FA, 0xFFFFFFFF, 0xFFF0ECF6, 0xFFE2DCEC, 0xFF1B1722, 0xFF6C6578),
        dark = NeutralTones(0xFF110E17, 0xFF1B1724, 0xFF282334, 0xFF3B3449, 0xFFF0ECF6, 0xFFB6ADC6),
    ),
    /** Ardósia puxada para o azul-esverdeado, o oposto do vermelho. */
    SLATE(
        light = NeutralTones(0xFFF4F7F7, 0xFFFFFFFF, 0xFFECF1F2, 0xFFDAE3E4, 0xFF151B1C, 0xFF5F6D70),
        dark = NeutralTones(0xFF0D1315, 0xFF172022, 0xFF232D30, 0xFF364245, 0xFFEAF1F2, 0xFFA5B4B7),
    ),
    /** Verde-pinheiro bem escuro, do mesmo tom do verde. */
    PINE(
        light = NeutralTones(0xFFF4F7F5, 0xFFFFFFFF, 0xFFECF2EE, 0xFFDAE4DE, 0xFF151C18, 0xFF5F6E66),
        dark = NeutralTones(0xFF0C1310, 0xFF161F1B, 0xFF222D28, 0xFF34423B, 0xFFEBF2EE, 0xFFA6B6AE),
    ),
}

/** Tema claro, escuro ou o que o celular estiver usando. */
enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("sistema", "Seguir o celular"),
    LIGHT("claro", "Claro"),
    DARK("escuro", "Escuro");

    fun isDark(systemDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemDark
        LIGHT -> false
        DARK -> true
    }

    companion object {
        val DEFAULT = SYSTEM

        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

/** Luminância relativa (WCAG) de uma cor ARGB. */
fun relativeLuminance(argb: Long): Double {
    fun channel(shift: Int): Double {
        val c = ((argb shr shift) and 0xFF) / 255.0
        return if (c <= 0.04045) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
    }
    return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
}

/** Contraste WCAG entre duas cores ARGB (1 a 21). */
fun contrastRatio(a: Long, b: Long): Double {
    val la = relativeLuminance(a)
    val lb = relativeLuminance(b)
    return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
}
