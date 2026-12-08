package ru.mdview.html

import ru.mdview.app.Resources
import ru.mdview.core.MarkdownDocument
import ru.mdview.core.RenderedDocument
import ru.mdview.core.TocEntry
import ru.mdview.core.ViewOptions
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Собирает готовую страницу из шаблона, тела документа и оглавления.
 *
 * Шаблон — ресурс mdview/page.html, а не строка в коде: вёрстку правят чаще, чем логику,
 * и в файле её видно целиком. Подстановка простая и буквальная — @@ТОКЕН@@, без шаблонизатора:
 * в теле markdown могут встречаться фигурные скобки, а @@-маркеры там не встречаются.
 */
class PageComposer {

    fun compose(
        document: MarkdownDocument,
        rendered: RenderedDocument,
        options: ViewOptions,
    ): String =
        Resources.read(PageAssets.resourcePath(PAGE_TEMPLATE))
            .replace(TOKEN_TITLE, escapeHtml(document.title))
            .replace(TOKEN_TITLE_BLOCK, titleBlock(document, rendered))
            .replace(TOKEN_THEME, options.theme.name.lowercase())
            .replace(TOKEN_FONT_SCALE, options.fontScale.toString())
            .replace(TOKEN_MAX_WIDTH, widthToken(options.maxWidthCh))
            .replace(TOKEN_LAYOUT_CLASS, if (options.showToc) "" else "md-no-toc")
            .replace(TOKEN_TOC, tocHtml(rendered.toc))
            .replace(TOKEN_BODY, rendered.bodyHtml)
            .replace(TOKEN_PATH, escapeHtml(document.path.toString()))
            .replace(TOKEN_STATS, statsText(rendered))
            .replace(TOKEN_GENERATED, LocalDateTime.now().format(TIMESTAMP))

    /** Без ограничения в css — none, иначе ширина колонки в знаках «ш» (ch). */
    private fun widthToken(maxWidthCh: Int): String =
        if (maxWidthCh == ViewOptions.FULL_WIDTH) "none" else "${maxWidthCh}ch"

    /**
     * Заголовок в шапке нужен, только если в самом файле его нет: файл почти всегда
     * начинается с заголовка с тем же текстом, и два одинаковых заголовка подряд — просто шум.
     * Путь и счётчики в шапке остаются в любом случае.
     */
    private fun titleBlock(document: MarkdownDocument, rendered: RenderedDocument): String {
        val first = rendered.toc.firstOrNull()

        if (!rendered.startsFromHeading || first == null) return titleTag(document)
        if (!sameText(first.text, document.title)) return titleTag(document)

        return ""
    }

    private fun titleTag(document: MarkdownDocument): String =
        """<h1 class="md-doc-title">${escapeHtml(document.title)}</h1>"""

    private fun sameText(first: String, second: String): Boolean =
        first.trim().replace(WHITESPACE, " ")
            .equals(second.trim().replace(WHITESPACE, " "), ignoreCase = true)

    /**
     * Оглавление из плоского списка заголовков. Уровень может прыгать (h2 → h5),
     * поэтому вложенность считаем по стеку открытых уровней, а не по чётной вложенности.
     */
    private fun tocHtml(entries: List<TocEntry>): String {
        if (entries.isEmpty()) return """<p class="md-toc-empty">Заголовков нет</p>"""

        val html = StringBuilder("<ul class=\"md-toc-list\">")
        val openLevels = ArrayDeque<Int>()

        for (entry in entries) {
            while (openLevels.isNotEmpty() && openLevels.last() > entry.level) {
                html.append("</li></ul>")
                openLevels.removeLast()
            }

            if (openLevels.isEmpty() || openLevels.last() < entry.level) {
                if (openLevels.isNotEmpty()) html.append("<ul class=\"md-toc-list md-toc-sub\">")
                openLevels.add(entry.level)
            } else {
                html.append("</li>")
            }

            html
                .append("<li class=\"md-toc-item md-toc-level-").append(entry.level).append("\">")
                .append("<a href=\"#").append(entry.anchor).append("\">")
                .append(escapeHtml(entry.text))
                .append("</a>")
        }

        while (openLevels.isNotEmpty()) {
            html.append("</li></ul>")
            openLevels.removeLast()
        }

        return html.toString()
    }

    private fun statsText(rendered: RenderedDocument): String {
        val stats = rendered.stats
        val parts = buildList {
            if (stats.headings > 0) add("${stats.headings} заголовков")
            add("${stats.words} слов")
            add("≈${stats.readingMinutes} мин чтения")
        }
        return parts.joinToString(" · ")
    }

    private fun escapeHtml(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    private companion object {
        const val PAGE_TEMPLATE = "page.html"

        const val TOKEN_TITLE = "@@TITLE@@"
        const val TOKEN_TITLE_BLOCK = "@@TITLE_BLOCK@@"
        const val TOKEN_THEME = "@@THEME@@"
        const val TOKEN_FONT_SCALE = "@@FONT_SCALE@@"
        const val TOKEN_MAX_WIDTH = "@@MAX_WIDTH@@"
        const val TOKEN_LAYOUT_CLASS = "@@LAYOUT_CLASS@@"
        const val TOKEN_TOC = "@@TOC@@"
        const val TOKEN_BODY = "@@BODY@@"
        const val TOKEN_PATH = "@@PATH@@"
        const val TOKEN_STATS = "@@STATS@@"
        const val TOKEN_GENERATED = "@@GENERATED@@"

        val TIMESTAMP = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
        val WHITESPACE = Regex("\\s+")
    }
}
