package art.yuletide.antlerpost.content

import androidx.compose.runtime.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import art.yuletide.antlerpost.play.*
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import com.pico.spatial.ui.platform.containers.SpatialNavigator

internal val addresses=listOf("姜饼烤坊","雪兔邮局","圣诞玩具坊","企鹅冰鞋铺","小熊糖果铺","狐狸制琴坊","猫头鹰观星台","猫咪星灯铺")
internal val voices=listOf("马林巴","拨弦","八音盒","长笛","单簧管","小提琴","钟琴","竖琴")

internal class Desk {
    companion object {
        const val MAIL="AntlerMail"
        const val PAIR="AntlerDuet"
    }
    var route by mutableStateOf(emptyList<Int>()); private set
    var ready by mutableStateOf(false); private set
    var repeat by mutableStateOf(false); private set
    var duet by mutableStateOf(false); private set
    var stamps by mutableIntStateOf(0); private set
    var finished by mutableStateOf(false); private set
    var quick by mutableStateOf(false); private set
    var reserve by mutableIntStateOf(-1); private set
    var ending by mutableStateOf(Finale.HEARTH); private set
    private var pending:Dispatch?=null
    private var due=0.0
    fun detach(){
        pending=null; finished=false; quick=false; reserve=-1; stamps=0; route=emptyList(); ready=false; repeat=false; duet=false
    }
    fun send(message:Dispatch,nav:SpatialNavigator) {
        if(!ready || pending!=null)return
        pending=message;due=.38;ready=false;duet=false;repeat=false
        nav.closeWindowContainer(PAIR)
        nav.closeWindowContainer(MAIL)
    }
    fun sync(p:Post,dt:Double):Dispatch? {
        var received:Dispatch?=null
        pending?.let {
            due-=dt
            if(due<=0.0){
                if(it.applyTo(p))received=it
                pending=null
            }
        }
        if(route!=p.order)route=p.order.toList()
        stamps=p.stamps
        finished=p.phase==Phase.TREE && !p.inConcert
        ending=p.finale
        quick=p.shortRound
        if(route.size<8)reserve=p.reserved
        ready=p.atRest && pending==null
        repeat=ready && p.canRepeat()
        duet=ready && route.size>=2 && p.choir.pairAge>1.554 && p.rail.age>.32 && p.rail.canPlay(route.last())
        return received
    }
}

private val cream=Color(0xfffff4d9)
private val amber=Color(0xffffce80)
private val water=Color(0xffa8e4dc)
private val pine=Color(0xff123049)
private val blue=Color(0xff244861)
private val green=Color(0xff166565)

@Composable private fun Label(text:String, size:Int=18, color:Color=cream, bold:Boolean=false){
    BasicText(text, style=TextStyle(color=color,fontSize=size.sp,
        fontWeight=if(bold) FontWeight.Bold else FontWeight.Normal),maxLines=1)
}
@Composable private fun Key(text:String,on:Boolean=true,hot:Boolean=false,action:()->Unit){
    Box(Modifier.height(54.dp).clip(RoundedCornerShape(26.dp))
        .background(if(hot && on) amber else blue).clickable(enabled=on,onClick=action)
        .padding(horizontal=22.dp),contentAlignment=Alignment.Center){
        Label(text,19,if(!on)Color(0xffb1c3ce) else if(hot)pine else cream,true)
    }
}
@Composable private fun Card(title:String, note:String, body:@Composable ColumnScope.()->Unit){
    val nav=LocalSpatialNavigator.current
    Column(Modifier.fillMaxSize().clip(RoundedCornerShape(32.dp))
        .background(Brush.verticalGradient(listOf(Color(0xff103e52),Color(0xff091e38))))
        .padding(24.dp,20.dp),verticalArrangement=Arrangement.SpaceBetween){
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,
            verticalAlignment=Alignment.CenterVertically){
            Column{
                Label(title,28,cream,true)
                Label(note,17,water)
            }
            Key("收起"){ nav.closeWindowContainer() }
        }
        body()
    }
}
@Composable internal fun LetterBox(d:Desk){
    val nav=LocalSpatialNavigator.current
    val size=d.route.size
    val album=d.stamps.countOneBits()
    var browse by remember(d.finished){ mutableStateOf(false) }
    if(d.finished && !browse && size==8){
        val kept=Finale.retained(d.route)
        val reserved=d.route.filter{it !in kept}
        Card("小镇邮戳   $album / 3",if(album==3)"集齐了！换首曲，让同一队乐手演另一种结尾" else "重寄三份，留到最后的那一户决定结尾"){
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                for(stamp in Finale.entries){
                    val h=reserved.first{Finale.forHouse(it)==stamp}
                    Mark(stamp,d.stamps and stamp.bit != 0,stamp==d.ending,addresses[h].take(if(h==6)3 else 2))
                }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
                Key("重寄三份",d.ready,true){d.send(Dispatch.replayLastThree(),nav)}
                if(album==3)Key("换首曲",d.ready){d.send(Dispatch.changeEnding(),nav)}
                else Label("保留五封回信",17,water)
                Key("回听与合奏"){browse=true}
            }
        }
        return
    }
    val tip=when{
        d.finished -> "点已亮的窗重听，或打开双音雪花"
        !d.ready -> if(size==8)"听完合奏，就能收下邮戳" else "礼物在路上，稍等一会儿"
        size==0 -> "先点谁，谁领奏。最后一户决定结尾"
        d.quick || size>=5 -> "点暗窗就会寄出，想听的那一户留到最后"
        else -> "点暗窗寄礼物，点亮窗重听回信"
    }
    Card("回信柜   $size / 8      ·      邮戳   $album / 3",tip){
        repeat(2){row->
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                repeat(4){column->
                    val i=row*4+column
                    val n=d.route.indexOf(i)
                    val on=if(n<0)d.ready else d.repeat
                    val stamp=Finale.forHouse(i)
                    val save=n<0 && i==d.reserve && size in 5..6
                    val caption=when {
                        n>=0 && d.ready && !d.repeat -> "演奏中"
                        n>=0 -> ("${n+1} · "+voices[i])
                        size==7 -> "压轴 · "+stamp.emblem
                        save -> "留最后 · "+stamp.emblem
                        size>=5 -> "先寄 · "+stamp.emblem
                        else -> voices[i]+" · 寄"
                    }
                    Column(Modifier.width(134.dp).height(91.dp).clip(RoundedCornerShape(18.dp))
                        .background(when{!on->Color(0xff1a3345);save->Color(0xff664129);n<0->blue;else->green})
                        .clickable(enabled=on){ d.send(Dispatch(i),nav) },
                        verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){
                        Label(addresses[i],18,if(on)cream else Color(0xffb4cad3),true)
                        Spacer(Modifier.height(5.dp))
                        Label(caption,16,if(n<0 && !save)water else amber)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
            if(d.finished){
                Key("回到邮戳册"){browse=false}
            }else{
                Label(when{
                    !d.ready->"等小镇演完这一段"
                    size>=5 && d.reserve>=0 -> "点红礼盒帮你留「"+Finale.forHouse(d.reserve).emblem+"」"
                    size<2->"收到两封回信，就能合奏"
                    else->"合奏两次，给曲尾留四声回音"
                },18,amber)
            }
            Key("双音雪花  ›",d.duet,!d.finished){nav.openWindowContainer(Desk.PAIR,"duet")}
        }
    }
}
@Composable internal fun Duet(d:Desk){
    val nav=LocalSpatialNavigator.current
    val route=d.route
    var left by remember(route){ mutableIntStateOf(0) }
    var right by remember(route){ mutableIntStateOf(1) }
    Card("双音雪花","左右鹿角各选一种声音"){
        repeat(2){side->
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,
                verticalAlignment=Alignment.CenterVertically){
                Label(if(side==0)"左" else "右",20,water,true)
                repeat(4){index->
                    // ChimeRail alternates left and right for every new delivery.
                    val n=index*2+side
                    val i=route.getOrNull(n)
                    val selected=i!=null && n==if(side==0)left else right
                    Column(Modifier.width(98.dp).height(81.dp).clip(RoundedCornerShape(17.dp))
                        .background(if(selected)amber else blue)
                        .clickable(enabled=i!=null){ if(side==0)left=n else right=n },
                        verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){
                        Label(if(i!=null)voices[i] else "·",18,if(selected)pine else cream,true)
                        Label(if(i==null)"待回信" else "第 ${n+1} 封",16,if(selected)pine else water)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
            Label(if(d.duet)"合奏后，抬头看两束星光" else "等一等，琴声还在回荡",18,amber)
            Key("合奏",d.duet && right<route.size,true){d.send(Dispatch(route[left],route[right]),nav)}
        }
    }
}

/** Three perforated postmarks printed in the letter window. Each picture
 * echoes the geometry seen during its corresponding live performance. */
@Composable private fun Mark(ending:Finale, earned:Boolean, current:Boolean, home:String){
    val paper=if(earned)Color(0xffffeac4) else Color(0xff315570)
    val ink=when{
        !earned->Color(0xffabc3d1)
        ending==Finale.HEARTH->Color(0xff11715f)
        ending==Finale.TRAIN->Color(0xffa23536)
        else -> Color(0xff355da1)
    }
    val highlight=if(earned)Color(0xfff6bf45) else Color(0xff87aaba)
    val sea=Color(0xff16334b)
    Column(Modifier.width(174.dp).height(192.dp).clip(RoundedCornerShape(17.dp))
        .background(if(current) amber else Color(0xff24475c)).padding(3.dp)
        .clip(RoundedCornerShape(15.dp)).background(paper),
        verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){
        androidx.compose.foundation.Canvas(Modifier.size(158.dp,99.dp)){
            val s=size.width/158f
            fun xy(x:Float,y:Float)=androidx.compose.ui.geometry.Offset(x*s,y*s)
            fun dot(x:Float,y:Float,r:Float,c:Color=ink)=drawCircle(c,s*r,xy(x,y))
            fun line(x:Float,y:Float,a:Float,b:Float,w:Float,c:Color=ink)=
                drawLine(c,xy(x,y),xy(a,b),s*w,androidx.compose.ui.graphics.StrokeCap.Round)
            fun star(x:Float,y:Float,r:Float,c:Color){
                val points=androidx.compose.ui.graphics.Path()
                for(i in 0..9){
                    val z=if(i%2==0)r else r*.47f
                    val px=(x+z*kotlin.math.sin(i*Math.PI/5).toFloat())*s
                    val py=(y-z*kotlin.math.cos(i*Math.PI/5).toFloat())*s
                    if(i==0)points.moveTo(px,py) else points.lineTo(px,py)
                }
                points.close();drawPath(points,c)
            }
            for(j in 0..10){dot(5f+14.8f*j,4f,2.2f,ink.copy(alpha=.53f))}
            dot(79f,54f,42f,ink.copy(alpha=.12f))
            for(j in 0..27) {
                val a=j*Math.PI/14
                dot(79f+42f*kotlin.math.cos(a).toFloat(),54f+42f*kotlin.math.sin(a).toFloat(),1.17f)
            }
            when(ending){
                Finale.HEARTH->{
                    line(79f,35f,79f,82f,5f)
                    for(j in 0..2){
                        val w=12f+6f*j
                        line(79f,34f+j*12f,79f-w,47f+j*12f,7.2f)
                        line(79f,34f+j*12f,79f+w,47f+j*12f,7.2f)
                    }
                    star(79f,28f,10f,highlight)
                    dot(66f,56f,3f,highlight);dot(93f,68f,3f,highlight)
                }
                Finale.TRAIN->{
                    line(56f,58f,107f,58f,13f)
                    line(62f,41f,62f,54f,16f)
                    line(50f,37f,74f,37f,5f)
                    line(95f,51f,95f,41f,7f)
                    line(90f,40f,100f,40f,4f)
                    dot(62f,46f,4f,paper)
                    for(x in listOf(63f,85f,102f)){
                        dot(x,68f,if(x==63f)11f else 8f)
                        dot(x,68f,3.1f,highlight)
                    }
                    line(48f,79f,111f,79f,2f)
                    dot(95f,31f,3f,highlight);dot(87f,26f,4f,highlight)
                }
                Finale.AURORA->{
                    for(k in 0..7){
                        val a=k*Math.PI/4
                        val x=kotlin.math.cos(a).toFloat();val y=kotlin.math.sin(a).toFloat()
                        line(79f+7f*x,54f+7f*y,79f+29f*x,54f+29f*y,3.1f)
                        for(q in listOf(-1f,1f))
                            line(79f+16f*x,54f+16f*y,79f+22f*x-6f*q*y,54f+22f*y+6f*q*x,2.7f)
                        dot(79f+33f*x,54f+33f*y,2.4f,highlight)
                    }
                    star(79f,54f,13f,highlight)
                }
            }
            star(20f,33f,5f,ink);star(137f,76f,4f,highlight)
        }
        Label(ending.title,22,if(earned)sea else cream,true)
        Spacer(Modifier.height(3.dp))
        Label(when{current->"本局尾声";earned->"已收集";else->"最后寄给"+home},16,if(earned)ink else water,true)
    }
}
