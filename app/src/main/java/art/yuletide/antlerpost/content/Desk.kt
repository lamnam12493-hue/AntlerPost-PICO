package art.yuletide.antlerpost.content

import androidx.compose.runtime.*
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import art.yuletide.antlerpost.R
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
    var pals by mutableIntStateOf(0); private set
    var recover by mutableStateOf(false); private set
    var notes by mutableIntStateOf(0); private set
    var hint by mutableIntStateOf(-1); private set
    var ending by mutableStateOf(Finale.HEARTH); private set
    private var pending:Dispatch?=null
    private var due=0.0
    fun detach(){
        pending=null; finished=false; pals=0; recover=false; notes=0; hint=-1; stamps=0; route=emptyList(); ready=false; repeat=false; duet=false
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
        pals=p.pals
        recover=p.canResume
        notes=p.signature.size
        hint=p.seeking
        ready=p.atRest && pending==null
        repeat=ready && p.canRepeat()
        duet=ready && route.size>=2 && p.choir.pairAge>1.554 && p.rail.age>.32 && p.rail.canPlay(route.last())
        return received
    }
}

private val cream=Color(0xfffff7e4)
private val sand=Color(0xfff4e4bf)
private val pine=Color(0xff123249)
private val text=Color(0xff285b62)
private val red=Color(0xffa33222)
private val cherry=Color(0xffca422e)
private val green=Color(0xffcae1ce)
private val water=Color(0xff41646d)
private val pale=Color(0xffe4d8c0)
private val people=listOf("雪兔","小狐狸","小驯鹿","小白熊","知更鸟")
private val friends=listOf(R.drawable.friend0,R.drawable.friend1,R.drawable.friend2,R.drawable.friend3,R.drawable.friend4)
private val night=listOf(R.drawable.night0,R.drawable.night1,R.drawable.night2)

@Composable private fun Label(value:String, size:Int=18, color:Color=pine, bold:Boolean=false){
    BasicText(value, style=TextStyle(color=color,fontSize=size.sp,
        fontWeight=if(bold) FontWeight.Bold else FontWeight.Normal),maxLines=1)
}
@Composable private fun Key(value:String,on:Boolean=true,hot:Boolean=false,action:()->Unit){
    Box(Modifier.height(50.dp).clip(RoundedCornerShape(26.dp))
        .background(if(hot&&on)cherry else if(on)sand else pale)
        .clickable(enabled=on,onClick=action).padding(horizontal=19.dp),contentAlignment=Alignment.Center){
        Label(value,19,if(!on)water else if(hot)cream else text,true)
    }
}
@Composable private fun Card(title:String, note:String, back:(()->Unit)?=null, body:@Composable ColumnScope.()->Unit){
    val nav=LocalSpatialNavigator.current
    Column(Modifier.fillMaxSize().clip(RoundedCornerShape(31.dp))
        .background(Brush.verticalGradient(listOf(cream,Color(0xffffedcc))))
        .padding(24.dp,18.dp),verticalArrangement=Arrangement.SpaceBetween,horizontalAlignment=Alignment.CenterHorizontally){
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,
            verticalAlignment=Alignment.CenterVertically){
            if(back!=null)Key("返回"){back()}
            Column{
                Label(title,27,pine,true)
                if(note.isNotEmpty())Label(note,17,water)
            }
            Key("收起"){ nav.closeWindowContainer() }
        }
        body()
    }
}
@Composable private fun Picture(id:Int,description:String,w:Int,h:Int,won:Boolean=true) {
    val dim=remember { ColorFilter.colorMatrix(ColorMatrix().apply{ setToSaturation(.02f) }) }
    Image(painterResource(id),description,Modifier.size(w.dp,h.dp),alpha=if(won)1f else .43f,
        colorFilter=if(won)null else dim)
}
private enum class Page { RESULT, FRIENDS, HOME, CARD }

@Composable internal fun LetterBox(d:Desk){
    val nav=LocalSpatialNavigator.current
    val size=d.route.size
    val done=d.finished&&size==8
    val total=d.stamps.countOneBits()
    val found=d.pals.countOneBits()
    var page by remember(done){mutableStateOf(if(done)Page.RESULT else Page.HOME)}
    fun resume()=d.send(Dispatch.replayLastThree(),nav)
    if(page==Page.CARD && found==5){
        Card("雪镇好朋友","可以用系统截图保存这份合影",{page=Page.FRIENDS}){
            Picture(R.drawable.winter_friends,"雪镇好朋友合影",450,288)
        }
    }else if(page==Page.FRIENDS){
        Card("我的收藏","已存到本机",{page=if(done)Page.RESULT else Page.HOME}){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
                Column(Modifier.width(100.dp)){
                    Label("夜空邮票",19,text,true)
                    Label("$total / 3",18,red,true)
                }
                for(stamp in Finale.entries){
                    val won=d.stamps and stamp.bit!=0
                    Column(Modifier.width(136.dp),horizontalAlignment=Alignment.CenterHorizontally){
                        Picture(night[stamp.ordinal],stamp.title,98,74,won)
                        Label(stamp.title,17,if(won)pine else water,won)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
                Column(Modifier.width(100.dp)){
                    Label("动物朋友",19,text,true)
                    Label("$found / 5",18,red,true)
                }
                repeat(5){i->
                    val met=d.pals and (1 shl i)!=0
                    Column(Modifier.width(81.dp).clip(RoundedCornerShape(19.dp)).clickable(enabled=d.ready){
                        d.send(Dispatch.findFriend(i),nav)
                    },horizontalAlignment=Alignment.CenterHorizontally){
                        Picture(friends[i],"找"+people[i],70,70,met)
                        Label(people[i],17,if(met)pine else water,met)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically){
                if(found==5)Key("看合影"){page=Page.CARD}
                else Label("点头像找它，找齐有合影",17,text,true)
                if(done&&total==3)Key("换首曲",d.ready){d.send(Dispatch.changeEnding(),nav)}
                if(done||d.recover)Key("继续送礼",d.ready,true){resume()}
            }
        }
    }else if(done && page==Page.RESULT){
        Card("收到一张夜空邮票",""){
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically){
                Picture(night[d.ending.ordinal],d.ending.title,151,119)
                Spacer(Modifier.width(22.dp))
                Column{
                    Label("夜空邮票   $total / 3",19,red,true)
                    Label(d.ending.title,33,pine,true)
                }
            }
            Column(horizontalAlignment=Alignment.CenterHorizontally){
                Box(Modifier.width(344.dp).height(56.dp).clip(RoundedCornerShape(32.dp))
                    .background(if(d.ready)cherry else pale).clickable(enabled=d.ready){resume()},contentAlignment=Alignment.Center){
                    Label("继续送礼   ›",24,if(d.ready)cream else water,true)
                }
                Spacer(Modifier.height(5.dp))
                Label("保留 5 扇亮窗，再送 3 份换个结尾",17,text)
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){
                Key("我的收藏"){page=Page.FRIENDS}
                Key("回听与弹琴"){page=Page.HOME}
                Key("再玩完整一局",d.ready){d.send(Dispatch.fresh(),nav)}
            }
        }
    }else{
        val note=when{
            !d.ready -> if(size==8)"听完合奏，就能收下邮票" else "等礼物落地，再选下一户"
            size==0 -> "先寄给谁，谁领奏"
            done -> "点一扇窗，听它的回信"
            else -> "点暗窗寄礼物，点亮窗听回信"
        }
        Card(if(done)"小镇乐队" else "寄给谁？   $size / 8",note,if(done){{page=Page.RESULT}}else null){
            repeat(2){row->
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                    repeat(4){column->
                        val i=row*4+column
                        val seen=i in d.route
                        val on=if(seen)d.repeat else d.ready
                        Column(Modifier.width(132.dp).height(89.dp).clip(RoundedCornerShape(18.dp))
                            .background(if(!on)pale else if(seen)green else Color(0xfffffcf2))
                            .clickable(enabled=on){d.send(Dispatch(i),nav)},
                            verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){
                            Label(addresses[i],18,pine,true)
                            Spacer(Modifier.height(4.dp))
                            Label(if(seen)"重听 · "+voices[i] else voices[i]+"  →",16,if(seen)text else red)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
                Key("我的收藏"){page=Page.FRIENDS}
                if(d.recover)Key("接着上次送",d.ready,true){resume()}
                else if(size<2)Label("送两份就可以弹琴",17,text)
                else Label(if(d.notes==4)"四个音已收好" else "合奏两次，留下四个音",17,text)
                if(size>=2)Key("一起弹琴",d.duet,true){nav.openWindowContainer(Desk.PAIR,"duet")}
            }
        }
    }
}
@Composable internal fun Duet(d:Desk){
    val nav=LocalSpatialNavigator.current
    val route=d.route
    var left by remember(route){ mutableIntStateOf(0) }
    var right by remember(route){ mutableIntStateOf(1) }
    Card("一起弹琴","左右各选一件乐器，再按合奏"){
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
                        .background(if(selected)text else if(i==null)pale else Color(0xfffffcf2))
                        .clickable(enabled=i!=null){ if(side==0)left=n else right=n },
                        verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){
                        Label(if(i!=null)voices[i] else "·",18,if(selected)cream else pine,true)
                        Label(if(i==null)"待回信" else "第 ${n+1} 封",16,if(selected)cream else water)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
            Label(if(d.duet)"四音回信   "+d.notes+" / 4" else "等琴声落下",18,text)
            Key("合奏",d.duet && right<route.size,true){d.send(Dispatch(route[left],route[right]),nav)}
        }
    }
}
