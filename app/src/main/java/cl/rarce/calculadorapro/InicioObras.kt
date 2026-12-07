package cl.rarce.calculadorapro
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun InicioMaterialesScreen(onCalculo:(String)->Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=12.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
        Text("¿Qué necesitas calcular?",fontWeight=FontWeight.Bold,fontSize=20.sp,color=TextMain)
        Text("Selecciona un material o tipo de trabajo.",fontSize=12.sp,color=TextMuted)
        TarjetasCubicacion(onCalculo)
    }
}
