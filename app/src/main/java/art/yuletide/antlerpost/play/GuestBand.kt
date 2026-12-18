package art.yuletide.antlerpost.play

import kotlin.math.*

/** The friends already met join the opening bars. This is a miniature
 * performance, leaving the real walking targets and their hit areas alone. */
internal class GuestBand(private val post:Post) {
    private val parts=mutableListOf<Toy>()
    private fun piece(id:String,mesh:String,parent:String="")=post.item("guest$id",mesh,
        if(parent=="")"" else "guest$parent").also{parts.add(it)}
    private val bodies=listOf("hare","fox","courser","cubby","robin").mapIndexed{i,s->piece("Body$i",s)}
    private val snow=List(5){piece("Snow$it","clump")}
    private val light=List(5){piece("Light$it","auraOrb0")}
    private val base=List(5){piece("Ring$it","rim")}
    private val gold=List(5){piece("Star$it","focus")}
    private val bunny=piece("Bunny","hareHead","Body0")
    private val ears=List(2){piece("Ear$it","hareEar","Bunny")}
    private val fox=piece("Vixen","foxHead","Body1")
    private val tail=piece("Tail","foxTail","Body1")
    private val paws=List(4){piece("Paw$it","foxPaw","Body1")}
    private val stag=piece("Stag","courserHead","Body2")
    private val bell=piece("Bell","fawnBell","Body2")
    private val upper=List(4){piece("Leg$it","upperLeg"+(it/2),"Body2")}
    private val hooves=List(4){piece("Foot$it","lowerLeg","Leg$it")}
    private val bear=piece("Bear","cubHead","Body3")
    private val lamp=piece("Lamp","cubLamp","Body3")
    private val boots=List(2){piece("Boot$it","cubBoot","Body3")}
    private val wings=List(2){piece("Wing$it","robinWing","Body4")}
    private val scales=doubleArrayOf(1.04,1.13,.64,.83,1.93)
    private val lift=doubleArrayOf(.0,.0,.115,.0,.042)
    private var active=true
    private fun hide(){
        if(!active)return
        for(n in parts)n.shown=false
        active=false
    }
    private fun pose(i:Int,beat:Double,h:Double,t:Double) {
        val swing=sin(PI*beat)
        when(i){
            0->{
                bunny.pose(V(.0,.092,.01),spin(.098+.186*h,.196*swing,.087*swing))
                for(j in 0..1){
                    val d=j*2.0-1
                    ears[j].pose(V(d*.018,.029,-.006),spin(-.28-.27*h,.0,-d*(.32+.244*h)))
                }
            }
            1->{
                fox.pose(V(.0,.093,.027),spin(.061-.268*h,.22*swing,.155*swing))
                tail.pose(V(.0,.046,-.049),spin(.093-.485*h,.911+.331*cos(t*7),-.163*swing))
                for(j in 0..3){
                    val side=if(j%2==0)-1.0 else 1.0
                    val front=if(j<2)1.0 else -1.0
                    paws[j].pose(V(.019*side,.0326,.026*front-.01),spin(.657*swing*side*front-.416*h,.055*side,.131*side))
                }
            }
            2->{
                stag.pose(V(.078,.087-.017*h,.009),spin(.188+.256*h,1.14+.145*swing,.129*swing))
                bell.pose(V(.079,.036,.034),spin(z=.466*swing))
                for(j in 0..3){
                    val side=if(j%2==0)-1.0 else 1.0
                    val front=if(j<2)1.0 else -1.0
                    upper[j].pose(V(.047*front,-.012,.022*side),spin(z=.392*side*front*swing-.31*h*front))
                    hooves[j].pose(V(.0,-.043,.0),spin(z=.254*h))
                }
            }
            3->{
                bear.pose(V(.0,.154,.0),spin(-.039+.232*h,-.154*swing,.138*swing))
                lamp.pose(V(.057,.057+.035*h,.039),spin(.089,.0,.62*h+.167*swing))
                for(j in 0..1)boots[j].pose(V(.024*(2*j-1),.038,.001),spin(swing*(j-.5),.0,.049))
            }
            4->for(j in 0..1){
                val d=2.0*j-1
                wings[j].pose(V(.016*d,.008,-.01),spin(y=if(d>0).0 else PI,z=.826*sin(t*18.5)+.285))
            }
        }
    }
    private fun overRoof(m:SnowMail,party:Boolean) {
        for(piece in parts)piece.shown=false
        active=true
        val t=post.time
        val front=m.active&&m.front
        val elapsed=t-if(party)m.partyAt else m.openedAt
        for(i in bodies.indices){
            if(!party && i!=m.voice)continue
            val u=if(party)elapsed-.121*i else elapsed
            val a=pop(u/.55)*(if(party)1-smooth((elapsed-5.4+.07*i)/.55) else 1.0)
            if(a<=.0)continue
            val phase=u*2.35+.167*i
            val hit=pulse(t-m.last,.385)
            val joy=if(party) .9 else if(m.step==SnowMail.Step.DUET) .8 else .245
            val liftOnBeat=max(hit,max(.0,sin(PI*phase)).pow(2.0)*joy)
            val x=if(party)(2-i)*.111 else if(m.heart>0.0).112*m.heart else .0
            val h=if(party).266-abs(x)*.219 else .231-.17*abs(x)
            val d=if(front)1.36 else if(party).539 else .711
            val f=d*a
            val q=spin(-.084,if(front).0 else PI,.041*sin(t*3+i))
            val seat=post.ride.origin+if(front)V(-x*2.53,.092+.014*sin(t*3),-1.28)
                else V(x,h+.0044*cos(t*3.03+i)-.04*(1-a),.499+.01*sin(i+t))
            val s=f*scales[i]
            base[i].pose(seat,q,f*.91)
            snow[i].pose3(seat+V(.0,.008*f,.0),q,V(2.91,.88,2.21)*f)
            val glint=seat+q*V(-.067,.027,.03)*f
            light[i].pose(glint,q,f*(5.13+hit))
            gold[i].pose(glint,q*spin(z=.297*sin(phase*PI)),f*(1.31+hit))
            val rot=q*spin(.125-.128*liftOnBeat,if(i==2)-1.09 else .135*sin(t*3.16+i),.08*cos(phase*PI))
            val offset=V(if(i==2)-.017 else .0,lift[i]*scales[i]+.013+.029*liftOnBeat,.012)*f
            bodies[i].pose(seat+q*offset,rot,s)
            pose(i,phase,liftOnBeat,t)
        }
    }
    fun paint(){
        val m=post.mail
        val party=!m.active && post.time-m.partyAt<6.02 && !post.inConcert
        if(m.active||party){overRoof(m,party);return}
        val t=post.songTime
        if(!post.inConcert || post.pals==0 || t<.38 || t>6.02){hide();return}
        active=true
        val d=1.48
        val level=post.skyScore
        val room=post.choir.skyRoom
        var index=0
        for(i in bodies.indices){
            if(post.pals and (1 shl i)==0)continue
            val phase=(t-.39)/Town.TICK-.79*index
            val fade=pop(phase/1.4)*(1-smooth((t-5.03-.094*index)/.601))
            val x=(index-(post.palCount-1)*.5)*.239
            val h=max(.0,sin(PI*phase)).pow(2.0)
            val e=level.energy*.55+level.shimmer*.35
            val y=.215+.107*room-.092*abs(x)+.014*cos(t*2.4+i)
            val v=V(x,y-.056*(1-fade),-1+.057*x*x)
            val seat=post.ride.origin+v*d
            val q=spin(-.171,.0,.059*sin(t*3+i))
            val u=fade*d
            base[i].pose(seat,q,u*.865)
            snow[i].pose3(seat+V(.0,.007,.0),q,V(2.52,.874,2.001)*max(.001,u),u>.001)
            val glint=seat+V(-.077,.033,.049)*u
            gold[i].pose(glint,spin(z=.307*cos(phase*PI)),u*(1.33+.62*h+e))
            light[i].pose(glint,identity,u*(4.67+1.79*h+e))
            val s=scales[i]*u*(.98+.036*e)
            val rot=spin(.133-.091*h,-x*.645+(if(i==2)-1.094 else .087*sin(t*3+i)),.111*cos(phase*PI))
            val offset=if(i==2)V(-.015,.0,.0) else Z
            bodies[i].pose(seat+offset+V(.0,lift[i]*s+(.019+.028*h+.01*e)*u,.014),rot,s)
            if(s>.001)pose(i,phase,h,t)
            index++
        }
    }
}
