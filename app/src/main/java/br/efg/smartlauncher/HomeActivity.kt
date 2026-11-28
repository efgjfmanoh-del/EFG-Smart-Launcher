package br.efg.smartlauncher

import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import br.efg.engine.*
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

class HomeActivity : ComponentActivity() {
    private val prefs by lazy { getSharedPreferences("organizer_v1", MODE_PRIVATE) }
    private var entries by mutableStateOf(emptyList<Classified>())
    private var icons by mutableStateOf(emptyMap<String, ImageBitmap>())
    private var defaultHome by mutableStateOf(false)
    private var theme by mutableStateOf("Esmeralda")
    private var wallpaper by mutableStateOf(false)
    private var message by mutableStateOf("")
    private fun isHome(): Boolean = if (Build.VERSION.SDK_INT >= 29) {
        getSystemService(RoleManager::class.java)?.isRoleHeld(RoleManager.ROLE_HOME) == true
    } else {
        packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)?.activityInfo?.packageName == packageName
    }
    private fun requestHome() {
        if (Build.VERSION.SDK_INT >= 29) {
            val manager = getSystemService(RoleManager::class.java)
            if (manager != null && manager.isRoleAvailable(RoleManager.ROLE_HOME) && !manager.isRoleHeld(RoleManager.ROLE_HOME)) {
                if (runCatching { startActivityForResult(manager.createRequestRoleIntent(RoleManager.ROLE_HOME), 41) }.isSuccess) return
            }
        }
        runCatching { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }.onFailure { message = "Escolha o EFG nas configurações de apps padrão." }
    }
    private fun refresh() {
        defaultHome = isHome()
        val overrides = runCatching {
            val obj = JSONObject(prefs.getString("overrides", "{}") ?: "{}")
            obj.keys().asSequence().mapNotNull { key -> runCatching { key to Category.valueOf(obj.getString(key)) }.getOrNull() }.toMap()
        }.getOrDefault(emptyMap())
        val discovered = packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .filter { it.activityInfo.packageName != packageName }.distinctBy { it.activityInfo.packageName }
        entries = Organizer.organize(discovered.map {
            val ai = it.activityInfo.applicationInfo
            InstalledApp(ai.packageName, it.loadLabel(packageManager).toString(), ai.category, ai.flags and ApplicationInfo.FLAG_SYSTEM != 0)
        }, overrides)
        val cache = icons.toMutableMap()
        val installed = entries.map { it.app.packageId }.toSet()
        cache.keys.retainAll(installed)
        discovered.forEach { info ->
            val id = info.activityInfo.packageName
            if (!cache.containsKey(id)) runCatching {
                val drawable = info.loadIcon(packageManager)
                val bitmap = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
                drawable.setBounds(0, 0, 96, 96)
                drawable.draw(Canvas(bitmap))
                cache[id] = bitmap.asImageBitmap()
            }
        }
        icons = cache
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        theme = prefs.getString("home_theme", "Esmeralda") ?: "Esmeralda"
        wallpaper = prefs.getBoolean("home_wallpaper", false)
        enableEdgeToEdge()
        setContent { Home() }
    }
    override fun onResume() { super.onResume(); refresh() }
    private fun launch(app: Classified) {
        val intent = packageManager.getLaunchIntentForPackage(app.app.packageId)
        if (intent == null || runCatching { startActivity(intent) }.isFailure) message = "Não foi possível abrir ${app.app.label}."
    }
    @Composable private fun AppIcon(app: Classified, size: Int = 44) {
        val image = icons[app.app.packageId]
        if (image != null) Image(image, contentDescription = null, modifier = Modifier.size(size.dp))
        else Box(Modifier.size(size.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Text(app.app.label.take(1).uppercase())
        }
    }
    @Composable private fun AppTile(app: Classified, open: () -> Unit) {
        Column(Modifier.fillMaxWidth().clickable(onClick = open).padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            AppIcon(app)
            Spacer(Modifier.height(5.dp))
            Text(app.app.label, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        }
    }
    @Composable private fun Home() {
        val accents = linkedMapOf("Esmeralda" to Color(0xFF54E7A1), "Safira" to Color(0xFF63B9FF), "Fênix" to Color(0xFFFF6975), "Girassol" to Color(0xFFFFD15B), "Obsidiana" to Color(0xFFC4CFDD))
        val backgrounds = mapOf("Esmeralda" to Color(0xFF081B16), "Safira" to Color(0xFF0B1C32), "Fênix" to Color(0xFF300F18), "Girassol" to Color(0xFF302710), "Obsidiana" to Color(0xFF14171C))
        val accent = accents[theme] ?: accents.values.first()
        val bg = backgrounds[theme] ?: backgrounds.values.first()
        val colors = darkColorScheme(primary = accent, background = bg, surface = Color(0xFF172A25), surfaceVariant = Color(0xFF263B35))
        MaterialTheme(colorScheme = colors) {
            var query by remember { mutableStateOf("") }
            var folder by remember { mutableStateOf<Category?>(null) }
            var settings by remember { mutableStateOf(false) }
            var now by remember { mutableStateOf(Date()) }
            LaunchedEffect(Unit) { while (true) { delay(15000); now = Date() } }
            val groups = remember(entries) { entries.groupBy { it.category } }
            val efg = groups[Category.EFG].orEmpty()
            val filtered = remember(entries, query) { entries.filter { Organizer.normalize(it.app.label).contains(Organizer.normalize(query.trim())) } }
            BackHandler(enabled = defaultHome || query.isNotEmpty() || folder != null || settings) {
                when { settings -> settings = false; folder != null -> folder = null; query.isNotEmpty() -> query = ""; else -> Unit }
            }
            Column(Modifier.fillMaxSize().background(if (wallpaper) bg.copy(alpha = .70f) else bg).safeDrawingPadding().padding(horizontal = 14.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("EFG  /  " + theme.uppercase(), color = accent, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                    TextButton({ settings = true }) { Text("Ajustes") }
                }
                Text(SimpleDateFormat("HH:mm", Locale.getDefault()).format(now), style = MaterialTheme.typography.displayMedium, color = colors.onBackground)
                Text(SimpleDateFormat("EEEE, d 'de' MMMM", Locale("pt", "BR")).format(now), color = accent)
                if (!defaultHome) Button({ requestHome() }, Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Usar como tela inicial") }
                OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().padding(vertical = 10.dp), singleLine = true, label = { Text("Pesquisar aplicativos") })
                LazyVerticalGrid(columns = GridCells.Fixed(4), modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
                    if (query.isNotBlank()) {
                        items(filtered, key = { it.app.packageId }) { app -> AppTile(app) { launch(app) } }
                    } else {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Card(colors = CardDefaults.cardColors(containerColor = colors.surface.copy(alpha = .94f))) {
                                Column(Modifier.fillMaxWidth().padding(10.dp)) {
                                    Text("EFG ECOSYSTEM", color = accent, style = MaterialTheme.typography.labelLarge)
                                    if (efg.isEmpty()) Text("Seus aplicativos EFG aparecerão aqui.", style = MaterialTheme.typography.bodySmall)
                                    else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                        efg.take(4).forEach { app -> Box(Modifier.weight(1f)) { AppTile(app) { launch(app) } } }
                                    }
                                    if (efg.isNotEmpty()) TextButton({ folder = Category.EFG }) { Text("Todos os projetos (${efg.size})") }
                                    TextButton({ startActivity(Intent(this@HomeActivity, MainActivity::class.java)) }) { Text("Central de organização") }
                                }
                            }
                        }
                        items(groups.entries.filter { it.key != Category.EFG }.sortedBy { it.key.ordinal }, key = { it.key.name }) { (category, apps) ->
                            Column(Modifier.fillMaxWidth().clickable { folder = category }.padding(3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Column(Modifier.size(62.dp).background(colors.surfaceVariant.copy(alpha = .95f), RoundedCornerShape(17.dp)).padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    apps.take(4).chunked(2).forEach { row ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) { row.forEach { AppIcon(it, 23) } }
                                    }
                                }
                                Text(category.label, maxLines = 2, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = colors.onBackground)
                                Text(apps.size.toString(), style = MaterialTheme.typography.labelSmall, color = accent)
                            }
                        }
                    }
                }
                Text("${entries.size} aplicativos  •  ${groups.size} grupos", color = accent, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(vertical = 8.dp))
                if (message.isNotBlank()) Text(message, color = accent)
            }
            folder?.let { category ->
                Dialog(onDismissRequest = { folder = null }) {
                    Surface(shape = RoundedCornerShape(24.dp), color = colors.surface) {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            Text(category.label, style = MaterialTheme.typography.titleLarge, color = accent)
                            LazyVerticalGrid(columns = GridCells.Fixed(3), modifier = Modifier.heightIn(max = 420.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
                                items(groups[category].orEmpty(), key = { it.app.packageId }) { app -> AppTile(app) { launch(app) } }
                            }
                            TextButton({ folder = null }) { Text("Fechar") }
                        }
                    }
                }
            }
            if (settings) AlertDialog(onDismissRequest = { settings = false }, title = { Text("Personalizar EFG") }, text = {
                Column {
                    accents.forEach { (name, color) ->
                        Row(Modifier.fillMaxWidth().clickable { theme = name; prefs.edit().putString("home_theme", name).apply() }, verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(theme == name, { theme = name; prefs.edit().putString("home_theme", name).apply() })
                            Box(Modifier.size(18.dp).background(color, RoundedCornerShape(6.dp)))
                            Text(name, Modifier.padding(start = 8.dp))
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Mostrar papel de parede", Modifier.weight(1f))
                        Switch(wallpaper, { wallpaper = it; prefs.edit().putBoolean("home_wallpaper", it).apply() })
                    }
                    TextButton({ settings = false; startActivity(Intent(this@HomeActivity, GestureSettingsActivity::class.java)) }) { Text("Navegação e gestos") }
                    TextButton({ requestHome() }) { Text("Alterar launcher padrão") }
                    TextButton({ refresh(); settings = false }) { Text("Reorganizar aplicativos") }
                }
            }, confirmButton = { TextButton({ settings = false }) { Text("Concluir") } })
        }
    }
}
