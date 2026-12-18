package ru.codex.habittracker

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt
import ru.codex.habittracker.data.*

@Composable
fun extraColors(mode: ThemeMode): ColorScheme {
    val (bg, panel, accent) = when (mode) {
        ThemeMode.COFFEE -> Triple(Color(0xff211915), Color(0xff352821), Color(0xffffc697))
        ThemeMode.GRAPHITE -> Triple(Color(0xff17181c), Color(0xff26282f), Color(0xffb5c6ff))
        else -> Triple(Color.Black, Color(0xff111412), Color(0xff9de1b0))
    }
    return darkColorScheme(background = bg, surface = panel, primary = accent, onPrimary = bg,
        primaryContainer = accent.copy(alpha = .22f).compositeOver(panel), onPrimaryContainer = Color.White,
        secondaryContainer = Color(0xff23432e), onSecondaryContainer = Color(0xffc2efcb),
        secondary = accent, surfaceVariant = panel, onSurfaceVariant = Color(0xffd2d1cc))
}

@Composable
private fun Panel(body: @Composable ColumnScope.() -> Unit) {
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(24.dp)
    Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(
        c.primary.copy(alpha = .17f).compositeOver(c.surface), c.surface.copy(alpha = .84f)
    )), shape).border(1.dp,c.primary.copy(alpha = .22f),shape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp), content = body)
}

@Composable
fun DayHero(entries: List<TrackerEntry>, today: LocalDate) {
    val plan = entries.filter { e ->
        if (e.kind == EntryKind.HABIT) e.isScheduledOn(today)
        else !e.isArchivedOn(today) && (e.taskCompletedOn == today ||
            (e.taskCompletedOn == null && (e.dueDate ?: today) <= today))
    }
    val done = plan.count { today in it.completedDates || it.taskCompletedOn == today }
    val target = done.toFloat() / plan.size.coerceAtLeast(1)
    var mounted by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { mounted = true }
    val progress by animateFloatAsState(if (mounted) target else 0f, tween(640), label = "Прогресс дня")
    val ink = MaterialTheme.colorScheme.primary
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize().padding(4.dp)) {
                    val stroke = Stroke(7.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(ink.copy(alpha=.15f), style=stroke)
                    drawArc(ink,-90f,progress*360,false,style=stroke)
                }
                Text("${(target*100).roundToInt()}%", fontWeight=FontWeight.Bold)
            }
            Column(Modifier.weight(1f).padding(horizontal=12.dp)) {
                Text(when {
                    plan.isEmpty() -> "Свободный день"
                    done == plan.size -> "Всё готово!"
                    done == 0 -> "Начнём?"
                    else -> "Так держать!"
                }, style=MaterialTheme.typography.titleMedium)
                if (plan.isNotEmpty()) Text("$done из ${plan.size}", color=ink)
            }
            Hippo(progress)
        }
    }
}

@Composable
private fun Hippo(progress: Float) {
    Canvas(Modifier.size(68.dp)) {
        val u=size.width/100
        fun p(x:Float,y:Float)=Offset(x*u,y*u)
        val dark=Color(0xff143025)
        val ivory=Color(0xfff1efda)
        val sage=Color(0xffa1c4a4)
        rotate(-9f*progress) {
            drawCircle(dark,49*u,center)
            for(x in listOf(25f,75f)) {
                drawCircle(ivory,9*u,p(x,23f))
                drawCircle(sage,5*u,p(x,23f))
            }
            drawCircle(ivory,32*u,p(50f,49f))
            for(x in listOf(34f,66f)) {
                drawOval(dark,p(x-4,36f-5*progress),Size(8*u,(2+9*progress)*u))
                if(progress>.5f) drawCircle(ivory,1.4f*u,p(x+1,34f))
            }
            drawRoundRect(sage,p(10f,46f),Size(80*u,40*u),CornerRadius(19*u))
            for(x in listOf(27f,73f)) drawCircle(dark,4*u,p(x,56f))
            for(x in listOf(33f,61f)) drawRoundRect(ivory,p(x,72f),Size(6*u,7*u),CornerRadius(2*u))
            drawArc(dark,14f,152f,false,p(28f,64f-progress*10),Size(44*u,(10+12*progress)*u),style=Stroke(3*u,cap=StrokeCap.Round))
            if(progress>.95f) for(x in listOf(10f,90f)) {
                drawLine(Color(0xffffc675),p(x-5,13f),p(x+5,13f),3*u)
                drawLine(Color(0xffffc675),p(x,7f),p(x,19f),3*u)
            }
        }
    }
}

private val ruLocale = Locale.forLanguageTag("ru")
private fun LocalDate.shortDay() = dayOfWeek.getDisplayName(TextStyle.SHORT,ruLocale)

@Composable
fun Insights(entries: List<TrackerEntry>, today: LocalDate) {
    val ink=MaterialTheme.colorScheme.primary
    val habits=entries.filter { it.kind==EntryKind.HABIT }
    val totals=remember(entries,today) {
        val counts=mutableMapOf<LocalDate,Int>()
        entries.forEach { e ->
            val dates=if(e.kind==EntryKind.HABIT)e.completedDates else setOfNotNull(e.taskCompletedOn)
            dates.filter { it<=today && it>today.minusYears(1) }.forEach { counts[it]=(counts[it]?:0)+1 }
        }
        counts
    }
    fun sum(days:List<LocalDate>)=days.sumOf { totals[it]?:0 }
    val week=(6 downTo 0).map { today.minusDays(it.toLong()) }
    val best=week.maxByOrNull { totals[it]?:0 }
    val previous=YearMonth.from(today).minusMonths(1)
    val length=minOf(today.dayOfMonth,previous.lengthOfMonth())
    val now=sum((1..length).map { today.withDayOfMonth(it) })
    val before=sum((1..length).map { previous.atDay(it) })
    var period by remember { mutableIntStateOf(0) }
    val month=YearMonth.from(today)
    val start=when(period){0->week.first();1->month.atDay(1);else->month.minusMonths(11).atDay(1)}
    val dates=remember(start,today){generateSequence(start){it.plusDays(1)}.takeWhile { it<=today }.toList()}
    val bars=if(period==2) dates.groupBy { YearMonth.from(it) }.values.map { sum(it) } else dates.map { totals[it]?:0 }
    Panel {
        Text("За 7 дней · ${sum(week)} отметок",style=MaterialTheme.typography.titleMedium)
        Text("Активных дней: ${week.count { it in totals }} из 7")
        if(best!=null && best in totals) Text("Лучший день недели: ${best.shortDay()}, ${best.dayOfMonth} · ${totals[best]} отметок")
        Text("За первые $length дн. месяца: $now отметок, в прошлом месяце — $before.",style=MaterialTheme.typography.bodyMedium)
    }
    Panel {
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
            listOf("7 дней","Месяц","Год").forEachIndexed { i,label ->
                FilterChip(selected=i==period,onClick={period=i},label={Text(label)})
            }
        }
        Text("Всего отметок: ${bars.sum()} · максимум: ${bars.maxOrNull()?:0}")
        Canvas(Modifier.fillMaxWidth().height(88.dp)){
            val w=size.width/bars.size
            val max=bars.maxOrNull()?.coerceAtLeast(1)?:1
            bars.forEachIndexed { i,n ->
                val h=(size.height*n/max).coerceAtLeast(2.dp.toPx())
                drawRoundRect(if(n==0)ink.copy(alpha=.22f) else ink,Offset(w*(i+.12f),size.height-h),Size(w*.76f,h),CornerRadius(3.dp.toPx()))
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
            if(period==0) week.forEach { Text(it.shortDay(),style=MaterialTheme.typography.labelSmall) }
            else {
                Text(if(period==1)"1" else start.month.getDisplayName(TextStyle.SHORT,ruLocale))
                Text(if(period==1)"${today.dayOfMonth}" else today.month.getDisplayName(TextStyle.SHORT,ruLocale))
            }
        }
        habits.forEach { e ->
            val planned=dates.filter { e.isScheduledOn(it) }
            if(planned.isNotEmpty()){
                val n=planned.count { it in e.completedDates }
                Text("${e.title} · $n из ${planned.size} · ${(100f*n/planned.size).roundToInt()}%")
            }
        }
    }
    Panel {
        Text("Активность за год",style=MaterialTheme.typography.titleMedium)
        val startDay=today.minusYears(1).plusDays(1)
        val monday=startDay.minusDays(startDay.dayOfWeek.value-1L)
        val cols=((today.toEpochDay()-monday.toEpochDay())/7+1).toInt()
        Canvas(Modifier.fillMaxWidth().aspectRatio(cols/7f)){
            val w=size.width/cols
            repeat(cols*7){i ->
                val day=monday.plusDays(i.toLong())
                if(day in startDay..today){
                    val n=totals[day]?:0
                    drawRoundRect(ink.copy(alpha=.12f+.22f*n.coerceAtMost(4)),Offset(i/7*w,i%7*w),Size(w*.82f,w*.82f),CornerRadius(w*.2f))
                }
            }
        }
        Text("Слева направо по неделям, сверху вниз с Пн по Вс. Чем ярче, тем больше отметок.",style=MaterialTheme.typography.bodySmall)
    }
}
