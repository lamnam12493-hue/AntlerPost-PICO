package art.yuletide.antlerpost.play

import kotlin.math.*

/** The clue always names a real, still available window. Keep the marked
 * address for the auto courier but leave a deliberately aimed throw alone. */
internal class StoryStar(private val game:Post) {
    companion object {
        val homes=listOf("姜饼烤坊","雪兔邮局","圣诞玩具坊","企鹅冰鞋铺","小熊糖果铺","狐狸制琴坊","猫头鹰观星台","猫咪星灯铺")
        private val short=listOf("烤坊","邮局","玩具坊","冰鞋铺","糖果铺","制琴坊","观星台","星灯铺")
        /** A forecast for a deliberate seventh delivery. Automatic reservations
         * can disagree with it and are never modified by aiming. */
        fun lastAfter(order:List<Int>,now:Int):Int {
            if(order.size!=6 || now !in 0..7 || now in order)return -1
            return (0..7).firstOrNull { it!=now && it !in order }?:-1
        }
        fun button(order:List<Int>,now:Int):String {
            val last=lastAfter(order,now)
            if(last<0)return ""
            return if(Finale.forHouse(last)==Finale.forHouse(now))"先送这里"
            else "先送 · 看"+Finale.forHouse(last).emblem
        }
        private val leads=listOf(listOf(2,4),listOf(6,7,3),listOf(0,5,1))
        private val lines=listOf(
            "姜饼人把铁轨烤成了饼干。最后一份送到烤坊，小火车就出发。",
            "雪兔把最后一封信塞进了车票。最后一份留给邮局，等一声汽笛。",
            "玩具坊的小木马怕黑。把最后一份留给它，整棵树都会为它亮灯。",
            "企鹅想把冰鞋滑上天。最后一份送到冰鞋铺，天上就会开出冰花。",
            "小熊把糖果挂上了树。把最后一份留给糖果铺，听树灯一起唱歌。",
            "狐狸把琴弦铺成了铁轨。最后一份留给制琴坊，列车就能开上云端。",
            "听说，把最后一份礼物送给观星的猫头鹰，今晚的天空就会开花。",
            "小猫给星星留了一盏灯。把最后一份送到星灯铺，极光就能找到回家的路。")
        fun choice(kind:Int,used:List<Int>)=leads.getOrNull(kind)?.firstOrNull { it !in used } ?: -1
        fun line(i:Int)=lines.getOrNull(i)?:"它们的窗都亮了。听完这场，我会替你留一扇。"
        fun preview(order:List<Int>,bookmark:String):List<Int> = when {
            order.size==8 -> Finale.retained(order)
            order.isEmpty() && bookmark.length==10 -> Finale.retained(bookmark.take(8).map {it-'0'})
            else->order
        }
    }
    var kind=-1; private set
    private val star=game.item("letterStar","glintMint")
    private val halo=game.item("letterHalo","auraOrb3","letterStar")
    private val ring=game.item("letterCircle","auraOnset1","letterStar")
    private val pins=List(3){game.item("letterDrop$it","light3","letterStar")}
    private var proposed=-1
    private var since=-1.0
    private var line=""
    private val models=listOf("tree","snowDuet","train","flyingLetter").mapIndexed { i,shape->
        game.item("lastWindow$i",shape)
    }
    private val sparkle=game.item("lastWindowGlow","auraOrb0")
    private val path=List(3){game.item("lastWindowPath$it","light3")}
    val remaining:Int get()=if(game.phase==Phase.PULL&&game.time-since>=.108&&game.seeking<0)proposed else -1
    val forecast get()=if(remaining>=0)line else ""
    fun aim(now:Int){
        proposed=lastAfter(game.order,now)
        since=game.time
        if(proposed>=0){
            val rest=Finale.forHouse(proposed)
            val end=if(rest==Finale.forHouse(now))"压轴" else "带来"+rest.emblem
            line="先送"+short[now]+"，"+short[proposed]+end
        }else line=""
    }
    private fun preview(i:Int){
        for(m in models)m.shown=false
        if(i<0)for(p in path)p.shown=false
        sparkle.shown=false
        if(i<0)return
        val t=game.time
        val body=Finale.forHouse(i)
        val pick=if(Finale.forHouse(game.target)==body)3 else body.ordinal
        val roof=Town.mouths[i]
        val d=(-roof.z*.51).coerceIn(1.09,1.61)
        val seat=roof+V(.0,.192*d+.009*sin(4.3*t),.024)
        for(j in path.indices){
            val u=.153+.155*j
            path[j].pose(roof.mix(seat,u)+V(.008*sin(3*t+j),.0,.032),identity,d*(.63+.18*sin(6*t-j)))
        }
        val scale=d*(.77+.15*pop((t-since-.108)/.17))
        val yaw=atan2(game.ride.origin.x-seat.x,-seat.z)
        val glow=spin(y=yaw)
        sparkle.pose(seat+V(.0,.0,-.038),glow,11.7*scale)
        val toy=models[pick]
        when(pick){
            0 -> toy.pose(seat+V(.0,-.093*d,.0),spin(.11,yaw+.33*t,.056),scale)
            1 -> toy.pose(seat,glow*spin(z=t*.26),1.04*scale)
            2 -> toy.pose(seat+V(.0,-.034*d,.0),spin(.16,yaw-.19,.075),1.17*scale)
            else -> toy.pose(seat,glow*spin(z=.09),2.56*scale)
        }
    }
    val house:Int get()=choice(kind,game.order)
    val last get()=game.order.size==7
    fun clear(){kind=-1}
    fun keep(value:Int){kind=if(value in 0..2)value else -1}
    fun request(value:Int):Boolean {
        if(!game.atRest || value !in -1..2)return false
        if(value<0||value==kind && game.phase!=Phase.TREE){clear();return true}
        if((game.phase==Phase.TREE || game.canResume) && !game.reprise())return false
        kind=value
        game.stopFinding()
        game.sound("glass",Post.home,.39,1.26)
        return true
    }
    fun hint():String{
        val i=house
        return when{
            kind<0->""
            i<0->"这次先听完，下一场替你留窗"
            last->"轮到"+homes[i]+"啦，点星星送礼"
            else->"先送别家，"+homes[i]+"留到最后"
        }
    }
    fun paint(){
        val showLast=remaining
        preview(showLast)
        if(showLast>=0){star.shown=false;return}
        val i=house
        val show=i>=0 && game.seeking<0 && !game.mail.active && (game.phase==Phase.READY || game.phase==Phase.PULL)
        if(!show){star.shown=false;return}
        val t=game.time
        val scale=if(last)4.7 else 3.73
        val roof=Town.mouths[i]
        val pos=roof+V(.0,.202+.017*sin(3.22*t),.023)
        val f=(-roof.z*.457).coerceIn(.92,1.42)
        star.pose(pos,spin(.0,atan2(game.ride.origin.x-pos.x,-pos.z),.129*sin(2.117*t)),f*(scale+.32*cos(t*3.77)))
        halo.pose(V(.0,.0,-.002),identity,4.37+.67*sin(3*t))
        ring.pose(V(.0,.0,-.0009),spin(z=.218*t),.0217+.0019*sin(t*3.32))
        for(k in pins.indices)pins[k].pose(V(.0,-.021-.008*k,.0),identity,.158+.056*cos(t*5.2+k))
    }
}
