package art.yuletide.antlerpost.play

import kotlin.math.*

/**
 * The same events schedule sound and light. A plume follows the lead voice.
 * Each returning voice has its own PCM envelope (including the silent beats).
 * Emissive meshwork is spatial, so both eyes see depth at the same location.
 */
class MusicSky(private val post:Post) {
    private val flights=List(8){post.item("verse$it","auraSolo$it")}
    private val onsets=List(8){post.item("sounding$it","auraOnset"+when(it){0,1->0;2,6->1;else->2})}
    private val peals=List(2){b->List(3){j->post.item("peal$b$j","auraOnset1")}}
    private val counter=List(8){post.item("round$it","auraReply$it")}
    private val kindle=List(8){post.item("kindle$it","auraPulse$it")}
    private val notes=List(32){post.item("melody$it","quaver"+it/4)}
    private val back=List(32){post.item("afterglow$it","auraPulse"+it/4,"melody$it")}
    private val book=List(4){post.item("ledger$it","quaver"+listOf(1,5,3,7)[it])}
    private val overhead=List(3){post.item("vault$it","auraStave$it")}
    private val bells=List(2){post.item("reinLight$it","auraRein$it")}
    private val sign=doubleArrayOf(1.0,1.0,-1.0,1.0,-1.0,1.0,-1.0,-1.0)
    private val solos=Array(8){Finale.HEARTH}
    private val replies=Array(8){Finale.HEARTH}
    private var score=Finale.HEARTH
    private val began=DoubleArray(8){-32.0}
    private val bars=IntArray(8){-1}
    private val attack=DoubleArray(8){-32.0}
    private val resonating=IntArray(8){-1}
    private var ledger:V?=null
    private var launched=-30.0
    val level=DoubleArray(8)
    var energy=.0;private set
    var pitch=0;private set
    var low=.0;private set
    var shimmer=.0;private set
    fun reset(){
        began.fill(-32.0);bars.fill(-1);resonating.fill(-1);attack.fill(-32.0);level.fill(.0)
        energy=.0;pitch=0;low=.0;shimmer=.0;launched=-30.0;ledger=null
    }
    fun enter(i:Int,j:Int,concert:Boolean,source:V?){
        if(concert&&j==0)reset()
        val at=post.time-(if(concert)post.songTime-Town.cueAt(j) else .0)
        launched=at;ledger=source
        score=if(concert)post.finale else Finale.HEARTH
        solos[i]=score
        began[i]=at;bars[i]=j
        // Replaying a letter does not add an instrument. Other voices retain
        // their own release phase even when a new bar is already under way.
        for(k in 0 until j) {
            val h=post.order[k]
            replies[h]=score;attack[h]=at;resonating[h]=j
        }
        post.rail.wake(i,j)
    }
    private fun height(j:Int,age:Double,phrase:Finale):Double{
        val times=phrase.times(j)
        val keys=phrase.pitches(j)
        var n=0
        while(n+1<times.size&&times[n+1]<=age)n++
        val f=smooth((age-times[n])/.097)
        val p=keys[max(0,n-1)]*(1-f)+keys[n]*f
        if(j==post.measure && age>=times[0])pitch=keys[n]
        return (p-67)/10.0
    }
    fun paint(){
        val t=post.time
        val bar=post.measure
        val dt=t-launched
        val live=bar>=0 && dt<3.21
        val band=if(live)score.band(bar) else ""
        low=Resonance.read(band,dt,Resonance.BASS)
        shimmer=Resonance.read(band,dt,Resonance.AIR)
        pitch=0
        energy=.0
        for(row in peals)for(ring in row)ring.shown=false
        for(i in 0..7) {
            val start=began[i]
            val j=bars[i]
            val since=t-start
            val r=t-attack[i]
            val lead=if(j<0||since>3.0)"" else solos[i].lead(i,j)
            val echo=if(resonating[i]<0||r>3.0)"" else replies[i].answer(i,resonating[i])
            val a=Resonance.read(lead,since)
            val b=Resonance.read(echo,r)
            val h=post.rail.energy(i)
            level[i]=max(a,max(h,.767*b))
            energy=max(energy,level[i])
            val base=Town.mouths[i]
            val d=(-base.z+post.ride.origin.z).coerceIn(1.352,3.527)
            val y=base.y/d
            val side=sign[i]
            val root=base+V(.0,.133*Town.size(i),.021)
            val yaw=atan2(post.ride.origin.x-base.x,post.ride.origin.z-base.z)
            val isLead=since<2.96&&j>=0
            val ending=if(j==0)1.875 else 1.40625
            val sustain=if(j==7)1.028 else .586
            val sounding=if(isLead)since-solos[i].times(j)[0] else -1.0
            val flourish=if(isLead)smooth(sounding/.297)*(1-smooth((since-ending)/sustain)) else .0
            val e=max(b,h)
            val strength=max(1.115*level[i],.156*flourish)
            if(strength<.025){kindle[i].shown=false;counter[i].shown=false}
            else{
                kindle[i].pose(root+V(.0,.033,-.033),spin(y=yaw),d*(.419+.711*strength))
                val s=(.622+.299*sin(PI*(t*1.46+.183*i))+.817*e+.651*a)
                val rad=d*(.397+.283*strength+.051*sin(2*PI*t/Town.TICK+i))
                counter[i].pose3(base+V(.0,.013,.003),spin(.054+.041*cos(4.42*t+i),-.34*t,.052*side),
                    V(rad,d*.383*max(.12,s)*strength,rad),strength>.051)
            }
            onsets[i].shown=false
            for(k in 0..3)notes[4*i+k].shown=false
            if(!isLead||flourish<.003){
                flights[i].shown=false;continue
            }
            val phrase=solos[i]
            val key=height(j,since,phrase)
            val air=Resonance.read(lead,since,Resonance.AIR)
            val body=Resonance.read(lead,since,Resonance.BODY)
            shimmer=max(shimmer,.873*air)
            val xSize=(if(i==2||i==6).66 else 1.0)*d*(.821+.138*a+.16*air+.113*sin(since*3.1))*(.452+.548*flourish)
            val isBell=i==2 || i==6
            val ySize=d*(.593+.367*key+.137*body+.069*a)*min(1.12,max(.431,(.326-y)/.259))*
                (if(isBell).53 else if(i==3||i==4)1.06 else 1.0)
            val roll=side*(.038*cos(since*3.648)-.066*air+
                (if(i==3||i==4).31*sin(2.946*since+i) else .0))
            val angle=spin(y=yaw*.66,z=roll)
            flights[i].pose3(root,angle,V(max(.001,xSize*flourish),max(.001,flourish*ySize),d*.799))
            val times=phrase.times(j)
            val keys=phrase.pitches(j)
            var idx=0
            for(n in times.indices) {
                val delta=since-times[n]
                if(isBell&&delta in .0.. .751){
                    val life=delta/.751
                    val size=(.026+.128*(1-(1-life)*(1-life)))*(1-.334*life)*d
                    val lean=if(i==2).956 else .16
                    val above=d*(.019+.119*life)
                    val radius=size*(1-smooth((life-.66)/.34))
                    peals[if(i==2)0 else 1][n%3].pose(root+angle*V(.0,above,.019*d),
                        angle*spin(x=lean,z=.14*life),radius)
                }
                val u=delta/(if(j==7)1.58 else .979)
                if(u<.0||u>=1.0||idx>=4)continue
                val f=PI*u
                val p=(keys[n]-67)/10.0
                val w=when(i){
                    0,1->.201*u+(n%3-1)*.093*u
                    2,6->(.021+.092*u)*sin(3*f)+.081*u
                    3,4->.094*sin(2.33*f)*sin(f)+.047*u
                    else->.293*u-.043*sin(f)+(n%3-1)*.044*sin(f)
                }
                val z=when(i){0,1->.12*sin(f);2,6->.081+.078*cos(3*f)*u;3,4->.048+.075*sin(2*f)*sin(f);else->.049+.119*sin(f)}
                val ascent=when(i){0,1->.304*u+.123*sin(f);2,6->.338*u;3,4->.352*u;else->.172*sin(f)+.144*u}
                val lift=(p-key)*.086*d*smooth(u/.464)
                val v=V(side*w*xSize,ascent*ySize+lift+.018*d,z*d+.046*sin(n+f))
                if(!isBell && delta in .0.. .426){
                    val phase=delta/.426
                    val rad=(.023+.068*smooth(phase))*(1+.344*air)*d
                    val angle2=angle*spin(z=.72*phase)
                    onsets[i].pose(root+angle*V(.0,.066*d+.056*d*phase,.042*d),angle2,rad*(1-smooth((phase-.63)/.37)))
                }
                val pos=root+angle*v
                val mag=d*(.866+.414*a+.138*air)*pop(u/.182)*(1-smooth((u-.625)/.375))
                val slot=4*i+idx++
                notes[slot].pose(pos,spin(x=-.073,y=yaw+.484*sin(4.713*u+.266*n),z=side*(.318*cos(6.63*u)+.089)),mag)
                back[slot].pose(V(.0,.013,-.002),identity,1.423+.276*a)
            }
        }
        post.rail.paint(level)
        for(i in book.indices){
            val src=ledger
            if(src==null||!live||i>=score.times(bar).size){book[i].shown=false;continue}
            val q=(dt-score.times(bar)[i])/1.026
            val s=if(src.x>.0)-1.0 else 1.0
            val pos=src+V((.157*q+.034*sin(q*6.6+i))*s,.183*q+.019*i,-.129-.046*sin(q*PI))
            book[i].pose(pos,spin(.0,PI+.294*sin(q*5.6),.38*sin(q*7.24+i)),.675*sin(PI*q.unit()),q>.0&&q<1)
        }
        paintSky()
    }
    private fun paintSky(){
        val ride=post.ride
        for(i in 0..1){
            val elapsed=ride.ringTime(i)
            val f=elapsed*ride.rate(i)
            val e=Resonance.read(Resonance.effects[if(i==0)"glass" else "strings"]?:"",f)
            val g=pop(elapsed/.341)*(1-smooth((elapsed-.709)/.629))
            val size=g*(.864+.273*e)
            val p=ride.hand(i)
            bells[i].pose3(p,spin(z=.093*sin(3.932*elapsed+i)),V(max(.001,size),max(.001,size),.743+.282*g),size>.003)
        }
        val age=post.songTime
        val end=1-smooth((age-11.427)/1.633)
        val chime=post.time-ride.lastPair
        val unity=if(chime<2.844)smooth(chime/.653)*(1-smooth((chime-1.561)/1.171)) else .0
        val dyad=Resonance.read(Resonance.effects["together"]?:"",chime*ride.dualRate)
        val n=post.measure
        val span=if(n==0)1.875 else 1.40625
        val verse=if(n<2).0 else smooth((post.time-launched)/.329)*(1-smooth((post.time-launched-span)/.807))
        val last=post.inConcert
        for(k in overhead.indices){
            val space=if(post.finale==Finale.HEARTH)1.0 else 1-smooth((age-Town.cueAt(4)+.87)/.83)
            val f=if(last)smooth((age-k*2.646)/1.13)*end*space else if(k==0)max(unity,.59*verse) else if(k==1)unity else .0
            if(f<.016){overhead[k].shown=false;continue}
            val a=when(k){0->.83*low+.17*energy;1->energy;else->shimmer}
            val wave=max(a,dyad)
            val u=post.time
            val yaw=.066*sin(u*.917+k)+.019*sin(2.367*u)+k*1.816
            val weight=if(last)1.0 else .81
            val r=1.0-k*.077+.286*(1-f)
            val height=.763+.119*k+.117*wave+.031*sin(u*1.83+k)
            // Ribbons enter above the horizon and unfurl inward, rather than
            // growing in front of the following target.
            overhead[k].pose3(V(.0,(1-f)*1.414+.083*(1-weight),.0),spin(y=yaw,z=.034*cos(u*1.33+k)),V(r,height,r))
        }
    }
}
