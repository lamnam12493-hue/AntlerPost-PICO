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

internal val addresses=StoryStar.homes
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
    var picture by mutableIntStateOf(0); private set
    var invited by mutableStateOf(false); private set
    var destination by mutableIntStateOf(0); private set
    var opening by mutableIntStateOf(0); private set
    fun request(which:Int=0){destination=which;opening++}
    var recover by mutableStateOf(false); private set
    var notes by mutableIntStateOf(0); private set
    var hint by mutableIntStateOf(-1); private set
    var ending by mutableStateOf(Finale.HEARTH); private set
    var guide by mutableIntStateOf(-1); private set
    var checkpoint by mutableStateOf(""); private set
    var mailStep by mutableStateOf(SnowMail.Step.QUIET); private set
    var sender by mutableIntStateOf(0); private set
    var song by mutableStateOf(false); private set
    var echoAgain by mutableStateOf(false); private set
    var charms by mutableStateOf(0); private set
    var caption by mutableStateOf(""); private set
    var docked by mutableStateOf(false); private set
    private var pending:Dispatch?=null
    private var due=0.0
    fun detach(){
        guide=-1;checkpoint="";mailStep=SnowMail.Step.QUIET;sender=0;song=false;echoAgain=false;charms=0;caption="";docked=false
        pending=null; finished=false; picture=0; invited=false; destination=0; pals=0; recover=false; notes=0; hint=-1; stamps=0; route=emptyList(); ready=false; repeat=false; duet=false
    }
    fun send(message:Dispatch,nav:SpatialNavigator) {
        if(pending!=null || (!ready && !(mailStep!=SnowMail.Step.QUIET && message.partner == -8)))return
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
        pals=p.pals;picture=p.mail.studio.picture;invited=p.mail.studio.invited
        recover=p.canResume
        notes=p.signature.size
        hint=p.seeking
        guide=p.starGuide.kind
        checkpoint=p.bookmark
        mailStep=p.mail.step
        sender=if(p.mail.active)p.mail.voice else p.mail.nextAnimal
        song=p.mail.previous!=null
        echoAgain=p.mail.step==SnowMail.Step.SENT && !p.mail.replaying && !p.mail.garland.precise
        charms=p.mail.garland.count
        caption=if(p.mail.active)p.mail.caption(false) else ""
        docked= !p.ride.moving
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
private val people=WinterPost.animals
private val friends=listOf(R.drawable.friend0,R.drawable.friend1,R.drawable.friend2,R.drawable.friend3,R.drawable.friend4,R.drawable.friend5)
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
private enum class Page { RESULT, FRIENDS, HOME, CARD, STORY, POST }

@Composable private fun PostRoom(d:Desk,nav:SpatialNavigator,back:()->Unit){
    val who=people[d.sender]
    val active=d.mailStep!=SnowMail.Step.QUIET
    val sent=d.mailStep==SnowMail.Step.SENT
    fun mail(key:Int)=d.send(Dispatch.mail(key),nav)
    Card(if(active)"给"+who+"的回信" else who+"来信了",
        if(active)d.caption else if(d.charms==6)"六件都来啦！碰邮局的红袜子。" else "照着左右敲，收一件挂饰　"+d.charms+" / 6",if(active)null else back) {
        Picture(friends[d.sender],who,130,122)
        if(active){
            Label(if(sent)"下次合奏，留意开头的几声铃。" else "收起这张卡，敲左右铃就能回信。",18,text,true)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly) {
                Key("回雪镇"){mail(SnowMail.LEAVE)}
                Key(if(d.echoAgain)"再敲一次" else "再听一遍",d.mailStep!=SnowMail.Step.DUET){mail(if(d.echoAgain)SnowMail.RETRY else SnowMail.REPEAT)}
                if(sent)Key("拆下一封",true,true){mail(SnowMail.START)}
            }
        } else {
            Label("身后有座小邮局，想坐着玩就把它转到面前。",18,text,true)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){
                if(d.song)Key("听我的回信",d.ready && d.docked){mail(SnowMail.LAST)}
                Key("留在这儿敲铃",d.ready && d.docked){mail(SnowMail.START)}
                Key("转向邮局",d.ready && d.docked,true){d.send(Dispatch.visit(),nav)}
            }
        }
    }
}

@Composable private fun StoryCard(d:Desk,nav:SpatialNavigator,story:Int,back:()->Unit){
    val stamp=Finale.entries[story]
    val i=StoryStar.choice(story,StoryStar.preview(d.route,d.checkpoint))
    val clear=d.guide==story && !d.finished
    val words=StoryStar.line(i)
    val line=words.indices.filter{words[it] in "。！，" && it<words.lastIndex}
        .minByOrNull{kotlin.math.abs(it-words.length/2)}?:-1
    Card(stamp.title,if(d.stamps and stamp.bit==0)"一张还没寄到的邮票" else "雪镇的故事",back){
        Picture(night[story],stamp.title,145,112)
        Column(horizontalAlignment=Alignment.CenterHorizontally){
            if(line>=0)Label(words.take(line+1),19,text)
            Label(words.drop(line+1),20,pine,true)
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){
            if(d.finished && d.stamps==Finale.ALL)Key("重听这一首",d.ready){d.send(Dispatch.listen(story),nav)}
            Key(when {clear->"让星星歇一歇";i<0->"下一场替我留窗";else->"请星星带路"},d.ready,true){
                d.send(Dispatch.follow(if(clear)-1 else story),nav)
            }
        }
    }
}

@Composable internal fun LetterBox(d:Desk){
    val nav=LocalSpatialNavigator.current
    val size=d.route.size
    val done=d.finished&&size==8
    val total=d.stamps.countOneBits()
    val found=d.pals.countOneBits()
    var page by remember(done,d.opening){mutableStateOf(when{
        d.destination==2&&d.picture>0->Page.CARD
        d.destination==1->Page.FRIENDS
        done->Page.RESULT
        else->Page.HOME
    })}
    fun resume()=d.send(Dispatch.replayLastThree(),nav)
    var story by remember{mutableIntStateOf(0)}
    if(page==Page.POST || d.mailStep!=SnowMail.Step.QUIET){
        PostRoom(d,nav){page=if(done)Page.RESULT else Page.HOME}
    }else if(page==Page.STORY){
        StoryCard(d,nav,story){page=Page.FRIENDS}
    }else if(page==Page.CARD && d.picture!=0){
        var chosen by remember(d.opening,d.picture){mutableIntStateOf(d.picture)}
        val title=when(chosen){7->"邮差也入镜";6->"六位朋友";else->"第一张合影"}
        val photo=when(chosen){7->R.drawable.winter_postman;6->R.drawable.winter_skates;else->R.drawable.winter_friends}
        var closeup by remember(d.opening,chosen){mutableStateOf(false)}
        if(closeup){
            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(21.dp)).background(cream)
                .clickable(onClickLabel="缩回合影"){closeup=false},contentAlignment=Alignment.Center){
                Picture(photo,"点一下缩回"+title,566,377)
            }
        }else Card(title,when(chosen){7->"这回，信封上写着邮差的名字";6->"冰上多了两道弯，小企鹅赶上啦";else->"那天，小企鹅还在等湖面结冰"},{page=Page.FRIENDS}){
            Box(Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClickLabel="放大合影"){closeup=true}){
                Picture(photo,title,369,246)
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){
                if(d.pals and Town.EARLY_PICTURE==Town.EARLY_PICTURE)Key("第一张",chosen!=5){chosen=5}
                if(found==6)Key("六位朋友",chosen!=6){chosen=6}
                if(d.picture==7)Key("邮差也在",chosen!=7){chosen=7}
                else Key(if(d.invited)"请邮差入镜" else "去邮局",d.docked&&d.ready,true){d.send(Dispatch.visit(),nav)}
            }
        }
    }else if(page==Page.FRIENDS){
        Card("我的收藏","点邮票读故事，点头像找朋友",{page=if(done)Page.RESULT else Page.HOME}){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
                Column(Modifier.width(100.dp)){
                    Label("夜空邮票",19,text,true)
                    Label("$total / 3",18,red,true)
                }
                for(stamp in Finale.entries){
                    val won=d.stamps and stamp.bit!=0
                    Column(Modifier.width(136.dp).clip(RoundedCornerShape(15.dp)).clickable{
                        story=stamp.ordinal;page=Page.STORY
                    },horizontalAlignment=Alignment.CenterHorizontally){
                        Picture(night[stamp.ordinal],stamp.title,98,74,won)
                        Label(stamp.title,17,if(won)pine else water,won)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
                Column(Modifier.width(100.dp)){
                    Label("动物朋友",19,text,true)
                    Label("$found / 6",18,red,true)
                }
                repeat(6){i->
                    val met=d.pals and (1 shl i)!=0
                    Column(Modifier.width(71.dp).clip(RoundedCornerShape(19.dp)).clickable(enabled=d.ready){
                        d.send(Dispatch.findFriend(i),nav)
                    },horizontalAlignment=Alignment.CenterHorizontally){
                        Picture(friends[i],"找"+people[i],61,61,met)
                        Label(people[i],16,if(met)pine else water,met)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically){
                if(d.picture>0)Key("看合影"){page=Page.CARD}
                else Label("找齐六位有合影",17,text,true)
                Key("去邮局",d.ready&&d.docked){d.send(Dispatch.visit(),nav)}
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
                Key("去邮局",d.ready&&d.docked){d.send(Dispatch.visit(),nav)}
                Key("弹琴"){page=Page.HOME}
                Key("再玩完整一局",d.ready){d.send(Dispatch.fresh(),nav)}
            }
        }
    }else{
        val note=when{
            !d.ready -> if(size==8)"听完合奏，就能收下邮票" else "等礼物落地，再选下一户"
            size==6 -> "点一家先送，另一家压轴"
            d.guide>=0 -> "点红礼盒，星星会替你留窗"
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
                            val line=if(seen)"重听 · "+voices[i] else StoryStar.button(d.route,i).ifEmpty{voices[i]+"  →"}
                            Label(line,16,if(seen)text else red)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
                Key("我的收藏"){page=Page.FRIENDS}
                if(d.recover)Key("接着上次送",d.ready,true){resume()}
                Key("去邮局",d.ready && d.docked){d.send(Dispatch.visit(),nav)}
                Key("坐着回信",d.ready && d.docked){page=Page.POST}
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
