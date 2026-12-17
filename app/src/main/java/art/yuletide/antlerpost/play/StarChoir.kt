package art.yuletide.antlerpost.play

import kotlin.math.*

/** Notes are passed between the sleigh and the actual chimney. Any pair
 * across the two antlers can play a small call and response. The same eight
 * strings draw the star tree at the end of the performed score. */
class StarChoir(private val post:Post) {
    private val concert=SnowConcert(post)
    private val lines=List(8){post.item("musicString$it","auraDuet$it")}
    private val beads=List(8){post.item("skyChime$it","auraThread$it")}
    private val flake=post.item("snowDuet")
    private val frost=post.item("snowDuetLight","auraSnowDuet","snowDuet")
    private val boughs=List(3){post.item("spiral$it","auraSpiral$it")}
    private val crown=post.item("winterCrown")
    private val rays=post.item("winterLight","auraCoronet","winterCrown")
    private val dust=post.item("skyPollen","auraGlitter")
    private var first=-1
    private var second=-1
    private var actor=-1
    private var previous=-24.0
    // Normalised spare vertical field of view. Change only the meeting point
    // and its ornaments, so the strings remain tied to the real chimneys.
    var skyRoom=.0
        set(value){ field=value.unit() }
    private val rate=DoubleArray(8){1.0}
    private val reply=DoubleArray(8){-24.0}
    private val answer=DoubleArray(8){1.0}
    private val sound=Array(8){"glass"}
    private var onset=-24.0
    private var part=0
    private var solo=false
    val pairAge get()=post.time-onset
    val paired get()=first>=0&&pairAge<2.22
    val treeLevel get()=if(!post.inConcert).0 else smooth((post.songTime-7.42)/1.973)*(1-smooth((post.songTime-11.58)/1.471))
    fun reset(){
        first=-1;second=-1;actor=-1;solo=false;part=0;onset=-24.0;previous=-24.0
        rate.fill(1.0);reply.fill(-24.0);answer.fill(1.0)
    }
    fun strike(i:Int,pitch:Int){
        val t=post.time
        val last=actor
        actor=i
        val note=when{pitch<67->pitch+12;pitch>83->pitch-12;else->pitch}
        rate[i]=2.0.pow((note-72)/12.0)
        solo=pairAge>1.24
        if(last>=0 && last!=i && (post.rail.slot(last)<4)!=(post.rail.slot(i)<4) &&
            t-previous<=.319 && pairAge>1.554){
            first=last;second=i;onset=t;part=0;solo=false
        }
        previous=t
    }
    private fun echo(i:Int,key:String,level:Double){
        reply[i]=post.time;answer[i]=rate[i];sound[i]=key
        val layer=if(post.inConcert).28 else if(post.lastNote<1.278).61 else 1.0
        post.sound(key,Town.mouths[i],level*layer,answer[i])
    }
    fun tick(){
        if(actor<0)return
        if(solo&&post.time-previous>=.702){
            solo=false
            if(post.phase!=Phase.FLY)echo(actor,if(actor==3||actor==4||actor==6)"strings" else "glass",.216)
        }
        if(first<0)return
        if(part==0 && pairAge>=.633){
            echo(first,"strings",.452);part++
        }
        if(part==1 && pairAge>=.787){
            echo(second,"glass",.404);part++
        }
    }
    fun power(i:Int):Double{
        val dt=post.time-reply[i]
        return if(dt<2.951)Resonance.read(Resonance.effects.getValue(sound[i]),dt*answer[i]) else .0
    }
    private fun roof(i:Int)=Town.mouths[i]+V(.0,.137*Town.size(i),.024)
    private fun stitch(i:Int,origin:V,tip:V,travel:Double,strength:Double){
        if(travel<=.007||strength<=.012)return
        val a=origin.mix(tip,travel)
        val shift=a-origin
        val len=shift.length()
        if(len<.002)return
        // Unit X of a sculpted, braided thread. The end points lie exactly
        // on the two sources in 3-D, including from an outer snow stop.
        lines[i].pose3(origin.mix(a,.5),alongX(shift),
            V(len,min(1.588,len*.844)*strength,max(.002,len*.448*strength)))
    }
    private fun together(){
        val t=pairAge
        if(!paired||t<.47)return
        val origin=post.ride.origin
        val a=roof(first)-origin;val b=roof(second)-origin
        val x=((-a.x/a.z-b.x/b.z)*.336).coerceIn(-.551,.551)
        val y=max(.314,max(-a.y/a.z,-b.y/b.z)+.104)+.592*skyRoom
        val bloom=1.0+.992*skyRoom
        val p=origin+V(x,y+.033*sin(t*2.2-1.34),-1.0)*2.191
        val da=power(first);val db=power(second)
        val reach=smooth((t-.476)/.537)
        val fade=1-smooth((t-1.217)/.799)
        for(side in 0..1){
            val i=if(side==0)first else second
            val u=smooth((t-.467-.054*side)/.532)
            val v=smooth((t-1.226-.068*side)/.668)
            val emitter=roof(i)
            val tail=emitter.mix(p,v)
            stitch(i,tail,p,u,fade*(.915+.423*max(da,db)))
            // The two house colours survive the collision. Their interval
            // controls the orbit and reversing the chord reverses the spin.
            val pass=smooth((t-1.04)/.337)
            val dim=1-smooth((t-1.633)/.459)
            val gap=post.rail.slot(second)-post.rail.slot(first)
            val angle=PI*side+sign(gap.toDouble())*(t-1.038)*(2.793+.234*abs(gap))+.419*i*(1-pass)
            val ring=V(cos(angle),sin(angle),.212*sin(angle*2))*(pass*.143*bloom)
            val star=emitter.mix(p,u)+ring
            beads[i].pose(star,spin(z=t),(4.317*pulse(u,1.0)+3.711*pass*dim)*bloom)
        }
        val dustLevel=pop((t-.898)/.328)*(1-smooth((t-1.628)/.512))
        flake.pose(p,spin(.113*cos(3*t),-.41*sin(t*3.12),t*1.632),dustLevel*bloom*(.887+.228*(da+db)))
        frost.pose(V(.0,.0,-.012),spin(z=-t*1.27),.948+.467*db+.218*reach)
    }
    private fun coda(){
        val s=post.songTime
        val t=s-Town.cueAt(5)
        val fade=1-smooth((s-11.623)/1.422)
        val d=3.467
        val size=.387*d*(1+.976*skyRoom)
        val root=post.ride.origin+V(-.037,.193+.229*skyRoom,-1.0)*d
        val level=post.skyScore
        val e=level.energy
        var top=.0
        for(k in 0..2){
            val run=t-.398-.601*k
            val rise=smooth(run/.721)
            val breath=when(k){0->level.low;1->e;else->level.shimmer}
            val zoom=1.0-.224*k
            val thickness=size*zoom*(.945+.099*breath)
            val yFactor=size*zoom*rise*fade
            val width=thickness*fade*pop(run/.552)
            boughs[k].pose3(root+V(.0,top,.0),spin(y=.362*s+k*1.473+.116*sin(2.25*s+k)),
                V(max(.0001,width),max(.0001,yFactor),max(.0001,width)),rise>.008&&fade>.007)
            top+=.336*yFactor
        }
        for(j in post.order.indices){
            val i=post.order[j]
            val h=.083+.087*j
            val r=(.383-.342*h)*size*fade
            val a=j*2.399966-.479*t
            val place=root+V(r*sin(a),size*h*fade+.019*sin(j+t*3.04),r*cos(a))
            val age=t-.153-.209*j
            val u=smooth(age/.613)
            val out=smooth((age-.652)/.455)
            val emitter=roof(i)
            val from=emitter.mix(place,out)
            val live=(1-out)*(.54+.239*e)
            stitch(i,from,place,u,live)
            val center=emitter.mix(place,u)
            val response=level.level[i]
            beads[i].pose(center,spin(z=t*.937),d*(1+.659*skyRoom)*(1.133+.671*response+.324*e)*pop(age/.223)*fade)
        }
        val star=s-Town.cueAt(7)
        val burst=pop(star/.291)*fade
        val flash=pulse(star-.563,.613)
        val point=root+V(.0,top+.022*size,.0)
        crown.pose(point,spin(.1*sin(s*2.32),.373*sin(2.14*s),.068*cos(t*3.08)),
            size*(1.087+.193*e+.148*flash)*burst)
        rays.pose(V(.0,.0,-.056),spin(z=t*.268),1.199+.417*flash+.293*level.shimmer)
        val flakes=pop((star+.183)/.823)*fade
        dust.pose(root+V(.0,-.077*t,.0),spin(y=-.132*s),size*(.983+.109*e)*flakes)
    }
    fun paint(){
        for(i in 0..7){lines[i].shown=false;beads[i].shown=false}
        flake.shown=false;crown.shown=false;dust.shown=false
        for(b in boughs)b.shown=false
        concert.paint()
        if(post.inConcert && post.songTime>=Town.cueAt(4)){
            if(post.finale==Finale.HEARTH && post.songTime>=Town.cueAt(5))coda()
        }else together()
    }
}
