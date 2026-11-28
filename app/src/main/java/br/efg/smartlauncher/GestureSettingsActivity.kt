package br.efg.smartlauncher

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import android.accessibilityservice.AccessibilityServiceInfo
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

class GestureSettingsActivity : ComponentActivity() {
    private val prefs by lazy { getSharedPreferences("organizer_v1", MODE_PRIVATE) }
    private var granted by mutableStateOf(false)
    private fun refresh() {
        val manager = getSystemService(AccessibilityManager::class.java)
        granted = manager?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)?.any {
            it.resolveInfo.serviceInfo.packageName == packageName && it.resolveInfo.serviceInfo.name == GestureService::class.java.name
        } == true
    }
    override fun onResume() { super.onResume(); refresh() }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF54E7A1))) {
                var enabled by remember { mutableStateOf(prefs.getBoolean("gestures_enabled", false)) }
                var confirm by remember { mutableStateOf(prefs.getBoolean("gestures_confirm", false)) }
                var pause by remember { mutableStateOf(prefs.getBoolean("gestures_pause_landscape", true)) }
                Surface(Modifier.fillMaxSize()) {
                    Column(Modifier.safeDrawingPadding().padding(20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Navegação do sistema", style = MaterialTheme.typography.headlineMedium)
                        Text("Gestos EFG • experimental", color = MaterialTheme.colorScheme.primary)
                        Text("O HyperOS pode bloquear os gestos nativos com launchers de terceiros. Este modo usa pequenas áreas verdes de toque para Voltar, Início e Recentes. Não oculta os botões do sistema.")
                        Text("O serviço usa acessibilidade somente para executar ações de navegação solicitadas por você. Não lê conteúdo das telas, não grava toques nem envia dados. Funciona apenas com o EFG como tela inicial padrão e o aparelho desbloqueado.")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Ativar gestos EFG", Modifier.weight(1f))
                            Switch(enabled, { enabled = it; prefs.edit().putBoolean("gestures_enabled", it).apply() })
                        }
                        Text(if (granted) "Permissão de acessibilidade concedida" else "Permissão de acessibilidade não concedida")
                        OutlinedButton({ startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }, Modifier.fillMaxWidth()) { Text("Configurar acessibilidade") }
                        HorizontalDivider()
                        Text("Laterais: deslize para dentro para voltar. Base: deslize para cima e solte para Início; deslize, pause e solte para Recentes.")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Confirmar gesto duas vezes", Modifier.weight(1f))
                            Switch(confirm, { confirm = it; prefs.edit().putBoolean("gestures_confirm", it).apply() })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Pausar em tela horizontal (jogos e vídeos)", Modifier.weight(1f))
                            Switch(pause, { pause = it; prefs.edit().putBoolean("gestures_pause_landscape", it).apply() })
                        }
                        Text("Para preservar os gestos nativos e as animações originais, escolha novamente o launcher do POCO e use o EFG como aplicativo.")
                        OutlinedButton({ runCatching { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }.onFailure { startActivity(Intent(Settings.ACTION_SETTINGS)) } }, Modifier.fillMaxWidth()) { Text("Escolher tela inicial padrão") }
                        TextButton({ finish() }) { Text("Voltar") }
                    }
                }
            }
        }
    }
}
