import br.efg.engine.*
fun main() {
    fun app(id: String, name: String, category: Int = -1, system: Boolean = false) = InstalledApp(id, name, category, system)
    val cases = listOf(
        app("com.roblox.client", "Roblox") to Category.GAMES,
        app("com.google.android.youtube", "YouTube", system = true) to Category.ENTERTAINMENT,
        app("com.spotify.music", "Spotify") to Category.MUSIC,
        app("test.a", "Arena", 0) to Category.GAMES,
        app("test.b", "Banco Digital") to Category.FINANCE,
        app("test.c", "Música") to Category.MUSIC,
        app("test.d", "Desconhecido") to Category.REVIEW,
        app("test.e", "Banco Games") to Category.REVIEW,
        app("test.f", "Config", system = true) to Category.SYSTEM,
        app("br.efg.demo", "Demo") to Category.EFG,
        app("test.g", "Jogos Online Plus") to Category.GAMES
    )
    cases.forEach { (a, c) -> check(Organizer.classify(a).category == c) { a.toString() } }
    val a = cases.first().first
    check(Organizer.classify(a, mapOf(a.packageId to Category.SOCIAL)).category == Category.SOCIAL)
    check(Organizer.organize(listOf(a, a)).size == 1)
    check(Organizer.organize(cases.map { it.first }) == Organizer.organize(cases.reversed().map { it.first }))
    println("14 verificações aprovadas (motor Kotlin/JVM)")
}
