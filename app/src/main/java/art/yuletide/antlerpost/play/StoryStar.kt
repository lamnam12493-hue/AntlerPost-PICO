package art.yuletide.antlerpost.play

import kotlin.math.*

/** The clue always names a real, still available window. Keep the marked
 * address for the auto courier but leave a deliberately aimed throw alone. */
internal class StoryStar(private val game:Post) {
    companion object {
        val homes=listOf("姜饼烤坊","雪兔邮局","圣诞玩具坊","企鹅冰鞋铺","小熊糖果铺","狐狸制琴坊","猫头鹰观星台","猫咪星灯铺")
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
