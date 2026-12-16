package com.kukisoluciones.app

import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.kukisoluciones.app.data.*
import com.kukisoluciones.app.domain.LoanRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val Turquoise = Color(0xFF08AEB5)
private val Ink = Color(0xFF202428)
private val Muted = Color(0xFF68747A)
private val Money = java.text.NumberFormat.getCurrencyInstance(java.util.Locale("es", "MX"))
private val DateFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private fun cents(v: Long) = Money.format(v / 100.0)
private fun dateText(v: Long) = Instant.ofEpochMilli(v).atZone(ZoneId.systemDefault()).toLocalDate().format(DateFmt)
private fun millis(d: LocalDate) = d.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

class MainActivity : ComponentActivity() {
    private val db by lazy { KukiDatabase.get(this) }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dao = db.dao()
        setContent {
            KukiTheme {
                KukiApp(
                    clients = dao.observeClients(), loans = dao.observeLoans(), payments = dao.observeAllPayments(), fines = dao.observePendingFines(), cuts = dao.observeCashCuts(),
                    addClient = { n,p,a -> lifecycleScope.launch { dao.insertClient(ClientEntity(fullName=n, phone=p, address=a)) } },
                    updateClient = { client -> lifecycleScope.launch { dao.updateClient(client) } },
                    addLoan = { client,principal,rate,count -> lifecycleScope.launch {
                        if (dao.activeLoan(client.id) == null) {
                            val totals = LoanRules.calculateTotals(principal, rate, count)
                            val today = LocalDate.now()
                            val first = LoanRules.nextBusinessDay(today)
                            dao.insertLoan(LoanEntity(clientId=client.id, principalCents=principal, interestPercent=rate, installmentCount=count, installmentCents=totals.regularInstallmentCents, totalCents=totals.totalCents, deliveredAt=millis(today), firstDueAt=millis(first)))
                        }
                    } },
                    addPayment = { loan, count -> lifecycleScope.launch {
                        val paid = dao.paidInstallments(loan.id)
                        val remaining = loan.installmentCount - paid
                        val n = count.coerceIn(1, remaining)
                        if (n > 0) {
                            val amount = if (paid + n == loan.installmentCount) loan.totalCents - loan.installmentCents * paid else loan.installmentCents * n
                            val numbers = (paid + 1..paid + n).joinToString(",")
                            dao.insertPayment(PaymentEntity(loanId=loan.id, receivedAt=System.currentTimeMillis(), installmentNumbers=numbers, installmentCount=n, amountCents=amount))
                            dao.insertAudit(AuditEntity(entityType="PAYMENT", entityId=loan.id, action="REGISTER", detail="Cuotas $numbers; ${cents(amount)}"))
                            if (paid + n >= loan.installmentCount) dao.updateLoan(loan.copy(status="PAID"))
                        }
                    } },
                    addFine = { client, reason -> lifecycleScope.launch { dao.insertFine(FineEntity(clientId=client.id, loanId=dao.activeLoan(client.id)?.id, reason=reason)) } },
                    waiveFine = { fine -> lifecycleScope.launch { dao.updateFine(fine.copy(waivedAt=System.currentTimeMillis(), waiverReason="Condonación manual")); dao.insertAudit(AuditEntity(entityType="FINE", entityId=fine.id, action="WAIVE", detail="Condonada manualmente")) } },
                    closeCut = { list -> lifecycleScope.launch {
                        val today = LocalDate.now(); val start = millis(today); val end = start + 86_400_000L
                        val paidToday = list.filter { it.receivedAt in start until end }
                        val total = paidToday.sumOf { it.amountCents }
                        dao.insertCashCut(CashCutEntity(fromAt=start, toAt=end, capitalCents=0, interestCents=0, finesCents=0, totalCents=total))
                    } }
                )
            }
        }
    }
}

@Composable private fun KukiTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme=lightColorScheme(primary=Turquoise,onPrimary=Color.White,background=Color(0xFFF7F9FA),surface=Color.White,onSurface=Ink), content=content)
}
private enum class Tab(val label:String) { HOME("Inicio"), CLIENTS("Clientes"), COLLECT("Cobrar"), LOANS("Préstamos"), MORE("Más") }

@Composable private fun KukiApp(
    clients: Flow<List<ClientEntity>>, loans: Flow<List<LoanEntity>>, payments: Flow<List<PaymentEntity>>, fines: Flow<List<FineEntity>>, cuts: Flow<List<CashCutEntity>>,
    addClient:(String,String,String)->Unit, updateClient:(ClientEntity)->Unit, addLoan:(ClientEntity,Long,Double,Int)->Unit, addPayment:(LoanEntity,Int)->Unit, addFine:(ClientEntity,String)->Unit, waiveFine:(FineEntity)->Unit, closeCut:(List<PaymentEntity>)->Unit
) {
    var tab by remember { mutableStateOf(Tab.HOME) }
    val cs by clients.collectAsState(initial=emptyList()); val ls by loans.collectAsState(initial=emptyList()); val ps by payments.collectAsState(initial=emptyList()); val fs by fines.collectAsState(initial=emptyList()); val cutsList by cuts.collectAsState(initial=emptyList())
    Scaffold(containerColor=Color(0xFFF7F9FA), bottomBar={ NavigationBar(containerColor=Color.White) {
        listOf(Tab.HOME to Icons.Default.Home,Tab.CLIENTS to Icons.Default.Groups,Tab.COLLECT to Icons.Default.Payments,Tab.LOANS to Icons.Default.AccountBalanceWallet,Tab.MORE to Icons.Default.MoreHoriz).forEach { (t,ic) -> NavigationBarItem(selected=tab==t,onClick={tab=t},icon={Icon(ic,contentDescription=t.label)},label={Text(t.label,fontSize=10.sp)},colors=NavigationBarItemDefaults.colors(selectedIconColor=Turquoise,indicatorColor=Turquoise.copy(alpha=.12f),selectedTextColor=Turquoise)) }
    } }) { pad ->
        when(tab) {
            Tab.HOME -> {
                val overdue = ls.filter { it.status == "ACTIVE" }.sumOf { loan ->
                    val paid = ps.filter { it.loanId == loan.id }.sumOf { it.installmentCount }
                    LoanRules.installmentDates(Instant.ofEpochMilli(loan.deliveredAt).atZone(ZoneId.systemDefault()).toLocalDate(), loan.installmentCount)
                        .drop(paid.coerceIn(0, loan.installmentCount)).count { it.isBefore(LocalDate.now()) }
                }
                HomeScreen(cs.size,ls.count{it.status=="ACTIVE"},ls.count{it.status=="PAID"},ps.filter{dateText(it.receivedAt)==LocalDate.now().format(DateFmt)}.sumOf{it.amountCents},overdue,Modifier.padding(pad))
            }
            Tab.CLIENTS -> ClientsScreen(cs,addClient,updateClient,Modifier.padding(pad))
            Tab.COLLECT -> CollectScreen(cs,ls,ps,addPayment,Modifier.padding(pad))
            Tab.LOANS -> LoansScreen(cs,ls,addLoan,Modifier.padding(pad))
            Tab.MORE -> MoreScreen(cs,fs,ps,cutsList,addFine,waiveFine,closeCut,Modifier.padding(pad))
        }
    }
}

@Composable private fun HomeScreen(clientCount:Int,active:Int,paid:Int,today:Long,overdue:Int,modifier:Modifier=Modifier) {
    Column(modifier.fillMaxSize().padding(20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) { Box(Modifier.size(42.dp).background(Turquoise,RoundedCornerShape(13.dp)),contentAlignment=Alignment.Center){Text("k",color=Color.White,fontSize=28.sp,fontWeight=FontWeight.Bold)}; Spacer(Modifier.width(10.dp)); Column { Text("kuki soluciones",fontSize=22.sp,fontWeight=FontWeight.Bold); Text("SOLUCIONES QUE IMPULSAN",fontSize=9.sp,color=Muted,letterSpacing=1.4.sp) } }
        Text("Resumen del negocio",fontSize=23.sp,fontWeight=FontWeight.Bold)
        Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){ SummaryCard("Préstamos activos",active.toString(),Turquoise,Modifier.weight(1f)); SummaryCard("Cuotas vencidas", overdue.toString(),Color(0xFFC74646),Modifier.weight(1f)) }
        Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){ SummaryCard("Liquidados",paid.toString(),Muted,Modifier.weight(1f)); SummaryCard("Clientes",clientCount.toString(),Turquoise,Modifier.weight(1f)) }
        Card(colors=CardDefaults.cardColors(containerColor=Color.White),shape=RoundedCornerShape(18.dp)) { Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text("Cobrado hoy",fontWeight=FontWeight.Bold,fontSize=18.sp); Text("Total recibido: ${cents(today)}",color=Turquoise,fontWeight=FontWeight.Bold,fontSize=20.sp)} }
        Text("Los pagos se guardan localmente en este dispositivo.",color=Muted,fontSize=12.sp)
    }
}
@Composable private fun SummaryCard(title:String,value:String,accent:Color,modifier:Modifier=Modifier){Card(modifier,colors=CardDefaults.cardColors(containerColor=Color.White),shape=RoundedCornerShape(16.dp)){Column(Modifier.padding(15.dp)){Text(title,color=Muted,fontSize=12.sp);Spacer(Modifier.height(8.dp));Text(value,color=accent,fontWeight=FontWeight.Bold,fontSize=23.sp)}}}

@Composable private fun ClientsScreen(clients:List<ClientEntity>,add:(String,String,String)->Unit,update:(ClientEntity)->Unit,modifier:Modifier=Modifier){
    var query by remember{mutableStateOf("")}
    var show by remember{mutableStateOf(false)}
    var selected by remember{mutableStateOf<ClientEntity?>(null)}
    val filtered=clients.filter{it.fullName.contains(query,true)||it.phone.contains(query)}
    Column(modifier.fillMaxSize().padding(18.dp)){
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
            Text("Clientes",fontSize=25.sp,fontWeight=FontWeight.Bold)
            FilledIconButton(onClick={show=true}){Icon(Icons.Default.Add,contentDescription="Agregar")}
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),placeholder={Text("Buscar por nombre o teléfono")},singleLine=true)
        if(filtered.isEmpty()) Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){Text("No hay clientes registrados.",color=Muted)}
        else LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)){
            items(filtered,key={it.id}){c->
                Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Color.White),onClick={selected=c}){
                    Row(Modifier.fillMaxWidth().padding(14.dp),verticalAlignment=Alignment.CenterVertically){
                        Column(Modifier.weight(1f)){Text(c.fullName,fontWeight=FontWeight.SemiBold);Text(c.phone.ifBlank{"Sin teléfono"},color=Muted,fontSize=13.sp);if(c.address.isNotBlank())Text(c.address,color=Muted,fontSize=12.sp)}
                        TextButton(onClick={selected=c}){Text("Ver / editar")}
                    }
                }
            }
        }
    }
    if(show) ClientDialog({show=false},add)
    selected?.let { c -> ClientEditDialog(c, {selected=null}, update) }
}
@Composable private fun ClientEditDialog(client:ClientEntity,close:()->Unit,save:(ClientEntity)->Unit){
    var name by remember(client.id){mutableStateOf(client.fullName)}
    var phone by remember(client.id){mutableStateOf(client.phone)}
    var address by remember(client.id){mutableStateOf(client.address)}
    var notes by remember(client.id){mutableStateOf(client.notes)}
    AlertDialog(onDismissRequest=close,title={Text("Ficha del cliente")},text={
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            OutlinedTextField(name,{name=it},label={Text("Nombre completo")},singleLine=true)
            OutlinedTextField(phone,{phone=it},label={Text("Teléfono")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Phone))
            OutlinedTextField(address,{address=it},label={Text("Dirección")})
            OutlinedTextField(notes,{notes=it},label={Text("Notas")},minLines=2)
            Text("Cliente registrado: ${dateText(client.registeredAt)}",fontSize=11.sp,color=Muted)
        }
    },confirmButton={TextButton(enabled=name.isNotBlank(),onClick={save(client.copy(fullName=name.trim(),phone=phone.trim(),address=address.trim(),notes=notes.trim()));close()}){Text("Guardar cambios")}},
      dismissButton={TextButton(onClick=close){Text("Cerrar")}})
}
@Composable private fun ClientDialog(close:()->Unit,save:(String,String,String)->Unit){var n by remember{mutableStateOf("")};var p by remember{mutableStateOf("")};var a by remember{mutableStateOf("")};AlertDialog(onDismissRequest=close,title={Text("Nuevo cliente")},text={Column(verticalArrangement=Arrangement.spacedBy(7.dp)){OutlinedTextField(n,{n=it},label={Text("Nombre completo")},singleLine=true);OutlinedTextField(p,{p=it},label={Text("Teléfono")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Phone));OutlinedTextField(a,{a=it},label={Text("Dirección")})}},confirmButton={TextButton(enabled=n.isNotBlank(),onClick={save(n.trim(),p.trim(),a.trim());close()}){Text("Guardar")}},dismissButton={TextButton(onClick=close){Text("Cancelar")}})}

@Composable private fun LoansScreen(clients:List<ClientEntity>,loans:List<LoanEntity>,add:(ClientEntity,Long,Double,Int)->Unit,modifier:Modifier=Modifier){
    var show by remember{mutableStateOf(false)}; val eligible=clients.filter { c -> loans.none { it.clientId==c.id && it.status=="ACTIVE" } }; Column(modifier.fillMaxSize().padding(18.dp)){Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Text("Préstamos",fontSize=25.sp,fontWeight=FontWeight.Bold);Button(onClick={show=true},enabled=eligible.isNotEmpty()){Text("Nuevo")}};Spacer(Modifier.height(10.dp));if(loans.isEmpty())Text("Todavía no hay préstamos.",color=Muted) else LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)){items(loans,key={it.id}){l->val name=clients.firstOrNull{it.id==l.clientId}?.fullName?:"Cliente";Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Color.White)){Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){Text(name,fontWeight=FontWeight.Bold);Text("Capital: ${cents(l.principalCents)} · Total: ${cents(l.totalCents)}");Text("${l.installmentCount} cuotas · ${cents(l.installmentCents)} · ${l.status}",color=Turquoise);Text("Inicio: ${dateText(l.deliveredAt)} · Primera cuota: ${dateText(l.firstDueAt)}",fontSize=12.sp,color=Muted)
}}}}}
    if(show) LoanDialog(eligible,{show=false},add)
}
@Composable private fun LoanDialog(clients:List<ClientEntity>,close:()->Unit,save:(ClientEntity,Long,Double,Int)->Unit){var selected by remember{mutableStateOf(clients.firstOrNull()?.id?:0L)};var principal by remember{mutableStateOf("")};var rate by remember{mutableStateOf("20")};var count by remember{mutableStateOf("20")};val amount=(principal.toDoubleOrNull()?.times(100)?.toLong()?:0L);AlertDialog(onDismissRequest=close,title={Text("Crear préstamo")},text={Column(verticalArrangement=Arrangement.spacedBy(7.dp)){var expanded by remember{mutableStateOf(false)};ExposedDropdownMenuBox(expanded=expanded,onExpandedChange={expanded=!expanded}){OutlinedTextField(clients.firstOrNull{it.id==selected}?.fullName?:"Selecciona cliente",{},Modifier.menuAnchor().fillMaxWidth(),readOnly=true,label={Text("Cliente")});ExposedDropdownMenu(expanded=expanded,onDismissRequest={expanded=false}){clients.forEach{c->DropdownMenuItem(text={Text(c.fullName)},onClick={selected=c.id;expanded=false})}}};OutlinedTextField(principal,{principal=it},label={Text("Capital (MXN)")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal));OutlinedTextField(rate,{rate=it},label={Text("Interés (%)")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal));OutlinedTextField(count,{count=it},label={Text("Número de cuotas")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number));Text("Primera cuota: siguiente día hábil",fontSize=12.sp,color=Muted)}},confirmButton={TextButton(enabled=selected>0&&amount>0&&rate.toDoubleOrNull()!=null&&(count.toIntOrNull()?:0)>0,onClick={save(clients.first{it.id==selected},amount,rate.toDouble(),count.toInt());close()}){Text("Crear")}},dismissButton={TextButton(onClick=close){Text("Cancelar")}})}

@Composable private fun CollectScreen(clients:List<ClientEntity>,loans:List<LoanEntity>,payments:List<PaymentEntity>,collect:(LoanEntity,Int)->Unit,modifier:Modifier=Modifier){var selected by remember{mutableStateOf(0L)};var qty by remember{mutableStateOf("1")};val active=loans.filter{it.status=="ACTIVE"};Column(modifier.fillMaxSize().padding(18.dp)){Text("Cobrar cuotas",fontSize=25.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.height(12.dp));if(active.isEmpty())Text("No hay préstamos activos para cobrar.",color=Muted) else LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp)){items(active,key={it.id}){l->val client=clients.firstOrNull{it.id==l.clientId};val paid=payments.filter{it.loanId==l.id}.sumOf{it.installmentCount};val remaining=(l.installmentCount-paid).coerceAtLeast(0);Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Color.White)){Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){Text(client?.fullName?:"Cliente",fontWeight=FontWeight.Bold);Text("Pendientes: $remaining de ${l.installmentCount}");Text("Cuota: ${cents(l.installmentCents)}",color=Turquoise);var count by remember(l.id){mutableStateOf("1")};OutlinedTextField(count,{count=it.filter(Char::isDigit)},label={Text("Cuotas a recibir")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),singleLine=true);Button(enabled=remaining>0&&(count.toIntOrNull()?:0) in 1..remaining,onClick={collect(l,count.toInt())}){Text("Registrar pago")}}}}}}
}

@Composable private fun MoreScreen(clients:List<ClientEntity>,fines:List<FineEntity>,payments:List<PaymentEntity>,cuts:List<CashCutEntity>,addFine:(ClientEntity,String)->Unit,waive:(FineEntity)->Unit,closeCut:(List<PaymentEntity>)->Unit,modifier:Modifier=Modifier){var fineClient by remember{mutableStateOf(0L)};var reason by remember{mutableStateOf("")};var showFine by remember{mutableStateOf(false)};Column(modifier.fillMaxSize().padding(18.dp)){Text("Más",fontSize=25.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.height(8.dp))
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    Button(onClick={
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            activity?.let { ActivityCompat.requestPermissions(it, arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN), 210) }
            Toast.makeText(context, "Autoriza Bluetooth y vuelve a tocar Imprimir prueba.", Toast.LENGTH_LONG).show()
        } else {
            kotlinx.coroutines.CoroutineScope(Dispatchers.Main).launch {
                val result = kotlinx.coroutines.withContext(Dispatchers.IO) { Pt210Printer.printTest(context) }
                Toast.makeText(context, result, Toast.LENGTH_LONG).show()
            }
        }
    },modifier=Modifier.fillMaxWidth()){Text("Conectar e imprimir prueba PT-210")}
    Text("Empareja PT210_A834 desde los ajustes Bluetooth del teléfono. PIN: 0000.",fontSize=12.sp,color=Muted)
    Button(onClick={showFine=true},enabled=clients.isNotEmpty(),modifier=Modifier.fillMaxWidth()){Text("Agregar multa de \$30.00")};Button(onClick={closeCut(payments)},modifier=Modifier.fillMaxWidth()){Text("Cerrar corte de caja de hoy")};Text("Multas pendientes",fontWeight=FontWeight.Bold);if(fines.isEmpty())Text("Sin multas pendientes",color=Muted);fines.forEach{f->val client=clients.firstOrNull{it.id==f.clientId};Card(Modifier.fillMaxWidth().padding(vertical=3.dp),colors=CardDefaults.cardColors(containerColor=Color.White)){Row(Modifier.padding(10.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(client?.fullName?:"Cliente");Text("${cents(f.amountCents)} · ${f.reason}",fontSize=12.sp,color=Muted)};TextButton(onClick={waive(f)}){Text("Condonar")}}}};Text("Cortes guardados: ${cuts.size}",fontWeight=FontWeight.Bold);cuts.take(5).forEach{Text("${dateText(it.fromAt)} · ${cents(it.totalCents)}",color=Muted,fontSize=13.sp)}}
    if(showFine){AlertDialog(onDismissRequest={showFine=false},title={Text("Nueva multa")},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){var expanded by remember{mutableStateOf(false)};ExposedDropdownMenuBox(expanded=expanded,onExpandedChange={expanded=!expanded}){OutlinedTextField(clients.firstOrNull{it.id==fineClient}?.fullName?:"Seleccionar cliente",{},Modifier.menuAnchor().fillMaxWidth(),readOnly=true);ExposedDropdownMenu(expanded=expanded,onDismissRequest={expanded=false}){clients.forEach{c->DropdownMenuItem(text={Text(c.fullName)},onClick={fineClient=c.id;expanded=false})}}};OutlinedTextField(reason,{reason=it},label={Text("Motivo (opcional)")})}},confirmButton={TextButton(enabled=fineClient>0,onClick={clients.firstOrNull{it.id==fineClient}?.let{addFine(it,reason)};showFine=false}){Text("Guardar multa")}},dismissButton={TextButton(onClick={showFine=false}){Text("Cancelar")}})}
}
