package art.yuletide.antlerpost.play

import kotlin.math.*

/** A sender practises their first phrase outside. The same pauses drive
 * the music in the post office. No extra sound competes with the duet. */
internal object SnowSteps {
    private val calls=List(6){BellSong.invitation(it,null)}
    private val onsets=calls.map{c->
        var time=.0
        DoubleArray(c.tune.length){k->val now=time;time+=c.gap(k);now}
    }
    fun beat(i:Int,dt:Double,side:Int=-1,duration:Double=.244):Double{
        if(dt<.0||dt>2.77)return .0
        val phrase=calls[i]
        var value=.0
        for(j in onsets[i].indices){
            if(side>=0 && BellSong.side(phrase.key(j))!=side)continue
            val t=dt-onsets[i][j]
            if(t in .0..duration)value=max(value,pulse(t,duration))
        }
        return value
    }
}

/** The skater carves an actual track. Both the predicted impact and shoe
 * position use point(t), so even a second parcel can meet a moving skater. */
internal class IceDance(private val p:Post) {
    private val tail=p.item("rinkScarf","skaterTail","runner")
    private val blade=p.item("rinkBlade","skaterBlade","runner")
    private val stroke=List(23){p.item("rinkDraw$it",if(it%4==0)"glintPink" else "auraOrb3")}
    private val dot=List(5){p.item("rinkChip$it",if(it%2==0)"glintMint" else "snowPetal")}
    private val prize=p.item("rinkPin","laceStar","runner")
    private fun loop(t:Double):V{
        val a=t*2*PI/6.97
        return V(.326+.087*sin(a),-.651-.008*cos(a),-1.222+.052*cos(a))
    }
    private fun curl(u:Double):V{
        val a=2*PI*u
        val x=sin(a)
        val y=(13*cos(a)-5*cos(2*a)-2*cos(3*a)-cos(4*a))/16
        return V(.348+.091*x*x*x,-.649,-1.19-.098*y)
    }
    fun point(t:Double):V{
        val dt=p.after(Town.RINK)+t-p.time
        if(dt !in .0..3.652)return loop(t)
        val w=smooth(dt/.579)*(1-smooth((dt-2.743)/.909))
        return loop(t).mix(curl(((dt-.57)/2.182).unit()),w)
    }
    fun dress(age:Double,leap:Double,tilt:Double){
        val t=p.time
        tail.pose(V(-.048,.056,-.014),spin(.3,.109+.421*sin(4.69*t),.23*sin(t*6.823)+.419*tilt-.361*leap),.777)
        blade.pose(V(.0,.001,.0),spin(y=.101*tilt),1.03)
        prize.pose(V(.013,.108,.038),spin(z=.123*sin(t)),.853,p.mail.garland.sings(5))
        if(age<4.81){
            for(i in stroke.indices){
                val u=i.toDouble()/stroke.size
                val elapsed=age-.57-2.182*u
                val a=pop(elapsed/.154)*(1-smooth((age-3.13-.37*u)/1.17))
                val v=curl(u)+V(.0,.0125,.0)
                stroke[i].pose(v,spin(-.314,.0,t*.953+i),a*(if(i%4==0).613 else 2.41+.275*cos(t*7.49+i)),elapsed>=.0)
            }
        }else for(n in stroke)n.shown=false
        for(i in dot.indices){
            val u=((t+.646*i)%3.485)/.788
            if(u>1||abs(tilt)<.117){dot[i].shown=false;continue}
            val v=point(t-u*.411)+V(-.019*tilt,.01+.044*pulse(u,1.0),.013)
            dot[i].pose(v,spin(z=t*2.34+i),(.391+.27*leap)*abs(tilt)*pulse(u,1.0))
        }
    }
}
