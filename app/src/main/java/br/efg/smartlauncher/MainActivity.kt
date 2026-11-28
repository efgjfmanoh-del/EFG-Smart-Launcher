package br.efg.smartlauncher

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import br.efg.engine.*
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    private val prefs by lazy { getSharedPreferences("organizer_v1", MODE_PRIVATE) }
    private var apps by mutableStateOf(emptyList<InstalledApp>())
    private var applied by mutableStateOf(emptyMap<String, Category>())
    private var overrides by mutableStateOf(emptyMap<String, Category>())
    private var auto by mutableStateOf(false)
    private var classic by mutableStateOf(false)
    private var canUndo by mutableStateOf(false)
    private var status by mutableStateOf("")
    private fun readMap(raw: String?): Map<String, Category> = runCatching {
        val json = JSONObject(raw ?: "{}"); json.keys().asSequence().mapNotNull { key ->
            runCatching { key to Category.valueOf(json.getString(key)) }.getOrNull()
        }.toMap()
    }.getOrDefault(emptyMap())
    private fun encode(map: Map<String, Category>) = JSONObject(map.mapValues { it.value.name }).toString()
    private fun snapshot() = Organizer.organize(apps, overrides).associate { it.app.packageId to it.category }
    private fun refresh() {
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        apps = packageManager.queryIntentActivities(launcherIntent, 0).mapNotNull { info ->
            runCatching {
                val ai = info.activityInfo.applicationInfo
                if (ai.packageName == packageName) null else InstalledApp(ai.packageName, info.loadLabel(packageManager).toString(), ai.category, ai.flags and ApplicationInfo.FLAG_SYSTEM != 0)
            }.getOrNull()
        }.distinctBy { it.packageId }
        if (auto && prefs.contains("applied")) {
            val next = snapshot()
            if (next != applied) {
                // Retain the previous manual checkpoint; automatic refresh never destroys it.
                applied = next; prefs.edit().putString("applied", encode(next)).apply()
                status = "Categorias atualizadas nesta central."
            }
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        overrides = readMap(prefs.getString("overrides", null)); applied = readMap(prefs.getString("applied", null))
        auto = prefs.getBoolean("auto", false); classic = prefs.getBoolean("classic", false)
        canUndo = prefs.contains("undoApplied")
        enableEdgeToEdge(); refresh(); setContent { Screen() }
    }
    override fun onResume() { super.onResume(); refresh() }
    private fun applyPlan(draft: Map<String, Category>) {
        val next = Organizer.organize(apps, draft).associate { it.app.packageId to it.category }
        prefs.edit().putString("undoApplied", encode(applied)).putString("undoOverrides", encode(overrides))
            .putString("applied", encode(next)).putString("overrides", encode(draft)).apply()
        applied = next; overrides = draft; canUndo = true; status = "Organização salva na central EFG."
    }
    private fun undo() {
        if (!canUndo) return
        val oldApplied = readMap(prefs.getString("undoApplied", null)); val oldOverrides = readMap(prefs.getString("undoOverrides", null))
        prefs.edit().putString("applied", encode(oldApplied)).putString("overrides", encode(oldOverrides))
            .putBoolean("auto", false).remove("undoApplied").remove("undoOverrides").apply()
        auto = false; applied = oldApplied; overrides = oldOverrides; canUndo = false; status = "Organização anterior restaurada; atualização automática pausada."
    }
    @Composable private fun Screen() {
        val colors = if (classic) lightColorScheme(primary = Color(0xFF335BA0)) else darkColorScheme(primary = Color(0xFF76DAE8), background = Color(0xFF10151E), surface = Color(0xFF202A39))
        MaterialTheme(colorScheme = colors) {
            var draft by remember { mutableStateOf(overrides) }
            var query by remember { mutableStateOf("") }
            var preview by remember { mutableStateOf(true) }
            var selected by remember { mutableStateOf<Classified?>(null) }
            var confirm by remember { mutableStateOf(false) }
            val planned = remember(apps, draft) { Organizer.organize(apps, draft) }
            val visible = if (preview) planned else planned.mapNotNull { c -> applied[c.app.packageId]?.let { c.copy(category = it, reason = "Organização salva") } }
            val filtered = visible.filter { Organizer.normalize(it.app.label).contains(Organizer.normalize(query)) || Organizer.normalize(it.category.label).contains(Organizer.normalize(query)) }
            val grouped = filtered.groupBy { it.category }.toSortedMap(compareBy { it.ordinal })
            Scaffold { padding ->
                LazyColumn(Modifier.fillMaxSize().padding(padding).background(colors.background), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item { Text("EFG SMART", color = colors.primary, style = MaterialTheme.typography.labelLarge); Text("Organização inteligente", style = MaterialTheme.typography.headlineMedium); Text("Central de classificação • versão de desenvolvimento", style = MaterialTheme.typography.bodySmall) }
                    item { Card { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("${apps.size} aplicativos  •  ${planned.count { it.category == Category.REVIEW }} para revisar", style = MaterialTheme.typography.titleMedium)
                        Text("A organização é compartilhada com a tela inicial EFG. A tela original do POCO permanece intacta.")
                        Button({ startActivity(Intent(this@MainActivity, HomeActivity::class.java)) }, Modifier.fillMaxWidth()) { Text("Abrir tela inicial EFG") }
                        Row(verticalAlignment = Alignment.CenterVertically) { Text("Atualizar categorias ao abrir", Modifier.weight(1f)); Switch(auto, { auto = it; prefs.edit().putBoolean("auto", it).apply(); if (it) refresh() }) }
                        Row(verticalAlignment = Alignment.CenterVertically) { Text("Tema claro (Classic)", Modifier.weight(1f)); Switch(classic, { classic = it; prefs.edit().putBoolean("classic", it).apply() }) }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { OutlinedButton({ refresh() }, Modifier.weight(1f)) { Text("Atualizar") }; Button({ confirm = true }, Modifier.weight(1f)) { Text("Aplicar") } }
                        if (canUndo) TextButton({ undo(); draft = overrides; preview = false }) { Text("Desfazer última aplicação") }
                        if (status.isNotBlank()) Text(status, color = colors.primary)
                    } } }
                    item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { FilterChip(preview, { preview = true }, { Text("Prévia") }); FilterChip(!preview, { preview = false }, { Text("Salvo (${applied.size})") }) } }
                    item { OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text("Buscar app ou categoria") }, singleLine = true) }
                    if (grouped.isEmpty()) item { Text("Nenhum aplicativo nesta visualização.") }
                    grouped.forEach { (category, entries) ->
                        item(key = "cat-${category.name}") { Text("${category.label} (${entries.size})", style = MaterialTheme.typography.titleMedium, color = colors.primary) }
                        items(entries, key = { it.app.packageId }) { c -> Card(shape = RoundedCornerShape(14.dp)) { Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) { Text(c.app.label, style = MaterialTheme.typography.titleSmall); Text(c.reason, style = MaterialTheme.typography.bodySmall) }
                            if (preview) TextButton({ selected = c }) { Text("Mover") }
                            else TextButton({ val intent = packageManager.getLaunchIntentForPackage(c.app.packageId); if (intent != null) runCatching { startActivity(intent) }.onFailure { status = "Não foi possível abrir o aplicativo." } else status = "Aplicativo indisponível." }) { Text("Abrir") }
                        } } }
                    }
                }
            }
            selected?.let { c -> AlertDialog(onDismissRequest = { selected = null }, title = { Text("Categoria de ${c.app.label}") }, text = { LazyColumn(Modifier.heightIn(max = 360.dp)) { items(Category.entries) { cat -> TextButton({ draft = draft + (c.app.packageId to cat); selected = null }) { Text(cat.label) } }; item { TextButton({ draft = draft - c.app.packageId; selected = null }) { Text("Usar classificação automática") } } } }, confirmButton = { TextButton({ selected = null }) { Text("Fechar") } }) }
            if (confirm) AlertDialog(onDismissRequest = { confirm = false }, title = { Text("Salvar organização?") }, text = { Text("As categorias serão aplicadas na central e na tela inicial EFG. A tela original permanece intacta.") }, confirmButton = { Button({ applyPlan(draft); preview = false; confirm = false }) { Text("Salvar") } }, dismissButton = { TextButton({ confirm = false }) { Text("Cancelar") } })
        }
    }
}
