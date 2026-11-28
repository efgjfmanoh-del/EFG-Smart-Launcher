package br.efg.engine

import java.text.Normalizer
import java.util.Locale

enum class Category(val label: String) {
    GAMES("Jogos"), ENTERTAINMENT("Entretenimento"), SOCIAL("Redes sociais"), FINANCE("Finanças"),
    MUSIC("Música"), DEVELOPMENT("Desenvolvimento"), TOOLS("Ferramentas"), SHOPPING("Compras"),
    SYSTEM("Sistema"), EFG("Projetos EFG"), PRODUCTIVITY("Produtividade"), NEWS("Notícias"), TRAVEL("Mobilidade"), REVIEW("Revisar")
}
data class InstalledApp(val packageId: String, val label: String, val androidCategory: Int = -1, val system: Boolean = false)
data class Classified(val app: InstalledApp, val category: Category, val reason: String)
object Organizer {
    private val known = mapOf(
        "com.google.android.youtube" to Category.ENTERTAINMENT, "com.netflix.mediaclient" to Category.ENTERTAINMENT,
        "com.spotify.music" to Category.MUSIC, "com.whatsapp" to Category.SOCIAL, "com.instagram.android" to Category.SOCIAL,
        "com.zhiliaoapp.musically" to Category.SOCIAL, "com.github.android" to Category.DEVELOPMENT,
        "com.nu.production" to Category.FINANCE, "com.mercadolibre" to Category.SHOPPING,
        "com.android.settings" to Category.SYSTEM, "com.google.android.apps.maps" to Category.TRAVEL,
        "com.discord" to Category.SOCIAL, "org.telegram.messenger" to Category.SOCIAL,
        "com.roblox.client" to Category.GAMES, "com.google.android.gm" to Category.PRODUCTIVITY
    )
    fun normalize(value: String): String = Normalizer.normalize(value, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").lowercase(Locale.ROOT)
    fun classify(app: InstalledApp, overrides: Map<String, Category> = emptyMap()): Classified {
        fun result(c: Category, reason: String) = Classified(app, c, reason)
        overrides[app.packageId]?.let { return result(it, "Escolha manual") }
        known[app.packageId]?.let { return result(it, "Pacote conhecido") }
        val label = normalize(app.label)
        if (app.packageId.startsWith("br.efg.") || Regex("\\b(lyriclab|colheita vitural|efg studio|efg beatmaker|efg dev center|efg smart launcher|vertice x|raizania|word creator)\\b").containsMatchIn(label)) return result(Category.EFG, "Identidade EFG")
        val metadata = when(app.androidCategory) {
            0 -> Category.GAMES; 1 -> Category.MUSIC; 2 -> Category.ENTERTAINMENT; 3 -> Category.ENTERTAINMENT
            4 -> Category.SOCIAL; 5 -> Category.NEWS; 6 -> Category.TRAVEL; 7 -> Category.PRODUCTIVITY; 8 -> Category.TOOLS
            else -> null
        }
        metadata?.let { return result(it, "Categoria declarada pelo aplicativo") }
        if (app.system) return result(Category.SYSTEM, "Aplicativo de sistema")
        val rules = listOf(
            Category.FINANCE to "\\b(banco|bank|carteira digital|internet banking)\\b",
            Category.GAMES to "\\b(jogos?|games?)\\b", Category.MUSIC to "\\b(musica|music|metronomo)\\b",
            Category.SHOPPING to "\\b(compras|shopping|loja)\\b", Category.TOOLS to "\\b(calculadora|calculator|lanterna|relogio)\\b",
            Category.DEVELOPMENT to "\\b(github|terminal|code editor)\\b", Category.ENTERTAINMENT to "\\b(streaming|filmes|series)\\b"
        )
        val matches = rules.filter { Regex(it.second).containsMatchIn(label) }
        return if (matches.size == 1) result(matches.first().first, "Indício no nome; revise se necessário") else result(Category.REVIEW, "Categoria não confirmada")
    }
    fun organize(apps: List<InstalledApp>, overrides: Map<String, Category> = emptyMap()): List<Classified> =
        apps.distinctBy { it.packageId }.map { classify(it, overrides) }
            .sortedWith(compareBy<Classified> { it.category.ordinal }.thenBy { normalize(it.app.label) }.thenBy { it.app.packageId })
}
