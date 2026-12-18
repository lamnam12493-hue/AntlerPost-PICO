package art.yuletide.antlerpost.play

import kotlin.math.*

/** The friends already met join the opening bars. This is a miniature
 * performance, leaving the real walking targets and their hit areas alone. */
internal class GuestBand(private val post:Post) {
    private val parts=mutableListOf<Toy>()
    private fun piece(id:String,mesh:String,parent:String="")=post.item("guest$id",mesh,
        if(parent=="")"" else "guest$parent").also{parts.add(it)}
    private val bodies=listOf("hare","fox","courser","cubby","robin","runner").mapIndexed{i,s->piece("Body$i",s)}
    private val snow=List(bodies.size){piece("Snow$it","clump")}
    private val light=List(bodies.size){piece("Light$it","auraOrb0")}
    private val base=List(bodies.size){piece("Ring$it","rim")}
    private val gold=List(bodies.size){piece("Star$it","focus")}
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
    private val skatingScarf=piece("Stream","skaterTail","Body5")
    private val shoesOnIce=piece("Edge","skaterBlade","Body5")
    private val glowLamp=piece("Warm","auraOrb0","Lamp")
    private val accents=List(2){piece("Cue$it",if(it==0)"glintMint" else "glintAmber")}
    private val scales=doubleArrayOf(1.04,1.13,.64,.83,1.93,1.17)
    private val lift=doubleArrayOf(.0,.0,.115,.0,.042,.0)
    private val postie=piece("Host","postie")
    private val bag=piece("Bag","mailBag","Host")
    private val cap=piece("Cap","mailCap","Host")
    private val shoes=List(2){piece("Shoe$it","mailBoot","Host")}
    private val arms=List(2){piece("Arm$it","mailSleeve","Host")}
    private val lineup=doubleArrayOf(-.083,.235,.140,-.210,.136,.068)
    private val heights=doubleArrayOf(.245,.208,.225,.211,.320,.241)
    private var active=true
    private fun hide(){
        if(!active)return
        for(n in parts)n.shown=false
        active=false
    }
    private fun pose(i:Int,beat:Double,h:Double,t:Double,left:Double=.0,right:Double=.0) {
        val emphasis=max(left,right)
        val towards=right-left
        val swing=sin(PI*beat)
        when(i){
            0->{
                bunny.pose(V(.0,.092,.01),spin(.098+.186*h-.151*emphasis,.166*swing+.314*towards,.087*swing-.159*towards))
                for(j in 0..1){
                    val d=j*2.0-1
                    val answer=max(if(j==0)left else right,if(post.mail.previous?.voice==0)post.mail.lift(j) else .0)
                    ears[j].pose(V(d*.018,.029,-.006),spin(-.28-.27*h+.43*answer,.0,-d*(.32+.244*h+.539*answer)))
                }
            }
            1->{
                fox.pose(V(.0,.093,.027),spin(.061-.268*h,.22*swing+.32*towards,.155*swing-.207*towards))
                tail.pose(V(.0,.046,-.049),spin(.093-.485*h,.898+.331*cos(t*7)+.622*towards,-.163*swing))
                for(j in 0..3){
                    val side=if(j%2==0)-1.0 else 1.0
                    val front=if(j<2)1.0 else -1.0
                    paws[j].pose(V(.019*side,.0326,.026*front-.01),spin(.657*swing*side*front-.416*h-(if(j==0)right else if(j==1)left else .0),.055*side,.131*side))
                }
            }
            2->{
                stag.pose(V(.078,.087-.017*h,.009),spin(.188+.256*h-.355*emphasis,1.14+.145*swing+.174*towards,.129*swing))
                bell.pose(V(.079,.036,.034),spin(z=.466*swing+.855*towards))
                for(j in 0..3){
                    val side=if(j%2==0)-1.0 else 1.0
                    val front=if(j<2)1.0 else -1.0
                    upper[j].pose(V(.047*front,-.012,.022*side),spin(z=.392*side*front*swing-.31*h*front))
                    hooves[j].pose(V(.0,-.043,.0),spin(z=.254*h))
                }
            }
            3->{
                bear.pose(V(.0,.154,.0),spin(-.039+.232*h-.206*emphasis,-.154*swing+.237*towards,.138*swing-.117*towards))
                lamp.pose(V(.057,.057+.035*h+.031*emphasis,.039),spin(.089,.0,.62*h+.167*swing+.223*towards))
                glowLamp.pose(V(.0,-.043,.0),identity,2.533+6.652*emphasis)
                for(j in 0..1)boots[j].pose(V(.024*(2*j-1),.038,.001),spin(swing*(j-.5),.0,.049))
            }
            4->for(j in 0..1){
                val d=2.0*j-1
                wings[j].pose(V(.016*d,.008,-.01),spin(y=if(d>0).0 else PI,z=.682*sin(t*18.5)+.236+ .719*(if(j==0)left else right)))
            }
            5->{
                skatingScarf.pose(V(-.048,.056,-.014),spin(.183,.0,.153*swing-.456*emphasis),.774)
                shoesOnIce.pose(V(.0,.001,.0),spin(y=.146*swing))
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
            // Direction travels from the struck envelope to that side of
            // the animal. In the encore only the featured friend answers.
            val own=if(party)m.garland.pulseAt(i) else .0
            val left=if(party)own*(if(i%2==0)1.0 else .0) else pulse(m.sideAge(0),.298)
            val right=if(party)own*(if(i%2==1)1.0 else .0) else pulse(m.sideAge(1),.298)
            val hit=if(party)own else pulse(t-m.last,.385)
            val joy=if(party) .48 else if(m.step==SnowMail.Step.DUET) .61 else .143
            val liftOnBeat=max(hit,max(.0,sin(PI*phase)).pow(2.0)*joy)
            val x=if(party)(2.5-i)*.099 else if(m.heart>0.0).112*m.heart else .0
            val h=if(party).266-abs(x)*.219 else .224-.17*abs(x)
            val d=if(front)1.29 else if(party).463 else when(i){0,1,5->.646;2,4->.596;else->.616}
            val f=d*a
            val q=spin(if(front)-.084 else .322,if(front).0 else PI+atan2(x,.533),.041*sin(t*3+i))
            val seat=post.ride.origin+if(front)V(-x*2.53,.092+.014*sin(t*3),-1.28)
                else V(x,h+.0044*cos(t*3.03+i)-.04*(1-a),.525+.006*sin(i+t))
            val s=f*scales[i]
            base[i].pose(seat,q,f*.91)
            snow[i].pose3(seat+V(.0,.008*f,.0),q,V(2.91,.88,2.21)*f)
            val glint=seat+q*V(-.067,.027,.03)*f
            light[i].pose(glint,q,f*(5.13+hit))
            gold[i].pose(glint,q*spin(z=.297*sin(phase*PI)),f*(1.31+hit))
            val dig=if(i==5)(right-left)*.049 else .0
            val lead=if(m.garland.awarded&&m.step==SnowMail.Step.DUET).246*m.heart else .0
            val yaw=when(i){
                2->-1.09
                5->.307*sin(phase*PI)+.327*(right-left)
                else->.135*sin(t*3.16+i)
            }
            val rot=q*spin(.125-.128*liftOnBeat,yaw+lead,.08*cos(phase*PI)-dig*5.15+.071*(right-left))
            val offset=V(if(i==2)-.017 else dig,lift[i]*scales[i]+.013+.029*liftOnBeat,.012)*f
            if(!party)for(j in 0..1){
                val r=if(j==0)left else right
                val h0=if(i==4).095 else .146
                val at=seat+q*V((j*2-1)*(.104+.031*r),h0+.031*r,.043)*f
                accents[j].pose(at,q*spin(z=t*3.327),f*.933*r)
            }
            bodies[i].pose(seat+q*offset,rot,s)
            pose(i,phase,liftOnBeat,t,left,right)
        }
    }
    /** The photographer runs in on the timer. Keep the real town actors
     * and the visitor's head stationary, animate the little roof cast only. */
    private fun countdown(s:Photograph){
        active=true
        for(n in parts)n.shown=false
        val t=s.age
        val still=1-smooth((t-2.45)/.55)+smooth((t-3.8)/.62)
        val out=1-smooth((t-5.23)/.74)
        val q=spin(.0,PI,.0)
        val anchor=post.ride.origin
        for(i in bodies.indices){
            val a=pop((t-.079*i)/.611)*out
            if(a<.0001)continue
            val dance=if(i==4).5+.5*cos(t*8) else pulse(t-.482-.066*i,.7)+pulse(t-4.02-.046*i,.56)
            val x=lineup[i]+(if(s.withPostman).0 else .023*cos(.17+1.23*i))
            val seat=anchor+V(x,heights[i]+.025*still*dance-.042*(1-a),if(i==4).562 else .536+.019*cos(1.53*i))
            val d=a*(if(i==4).441 else .594)
            val scale=d*scales[i]
            if(i!=4)snow[i].pose3(seat,q,V(3.14,.837,2.233)*d)
            val yaw=when(i){2->-1.043;5->.118+2*PI*smooth((t-.291)/1.17);else->.64*x+.23*still*cos(5*t+i)}
            val face=spin(.0,PI+atan2(x,.537),.0)*spin(if(i==4).581 else .433)
            val rot=face*spin(.071*still*dance,yaw-.603*x,.098*cos(t*3.1+i))
            val bias=if(i==2)-.02 else .0
            bodies[i].pose(seat+q*V(bias,lift[i]*scale+.006,.0),rot,scale)
            pose(i,t*1.64+.26*i,.2+.68*still*dance,t)
        }
        if(!s.withPostman)return
        // Leave a clear gap between the pompom and the ears. The cap must
        // land before the shutter, even when the viewer stays seated.
        val along=smooth((t-.502)/1.968)
        val run=sin(PI*along)
        val march=sin(15*t)*run
        val alpha=pop((t-.39)/.59)*out
        if(alpha<.0001)return
        val h=V(-.43+.414*along,.183+.112*along+.025*run+.016*abs(march),.635+.069*run)
        val yaw=-1.041*run+.079
        postie.pose(anchor+h,q*spin(.477-.228*run,yaw,.111+.113*march),.856*alpha)
        bag.pose(V(.037,.047,.012),spin(x=.13+.219*march,y=.164,z=.089))
        val toss=pulse(t-1.31,1.01)
        cap.pose(V(.014*toss,.138+.039*toss,.004-.018*toss),spin(-.085,.193*toss,.135-.559*toss))
        for(j in 0..1){
            val d=2.0*j-1
            shoes[j].pose(V(d*.0157,.0314,.0),spin(-.776*march*d,.153*d,.055*d))
            val wave=if(j==1)1.86*along+.24*sin(t*13)*still*along else .0
            arms[j].pose(V(.0291*d,.079,.002),spin(.73*march*d-.12,.211*d,.407*d+wave))
        }
    }
    fun paint(){
        val m=post.mail
        if(!m.active && m.studio.posing){countdown(m.studio);return}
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
            val x=(index-(post.palCount-1)*.5)*(if(post.palCount==6).205 else .239)
            val h=max(.0,sin(PI*phase)).pow(2.0)
            val e=level.energy*.55+level.shimmer*.35
            val y=.215+.107*room-.092*abs(x)+.014*cos(t*2.4+i)
            val v=V(x,y-.056*(1-fade),-1+.057*x*x)
            val seat=post.ride.origin+v*d
            val q=spin(-.171,.0,.059*sin(t*3+i))
            val u=fade*d*(if(post.palCount==6).919 else 1.0)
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
