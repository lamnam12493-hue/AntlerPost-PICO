package art.yuletide.antlerpost.play

import kotlin.math.*

/** Earned, picked up and hung are independent of the rhythm / star score.
 * The two bits for each gift store waiting, left, right or being carried. */
internal class SleighKeepsakes(private val p:Post,private val sled:Toy) {
    private val mail=p.mail
    private val g=mail.garland
    private fun part(key:String,shape:String)=p.item("finger$key",shape).apply{shown=false}
    private val gifts=List(6){part("Present$it","bauble$it")}
    private val stars=List(6){part("Medal$it","laceStar")}
    private val pins=List(2){part("Hook$it","waitingHook")}
    private val halos=List(2){part("HookGlow$it","auraOrb0")}
    private val glow=part("Unwrap","auraOrb0")
    private val knots=List(6){part("Clip$it","guidePearl")}
    // Lashing points on the curved top lip, in the wooden sleigh's own space.
    private val sockets=listOf(V(.398,.045,.222),V(.438,.059,.273),V(.468,.073,.317),
        V(.5,.085,.363),V(.532,.095,.408),V(.553,.11,.456))
    private val ornaments=listOf(V(.279,-.186,-.396),V(.304,-.134,-.347),V(.326,-.175,-.297),
        V(.342,-.117,-.249),V(.354,-.163,-.198),V(.363,-.108,-.147))
    private val thread=List(6){part("Ribbon$it","band")}
    private val letter=part("Courier","replyNote0")
    private val flight=List(6){part("PostTrail$it",if(it%2==0)"glintAmber" else "spark")}
    var places=0;private set
    var introduced=false;private set
    private var changed=-50.0
    private var touched=-1
    private var invited=-50.0
    private var told=false
    private var shownAt=-50.0
    private var previous=-1
    fun where(i:Int)=if(i in 0..5&&g.has(i))(places ushr (2*i)) and 3 else 0
    val carrying get()=(0..5).firstOrNull{where(it)==3}?:-1
    private fun set(i:Int,slot:Int) {places=(places and (3 shl (2*i)).inv()) or (slot shl (2*i))}
    fun restore(code:Int,seen:Boolean){
        places=0;introduced=seen
        for(i in 0..5)if(g.has(i)){
            val slot=when{
                code==-1 -> 1+i%2 // Old album: all earned decorations were displayed.
                code in 0..4095 -> (code ushr (2*i)) and 3
                else -> 0
            }
            if(slot!=3||carrying<0)set(i,slot)
        }
    }
    fun visit(){introduced=true}
    private var byDesk=false
    fun look(forwardZ:Double){
        if(forwardZ>.54)byDesk=true else if(forwardZ<-.54)byDesk=false
    }
    val rear get()=if(mail.active)!mail.front else byDesk
    private var hand=-1
    private var onFinger:V?=null
    fun follow(side:Int,finger:V?){
        if(side!=hand)return
        // Let the player carry a charm across the work surface. A dropped
        // track or a hand close to the face returns it to the presentation spot.
        val v=finger?.let{facing(it)}
        if(v==null||!v.sane()||v.z !in -.60..-.253||abs(v.x)>.52||abs(v.y)>.38||carrying<0){
            hand=-1;onFinger=null;return
        }
        onFinger=facing(v+V(.0,.032,-.017))
    }
    private val ready get()=mail.step==SnowMail.Step.SENT || p.atRest
    val waiting:Int get(){
        if(!ready||p.held.isNotEmpty()||p.ride.moving||g.performing)return -1
        if(carrying>=0)return carrying
        if(mail.active&&g.has(mail.voice)&&where(mail.voice)==0)return mail.voice
        return (0..5).firstOrNull{g.has(it)&&where(it)==0}?:-1
    }
    private fun facing(v:V)=if(rear)V(-v.x,v.y,-v.z) else v
    fun hook(i:Int)=facing(V((2*i-1)*.214,-.102,-.386))
    private fun counter()=facing(if(rear)V(.0,-.109,-.393) else V(-.132,-.076,-.413))
    fun position(i:Int)=gifts[i].p
    fun hit(v:V):String? {
        if(!ready||p.ride.moving||g.performing)return null
        for(i in 0..1)if(pins[i].shown&&(hook(i)-v).length()<.052)return "fingerHook$i"
        for(i in 0..5)if(gifts[i].shown&&(position(i)-v).length()<.042)return "fingerPresent$i"
        return null
    }
    fun touch(key:String,side:Int=-1):Boolean{
        if(!ready || p.ride.moving || g.performing || p.time-changed<.18 || p.held.isNotEmpty())return false
        val i=key.lastOrNull()?.digitToIntOrNull()?:return false
        if(key.startsWith("fingerHook")&&i in 0..1&&pins[i].shown&&carrying>=0){
            val k=carrying
            set(k,i+1);touched=k;changed=p.time;hand=-1;onFinger=null
            p.sound("starwake",hook(i),.50,1.03)
            return true
        }
        if(key.startsWith("fingerPresent")&&i in 0..5&&g.has(i)&&gifts[i].shown&&carrying<0){
            set(i,3);changed=p.time;touched=i;hand=side;onFinger=null
            p.sound("pluck",position(i),.72,1.17)
            return true
        }
        return false
    }
    val hint:String? get(){
        val i=waiting
        if(i>=0)return if(carrying==i)"碰左边或右边的金钩"
            else WinterPost.animals[i]+"送你"+Garland.names[i]+"，碰一下收下"
        if(touched>=0&&where(touched) in 1..2&&p.time-changed<2.5)
            return Garland.names[touched]+(if(where(touched)==1)"挂在左边啦" else "挂在右边啦")
        if(!introduced&&!byDesk&&p.time-invited<6.7)return "身后来信啦，碰「邮局」"
        return null
    }
    private fun index(i:Int,side:Int):Int{
        var n=0
        for(j in 0 until i)if(where(j)==side)n++
        return n
    }
    private fun orient(v:V,side:Int)=if(side==1)V(-v.x,v.y,v.z) else v
    private fun invitation(){
        if(!introduced&&!told&&p.order.isNotEmpty()&&p.phase==Phase.READY&&p.held.isEmpty()&&!mail.active){
            told=true;invited=p.time
            p.sound("flutter",V(-.238,-.024,-.381),.56,1.04)
        }
        val age=p.time-invited
        val alive= !introduced&&age<2.36 && p.phase==Phase.READY && !mail.active
        // Stay on a wide arc outside the player's face. A second cue lands at the desk.
        fun path(u:Double):V{
            val a=.42+2.69*smooth(u)
            return V(-.63*sin(a),-.021+.084*sin(PI*u),-.63*cos(a))
        }
        if(alive&&age>1.41&&age<2.25&&told&&landed<invited){
            landed=p.time;p.sound("lock",V(-.238,.052,.603),.52,1.26)
        }
        val u=age/2.04
        letter.pose(path(u),spin(.16,PI+.42+2.69*smooth(u),.2*sin(7*age)),
            .46*pop(u/.16)*(1-smooth((u-.83)/.17)),alive&&u<1)
        for(j in flight.indices){
            val f=u-.023*(j+1)
            flight[j].pose(path(f),spin(y=.42+2.69*smooth(f),z=p.time*3),(.58-.055*j)*pulse(f,1.0),alive&&f in .0..1.0)
        }
    }
    private var landed=-50.0
    fun paint(){
        invitation()
        val pick=waiting
        if(pick<0){hand=-1;onFinger=null}
        if(previous!=pick){previous=pick;shownAt=p.time}
        val show=pick>=0&&pick==carrying
        val flip=if(rear)spin(y=PI) else identity
        for(j in 0..1){
            val pos=hook(j)
            pins[j].pose(pos,flip*spin(z=.12*sin(p.time*4)),1.38,show)
            val flash=if(where(touched)==j+1)pulse(p.time-changed,.54) else .0
            halos[j].pose(pos+flip*V(.0,.0,-.02),flip,if(show)3.73+.53*sin(5*p.time) else flash*7.2,show||flash>.001)
        }
        glow.shown=false
        for(i in 0..5){
            val slot=where(i)
            val active=i==pick
            val onRail=slot in 1..2
            knots[i].shown=false
            val place=if(onRail)index(i,slot) else 0
            if(!active&&!onRail){
                gifts[i].shown=false;stars[i].shown=false;thread[i].shown=false;continue
            }
            val wave=sin(3.1*p.time+1.43*i)*(.044+.12*p.ride.speed)+
                (if(touched==i).32*pulse(p.time-changed,.48) else .0)
            val q=if(onRail)spin(y=if(slot==1)1.12 else -1.12,z=wave) else flip*spin(y=.22*sin(p.time*3),z=wave)
            val size=if(onRail)1.17 else (if(show)1.23 else 1.46)*pop((p.time-shownAt)/.27)
            val settle=if(i==touched&&onRail)smooth((p.time-changed)/.38) else 1.0
            val at=if(onRail) V(if(slot==1)-.216 else .216,-.098,-.386).mix(orient(ornaments[place],slot),settle)+
                V(.0,.006*wave+.021*sin(PI*settle),.019*wave)
                else if(show&&onFinger!=null)onFinger!!
                else counter()+V(.0,.005*sin(3*p.time)+if(show).049 else .0,.0)
            gifts[i].pose(at,q,size)
            stars[i].pose(at+q*V(.0129,.0163,.0092)*size,q,size,g.sings(i))
            if(active)glow.pose(at+q*V(.0,.0,-.02),q,4.27+.41*sin(p.time*4))
            if(onRail){
                val base=sled.p+sled.rot*(orient(sockets[place],slot)*sled.size.x)
                knots[i].pose(base,q,1.31)
                val d=at-base
                thread[i].pose3((at+base)*.5,alongX(d),V(d.length(),.33,.33))
            }else thread[i].shown=false
        }
    }
}
