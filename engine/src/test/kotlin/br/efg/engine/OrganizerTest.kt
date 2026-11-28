package br.efg.engine
import kotlin.test.*
class OrganizerTest {
    @Test fun ecosystemByLabel() { for (label in listOf("EFG Studio Lab", "Vertice X QA", "Word Creator", "EFG BeatMaker Lab")) assertEquals(Category.EFG, Organizer.classify(InstalledApp("other.app", label, 0)).category) }
    @Test fun knownApps() { assertEquals(Category.ENTERTAINMENT, Organizer.classify(InstalledApp("com.google.android.youtube", "YouTube", system=true)).category) }
    @Test fun metadata() { assertEquals(Category.GAMES, Organizer.classify(InstalledApp("a", "Arena", 0)).category) }
    @Test fun unknown() { assertEquals(Category.REVIEW, Organizer.classify(InstalledApp("a", "???")).category) }
    @Test fun ambiguous() { assertEquals(Category.REVIEW, Organizer.classify(InstalledApp("a", "Banco Games")).category) }
    @Test fun normalized() { assertEquals(Category.MUSIC, Organizer.classify(InstalledApp("a", "Música")).category) }
    @Test fun plural() { assertEquals(Category.GAMES, Organizer.classify(InstalledApp("a", "Jogos Online")).category) }
    @Test fun manualWins() { assertEquals(Category.TOOLS, Organizer.classify(InstalledApp("com.roblox.client", "Roblox"), mapOf("com.roblox.client" to Category.TOOLS)).category) }
    @Test fun deduplicates() { val a = InstalledApp("a", "Arena"); assertEquals(1, Organizer.organize(listOf(a,a)).size) }
    @Test fun stableOrder() { val a = InstalledApp("a", "Z"); val b = InstalledApp("b", "A"); assertEquals(Organizer.organize(listOf(a,b)), Organizer.organize(listOf(b,a))) }
    @Test fun newsMetadata() { assertEquals(Category.NEWS, Organizer.classify(InstalledApp("a", "Notícias", 5)).category) }
}
