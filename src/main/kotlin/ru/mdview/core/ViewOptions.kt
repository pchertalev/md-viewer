package ru.mdview.core

/** Тема оформления страницы. AUTO берёт системную настройку Windows. */
enum class Theme {
    LIGHT,
    DARK,
    AUTO,
    ;

    companion object {
        fun fromId(id: String?): Theme =
            entries.firstOrNull { it.name.equals(id, ignoreCase = true) } ?: AUTO
    }
}

/**
 * Как понимать перевод строки внутри абзаца.
 *
 * По CommonMark это просто пробел: абзацы разделяются пустой строкой, а текст в файле
 * перенесён по колонке. Когда же автор пишет одну мысль на строку, абзац из таких строк
 * склеивается в одну простыню, и раздел читается сплошным текстом.
 */
enum class SoftBreaks {
    /** Переносим по строкам файла там, где строки длинные — то есть где текст не перенесён по колонке. */
    AUTO,

    /** Перевод строки в файле всегда даёт новую строку на странице. */
    SOURCE,

    /** Как в CommonMark: перевод строки — обычный пробел, текст переносится по ширине окна. */
    WRAPPED,
    ;

    companion object {
        fun fromId(id: String?): SoftBreaks =
            entries.firstOrNull { it.name.equals(id, ignoreCase = true) } ?: AUTO
    }
}

/**
 * Настройки просмотра. Меняются в окне и не влияют на сам markdown — файл при этом
 * остаётся нетронутым, меняется только сгенерированная страница.
 */
data class ViewOptions(
    val theme: Theme = Theme.AUTO,
    val fontScale: Double = 1.0,
    val maxWidthCh: Int = FULL_WIDTH,
    val showToc: Boolean = true,
    val softBreaks: SoftBreaks = SoftBreaks.AUTO,
) {
    init {
        require(fontScale in MIN_SCALE..MAX_SCALE) { "Масштаб шрифта вне диапазона: $fontScale" }
        require(maxWidthCh == FULL_WIDTH || maxWidthCh in MIN_WIDTH..MAX_WIDTH) {
            "Ширина текста вне диапазона: $maxWidthCh"
        }
    }

    companion object {
        const val MIN_SCALE = 0.6
        const val MAX_SCALE = 2.4

        const val MIN_WIDTH = 40
        const val MAX_WIDTH = 200

        /** Без ограничения: на широком окне узкая колонка выглядит пустой. */
        const val FULL_WIDTH = 0

        /** Порядок переключения ширины в меню. */
        val WIDTH_PRESETS = listOf(FULL_WIDTH, 84, 120)
    }
}
