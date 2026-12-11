package com.ahlalquran.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ahlalquran.app.update.UpdateGate
import com.ahlalquran.app.update.UpdateViewModel
import kotlinx.coroutines.launch

val Cairo = FontFamily(
    Font(R.font.cairo_semibold, FontWeight.Normal),
    Font(R.font.cairo_semibold, FontWeight.SemiBold),
    Font(R.font.cairo_extrabold, FontWeight.Bold),
    Font(R.font.cairo_extrabold, FontWeight.ExtraBold),
)

object Brand {
    val Green = Color(0xFF1B5E20)
    val Gold = Color(0xFFC9A227)
    val Cream = Color(0xFFFBF8EF)
    val Ink = Color(0xFF1F2A22)
    val Muted = Color(0xFF66706A)
    val Red = Color(0xFFC62828)
}

class MainActivity : ComponentActivity() {
    private val updates: UpdateViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val api = Api(applicationContext)
        setContent {
            val scheme = lightColorScheme(
                primary = Brand.Green, onPrimary = Color.White,
                secondary = Brand.Gold, background = Brand.Cream, surface = Color.White,
                onBackground = Brand.Ink, onSurface = Brand.Ink,
            )
            val base = Typography()
            val type = Typography(
                headlineSmall = base.headlineSmall.copy(fontFamily = Cairo),
                titleMedium = base.titleMedium.copy(fontFamily = Cairo),
                bodyLarge = base.bodyLarge.copy(fontFamily = Cairo),
                bodyMedium = base.bodyMedium.copy(fontFamily = Cairo),
                labelLarge = base.labelLarge.copy(fontFamily = Cairo),
            )
            MaterialTheme(colorScheme = scheme, typography = type) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    UpdateGate(updates) { App(api) }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updates.check()
    }
}

@Composable
private fun App(api: Api) {
    var staff by remember { mutableStateOf(api.cachedStaff()) }
    LaunchedEffect(Unit) { if (staff != null) staff = api.refresh() }
    val scope = rememberCoroutineScope()
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        val s = staff
        if (s == null) LoginScreen(api) { staff = it }
        else HomeScreen(s) { scope.launch { api.logout(); staff = null } }
    }
}

@Composable
private fun Header(subtitle: String) {
    Column(
        Modifier.fillMaxWidth().background(Brand.Green).statusBarsPadding().padding(vertical = 28.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("أهل القرآن", color = Brand.Gold, fontFamily = Cairo, fontWeight = FontWeight.ExtraBold, fontSize = 32.sp)
        Text(subtitle, color = Color.White, fontFamily = Cairo, fontSize = 16.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun LoginScreen(api: Api, onIn: (Staff) -> Unit) {
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding()) {
        Header("تحضير السور")
        Column(Modifier.padding(24.dp).widthIn(max = 420.dp).align(Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("تسجيل الدخول", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            OutlinedTextField(user, { user = it; error = null }, Modifier.fillMaxWidth(),
                label = { Text("اسم المستخدم") }, singleLine = true)
            OutlinedTextField(pass, { pass = it; error = null }, Modifier.fillMaxWidth(),
                label = { Text("كلمة السر") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
            error?.let { Text(it, color = Brand.Red, fontFamily = Cairo) }
            Button(
                onClick = {
                    busy = true
                    scope.launch {
                        when (val r = api.login(user, pass)) {
                            is LoginOutcome.Ok -> onIn(r.staff)
                            LoginOutcome.WrongLogin -> error = "اسم المستخدم أو كلمة السر غلط"
                            LoginOutcome.NoNetwork -> error = "مفيش اتصال بالنت. جرّب تاني"
                        }
                        busy = false
                    }
                },
                enabled = !busy && user.isNotBlank() && pass.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
            ) { Text(if (busy) "لحظة…" else "دخول", fontSize = 18.sp, fontWeight = FontWeight.Bold) }
            Text("الحساب بيتعمل من لوحة التحكم. لو معندكش حساب كلّم الإدارة.",
                color = Brand.Muted, fontFamily = Cairo, fontSize = 14.sp)
        }
    }
}

@Composable
private fun HomeScreen(staff: Staff, onLogout: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Header("أهلاً ${staff.shownName.ifBlank { staff.name }}")
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("تحضير السورة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Brand.Green)
                    Text("قريباً هنا هتقدر تحضّر السورة خطوة بخطوة.", color = Brand.Muted, style = TextStyle(fontFamily = Cairo, fontSize = 15.sp))
                }
            }
            TextButton(onClick = onLogout, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("تسجيل الخروج", color = Brand.Red)
            }
        }
    }
}
