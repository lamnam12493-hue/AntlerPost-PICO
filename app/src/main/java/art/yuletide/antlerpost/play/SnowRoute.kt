package art.yuletide.antlerpost.play

import kotlin.math.*

/**
 * Two independent bell reins. Only the scenery translates on departure.
 * The hands, the sleigh's mail sorter, and the horizon remain level.
 * Every station is a real point on the same packed-snow lane as the runners.
 */
class SnowRoute(private val post:Post) {
    private val reins=List(2){post.item("tug$it")}
    private val clappers=List(2){post.item("tongue$it","tongue","tug$it")}
    private val lamps=List(2){post.item("tugLight$it",if(it==0)"auraOrb3" else "auraOrb0","tug$it")}
    private val junction=List(5){post.item("fingerStop$it","guidePearl")}
    private val handLights=List(12){post.item("musicLoop$it",when(it%4){
        0 -> if(it<6)"glintRose" else "glintAmber"
        1 -> if(it<6)"trill1" else "trill0"
        2 -> if(it<6)"glintMint" else "glintPink"
        else -> if(it<6)"trill3" else "trill4"
    })}
    private val arc=List(2){post.item("wish$it",if(it==0)"ribbonNorth" else "ribbonGold")}
    private val trails=List(9){post.item("trailCharm$it",when(it%4){
        0->"glintRose";1->"glintAmber";2->"trill1";else->"trill0"
    })}
    private val span=doubleArrayOf(-.462,-.255,.0,.258,.473)
    private val runnerMist=List(12){post.item("fingerFlurry$it",if(it%3==0)"spark" else "guidePearl")}
    private val compass=post.item("fingerCompass","glintAmber")
    private var bumpAt=-10.0
    val atEdge get()=post.time-bumpAt<1.32
    var direction=0;private set
    private val pressure=DoubleArray(2)
    private val lean=DoubleArray(2)
    private val last=DoubleArray(2){-80.0}
    private val struck=IntArray(2)
    private var began=-20.0
    private var journey=1.0
    private var from=.0
    private var previous=-20.0
    private var chord=-20.0
    private var sinceAccent=-12.0
    private val changed=DoubleArray(2){1.0}
    var dualRate=1.0;private set
    val lastPair get()=chord
    fun ringTime(i:Int)=post.time-last[i]
    fun rate(i:Int)=changed[i]
    private var braking=false
    private val pitches=arrayOf(
        intArrayOf(0,4,7,12),intArrayOf(5,9,12,17),intArrayOf(2,6,9,12),intArrayOf(7,11,14,19),
        intArrayOf(4,8,11,14),intArrayOf(0,4,9,12),intArrayOf(5,9,12,17),intArrayOf(0,4,7,12))
    var origin=Z;private set
    var stop=0;private set
    var moving=false;private set
    var motif=0;private set
    var accent=0;private set
    val sinceMove get()=post.time-began
    val sinceRing get()=post.time-previous
    val speed get()=if(moving)sin(PI*(sinceMove/journey).unit()) else .0
    fun reset(){
        origin=Z;stop=0;moving=false;bumpAt=-10.0;direction=0;motif=0;accent=0
        last.fill(-80.0);changed.fill(1.0);dualRate=1.0;lean.fill(.0);pressure.fill(.0);struck.fill(0)
        began=-20.0;previous=-20.0;chord=-20.0;sinceAccent=-12.0;braking=false
    }
    fun hand(i:Int)=V((2*i-1)*.183,-.265,-.433)
    fun arrow(i:Int)=V((i*2-1)*.29494,-.32547,-.51511)*Post.BOARD
    fun tugging(i:Int)=pressure[i]
    fun key(name:String)=when(name){"tug0"->0;"tug1"->1;else->-1}
    fun nearest(p:V):Int {
        val i=if(p.x<.0)0 else 1
        return if((p-hand(i)).length()<.079)i else -1
    }
    fun tug(i:Int,distance:Double){
        if(i !in 0..1||!distance.isFinite())return
        pressure[i]=(distance/.034).unit()
    }
    fun strike(i:Int){
        if(i !in 0..1)return
        if(post.mail.active){post.mail.side(i);return}
        val t=post.time
        if(t-last[i]<.133)return
        if(t-last[i]>2.92)struck[i]=0
        val paired=t-last[1-i]<.388
        last[i]=t;previous=t;motif=if(paired)3 else i+1
        val playing=post.inConcert || post.lastNote<1.87
        val idx=if(!playing)0 else post.measure.coerceIn(0,7)
        val k=struck[i]++
        val step=if(i==0)k%4 else (k+1)%4
        val tone=pitches[idx][step]
        val gain=(if(playing).54 else .85)*(if(k%3==2).859 else 1.0)
        changed[i]=2.0.pow(tone/12.0)
        post.sound(if(i==0)"glass" else "strings",hand(i),gain,changed[i])
        if(paired&&t-chord>.661){
            chord=t
            dualRate=2.0.pow((pitches[idx][0]-5)/12.0)
            post.sound("together",V(.0,.21,-.647),if(playing).43 else .714,dualRate)
        }
        if(post.phase==Phase.PULL||post.phase==Phase.ASSIST||post.phase==Phase.FLY){
            accent=motif;sinceAccent=t
        }
    }
    fun ready(){
        accent=if(sinceRing<1.093)motif else 0
        sinceAccent=if(accent==0)-20.0 else post.time
    }
    fun launched(){
        if(post.time-sinceAccent>4.63)accent=0
        if(accent!=0)post.sound(if(accent==1)"iceflight" else "starglide",Post.home,.63,if(accent==3)1.12246 else 1.0)
    }
    fun landed(p:V){
        if(accent==0)return
        post.sound(if(accent==1)"flake" else if(accent==2)"twirl" else "together",p,.478,1.0)
    }
    fun shift(direction:Int):Boolean{
        if(post.mail.active||direction !in -1..1||moving||post.inConcert||post.held.isNotEmpty())return false
        if(post.phase!=Phase.READY&&post.phase!=Phase.TREE)return false
        val next=if(direction==0)0 else (stop+direction).coerceIn(-2,2)
        if(next==stop){
            bumpAt=post.time
            post.sound("bumper",if(direction<0)hand(0) else hand(1),.51,.944)
            return false
        }
        this.direction=if(next>stop)1 else -1
        bumpAt=-10.0
        from=origin.x;stop=next;began=post.time
        moving=true;braking=false
        journey=1.09+abs(span[stop+2]-from)*1.62
        post.sound("runners",V(this.direction*.235,-.263,-.418),.83,1.53/journey)
        return true
    }
    fun tick(delta:Double){
        for(i in 0..1)lean[i]+=(pressure[i]-lean[i])*(1-exp(-delta*21))
        if(!moving)return
        val u=(sinceMove/journey).unit()
        val curve=u*u*u*(10+u*(-15+u*6))
        val x=from+(span[stop+2]-from)*curve
        origin=V(x,.0,-.768*x*x)
        if(u>.835&&!braking){
            braking=true
            post.sound("stopbell",V(direction*.198,-.19,-.41),.55,2.0.pow((intArrayOf(-5,-3,0,4,7)[stop+2])/12.0))
        }
        if(u>=1.0)moving=false
    }
    // Pulling opposite a chimney still works at both ends of the lane.
    // A mild horizontal gain keeps the farthest homes in hand reach.
    private fun bias(charge:Double):Double {
        val far=smooth((charge-.093)/.022)
        return origin.x*(1.918-.782*far)
    }
    private fun gain()=1.0+.287*abs(origin.x)
    fun lane(aim:Double,charge:Double)=aim*gain()+bias(charge)
    fun pull(i:Int):V{
        val q=Town.pullPoint(i)
        return V((q.x+Town.STEP*bias(-q.y))/gain(),q.y,q.z)
    }
    fun paint(t:Double,flight:Double,path:(Double)->V){
        for(i in 0..1){
            val d=i*2-1
            val age=min(t-last[i],post.mail.sideAge(i))
            val punch=pulse(age,.28)
            val kick=sin(age*19.0)*exp(-3.27*age)
            val reply=post.mail.lift(i)
            val glow=max(pulse(age,.719),.61*speed)+.86*reply
            val h=hand(i)
            val r=lean[i]
            val root=h+V(.032*r*d,.034-.016*r+.006*punch,.014*r)
            reins[i].pose(root,spin(.064+.111*r,.137*d,.057*sin(t*2.416+i)+d*(.763*kick+.381*r+.083*speed)),1.0+.047*punch)
            clappers[i].pose(V(.0,-.038,.0),spin(z=-d*(1.149*kick+.38*r)))
            lamps[i].pose(V(.0,-.042,.031),identity,2.83+4.88*glow+1.553*r)
            val u=age/2.063
            arc[i].pose(V(.0,.0,-.463),spin(z=.019*sin(t*2.7)),sin(PI*u.unit())*(if(t-chord<2.023)1.07 else .833),u<1.0)
        }
        for(i in handLights.indices){
            val side=i/6
            val s=side*2-1
            val j=i%6
            val reply=post.mail.lift(side)
            if(reply>.0&&j<3){
                val spread=reply*(.030+.007*j)
                val at=hand(side)+V(-s*(.045+.023*j),.053+j*.024+spread,-.032-.013*j)
                handLights[i].pose(at,spin(z=s*(.68*reply+.41*j)),1.21*reply)
                continue
            }
            val u=(t-last[side]-.063*j)/1.224
            if(u<=.0||u>=1){handLights[i].shown=false;continue}
            val a=j*2.399+u*4.29
            val offset=V(s*(.139*sin(PI*u)+.079*sin(a)*u),.612*u+.049*sin(a)*u,-.518*u-.076*u*cos(a))
            handLights[i].pose(hand(side)+offset,spin(y=.469*sin(a),z=.458*cos(a)),(.662+.13*cos(a))*sin(PI*u))
        }
        for(i in junction.indices){
            val lit=stop+2==i
            val k=(i-2)*.022
            junction[i].pose(V(k,-.213,-.419),spin(x=-.452),if(lit).56+.124*speed else .292)
        }
        // A brass traveller moves with the real stop position. Loose snow
        // streams the opposite way. Neither the horizon nor the head tilts.
        val hi=span.indexOfFirst{it>=origin.x}.coerceIn(1,4)
        val cursor=hi-3+(origin.x-span[hi-1])/(span[hi]-span[hi-1])
        val anticipation=lean[1]-lean[0]
        compass.pose(V(cursor*.022+.011*anticipation,-.202,-.414),spin(z=-.29*direction*speed),
            .57+.175*speed+.14*abs(anticipation),moving||abs(anticipation)>.1||sinceMove<journey+.89)
        for((j,f) in runnerMist.withIndex()){
            if(!moving){f.shown=false;continue}
            val u=(sinceMove*1.42+j*.38197)%1.0
            val side=if(j%2==0)-1 else 1
            val x=.316*side+.204*(.5-u)*direction
            val y=-.239+.052*sin(PI*u)+.009*(j%3)
            f.pose(V(x,y,-.456-.027*(j%4)),spin(z=direction*u*3),
                (.31+.095*(j%3))*speed*sin(PI*u))
        }
        val fly=post.phase==Phase.FLY
        for(i in trails.indices){
            val u=flight-(i+1)*.033
            val ok=fly&&u>.0&&accent!=0&&(accent==3||i%2==accent-1)
            if(!ok){trails[i].shown=false;continue}
            val a=16*u+2.399*i
            val q=path(u)+V(.026*sin(a),.029*cos(a),.009*sin(a*2))
            trails[i].pose(q,spin(z=.413*sin(a)),(.494-.024*i)*(.616+.426*sin(PI*u)))
        }
    }
}
