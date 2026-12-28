package it.arcanum

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import it.arcanum.domain.Stat
import kotlinx.coroutines.*
import kotlin.math.*

internal val Titles = FontFamily(Font(R.font.cinzel))
internal val Ink = Color(0xFF090F1B)
internal val Brass = Color(0xFFEAC486)
internal val Parchment = Color(0xFFFFEBC5)
internal val Sea = Color(0xFF89EBDE)
internal val Bronze = Color(0xFF886339)
internal val giltLine = Brush.horizontalGradient(listOf(Bronze.copy(alpha=.2f), Brass, Bronze.copy(alpha=.2f)))

internal enum class RelicKind {
    GOLD, ESSENCE, MANA, HEALING, DEW, SAGE, FLOWER, WAND, FIRE, ICE, BOOK, SHIELD, FEATHER, HOURGLASS, COMPASS, CHEST,
    WISDOM, DISCIPLINE, FOCUS, VITALITY, CREATIVITY, COURAGE, BALANCE, EMPATHY,
    SUN, CALENDAR, CASTLE, ORRERY, CAMEO, OWL, KNIGHT, SWORDS
}
internal val Stat.art: RelicKind get() = RelicKind.valueOf(name)

// Decode off the main thread. The two sheets share one bitmap each across the entire UI.
private val cache = object : LruCache<Int,ImageBitmap>(21 * 1024) {
    override fun sizeOf(key: Int, value: ImageBitmap) = (value.width * value.height * 4 / 1024).coerceAtLeast(1)
}
private val decodeLock = Any()
@Composable
internal fun paintingBitmap(id: Int): ImageBitmap? = key(id) {
    val res = LocalResources.current
    val decoded by produceState(cache.get(id), id, res) {
        value = cache.get(id) ?: withContext(Dispatchers.IO) {
            synchronized(decodeLock) {
                cache.get(id) ?: BitmapFactory.decodeResource(res,id,BitmapFactory.Options().apply {
                    inSampleSize = if (id == R.drawable.relics || id == R.drawable.heraldry) 2 else 1
                })?.asImageBitmap()?.also { cache.put(id,it) }
            }
        }
    }
    decoded
}

@Composable
internal fun Relic(kind: RelicKind, modifier: Modifier, description: String? = null) {
    val sheet = paintingBitmap(if (kind.ordinal<16) R.drawable.relics else R.drawable.heraldry)
    val index = kind.ordinal % 16
    Canvas(modifier.then(if (description==null) Modifier else Modifier.semantics {
        contentDescription=description
    })) {
        if (sheet == null) return@Canvas
        val unit = min(size.width,size.height).roundToInt()
        val left = (index%4 * sheet.width)/4
        val top = index/4 * sheet.height/4
        drawImage(sheet, IntOffset(left+1,top+1), IntSize(sheet.width/4-2,sheet.height/4-2),
            IntOffset((size.width.toInt()-unit)/2,(size.height.toInt()-unit)/2),
            IntSize(unit,unit), filterQuality=FilterQuality.Medium)
    }
}

@Composable
internal fun Atmosphere(modifier: Modifier, reduced: Boolean = false) {
    if (reduced) return
    val clock = rememberInfiniteTransition(label="Poussière")
    val time = clock.animateFloat(0f,1f,infiniteRepeatable(tween(11000,easing=LinearEasing)),label="Scintille")
    Canvas(modifier) {
        val t=time.value
        repeat(30) { i ->
            val h = (t*(1+i%2) + (i*37%41)/41f)%1f
            val glow = sin(h*PI).toFloat().coerceIn(0f,1f)
            val anchor = Offset(size.width*((i*23%31)/31f + sin(h*5+i)*.047f),size.height*(1f-h))
            val c = if (i%5==1) Sea else Brass
            val r = (.55f+i%4*.29f).dp.toPx()
            drawCircle(c.copy(alpha=.09f*glow),r*3,anchor)
            drawCircle(c.copy(alpha=.86f*glow),r,anchor)
            if (i%6==0) drawLine(c.copy(alpha=.7f*glow),anchor-Offset(0f,4*r),anchor+Offset(0f,4*r),.55.dp.toPx())
        }
    }
}

@Composable
internal fun Ornament(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(9.dp)) {
        val mid = size.width/2
        val r = size.height*.45f
        drawLine(giltLine,Offset(0f,center.y),Offset(size.width,center.y),.7.dp.toPx())
        for (i in -1..1) {
            val p = Offset(mid+i*r*3,center.y)
            val d = if(i==0) r else r*.46f
            rotate(45f,p) {
                drawRect(if (i==0) Brass else Bronze,p-Offset(d*.7f,d*.7f), androidx.compose.ui.geometry.Size(d*1.4f,d*1.4f))
            }
        }
    }
}

@Composable
internal fun EnchantedButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val haptic = LocalHapticFeedback.current
    val shape = CutCornerShape(9.dp)
    Box(modifier.heightIn(min=48.dp).alpha(if(enabled)1f else .52f).clip(shape)
        .background(Brush.verticalGradient(listOf(Color(0xFFFFEBC0),Color(0xFFEEC987),Color(0xFFC39152))))
        .border(1.dp,Color(0xFFFFE4A5),shape)
        .clickable(enabled=enabled,role=Role.Button) { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onClick() }
        .padding(3.dp).border(.7.dp,Color(0xFF84602E), CutCornerShape(6.dp))
        .padding(horizontal=13.dp,vertical=8.dp), contentAlignment=Alignment.Center) {
        Text(label, color=Color(0xFF281B0B), fontFamily=Titles, fontWeight=FontWeight.Bold,
            fontSize=15.sp, lineHeight=20.sp, textAlign=TextAlign.Center)
    }
}

@Composable
internal fun ArcLabel(label: String, modifier: Modifier = Modifier, tint: Color = Brass) {
    Text(label.uppercase(Italian), modifier, color=tint,fontWeight=FontWeight.SemiBold,letterSpacing=1.65.sp,
        fontSize=11.sp,lineHeight=16.sp)
}

@Composable
internal fun Frame(modifier:Modifier=Modifier,content:@Composable ColumnScope.()->Unit) {
    Column(modifier.fillMaxWidth().clip(CutCornerShape(11.dp))
        .background(Brush.linearGradient(listOf(Color(0xF41D2B3D),Color(0xF50C1525))))
        .border(.8.dp, Brush.linearGradient(listOf(Brass.copy(alpha=.65f), Bronze.copy(alpha=.23f),Brass.copy(alpha=.45f))),
            CutCornerShape(11.dp)).padding(15.dp),verticalArrangement=Arrangement.spacedBy(9.dp),content=content)
}

internal enum class Tab(val title:String, val relic:RelicKind){
    TODAY("Oggi",RelicKind.SUN), CALENDAR("Agenda",RelicKind.CALENDAR), KINGDOM("Regno",RelicKind.CASTLE),
    HABITS("Rituali",RelicKind.FEATHER),
    MAGIC("Magia",RelicKind.ORRERY), PROFILE("Profilo",RelicKind.CAMEO)
}

@Composable
internal fun ArcNavigation(tab:Tab,onTab:(Tab)->Unit) {
    Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xFF1D2839),Ink)))) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(giltLine))
        Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
            Tab.entries.filter { it != Tab.HABITS }.forEach { item ->
                val selected = item==tab || (tab==Tab.HABITS && item==Tab.CALENDAR)
                Column(Modifier.weight(1f).selectable(selected,role=Role.Tab,onClick={ onTab(item) })
                    .drawBehind {
                        if (selected) {
                            drawRect(Brush.radialGradient(listOf(Brass.copy(alpha=.24f),Color.Transparent),
                                center = Offset(size.width/2,0f),radius=size.height*1.1f))
                            drawLine(Brass, Offset(size.width*.19f,0f), Offset(size.width*.81f,0f),2.dp.toPx())
                        }
                    }.padding(top=6.dp,bottom=7.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                    Box(Modifier.height(36.dp),contentAlignment=Alignment.Center) {
                        Relic(item.relic,Modifier.size(if (selected || item==Tab.KINGDOM) 36.dp else 30.dp)
                            .alpha(if(selected)1f else .86f))
                    }
                    Text(item.title,color=if(selected) Parchment else Color(0xFFCED3DC),
                        fontFamily=Titles, fontWeight=FontWeight.SemiBold, fontSize=12.sp,lineHeight=18.sp)
                }
            }
        }
    }
}
