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
    private var pending:Dispatch?=null
    private var due=0.0
    fun detach(){
        pending=null; route=emptyList(); ready=false; repeat=false; duet=false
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
    Card("回信柜   ·   ${d.route.size} / 8","点暗窗寄礼物，点亮窗重听回信"){
        repeat(2){row->
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                repeat(4){column->
                    val i=row*4+column
                    val n=d.route.indexOf(i)
                    val on=if(n<0)d.ready else d.repeat
                    Column(Modifier.width(134.dp).height(91.dp).clip(RoundedCornerShape(18.dp))
                        .background(if(n<0)blue else green)
                        .clickable(enabled=on){ d.send(Dispatch(i),nav) },
                        verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){
                        Label(addresses[i],18,cream,true)
                        Spacer(Modifier.height(5.dp))
                        Label(if(n<0)"寄礼物" else "${n+1} · ${voices[i]}",16,if(n<0)water else amber)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
            Label(when{
                !d.ready->"等小镇演完这一段"
                d.route.size<2->"收到两封回信，就能合奏"
                else->"选两扇窗，让琴音结成雪花"
            },18,amber)
            Key("双音雪花  ›",d.duet,true){nav.openWindowContainer(Desk.PAIR,"duet")}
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
