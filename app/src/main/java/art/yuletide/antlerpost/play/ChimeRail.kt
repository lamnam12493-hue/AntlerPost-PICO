package art.yuletide.antlerpost.play

import kotlin.math.*

/** Each delivery leaves a small playable glass ornament. Position is in tracked
 * hand space, independent of the mountain scale and of the moving snow lane.
 * Pitches are chord tones belonging to the active measure, low on the left. */
class ChimeRail(private val post:Post) {
    private val stones=List(8){post.item("railGem$it")}
    private val seats=List(8){post.item("railCradle$it","auraCradle")}
    private val gestures=List(8){post.item("railAction$it",parent="railGem$it")}
    private val thread=List(32){post.item("railWingTail$it","auraThread${it/4}")}
    private val shine=List(8){post.item("chimeColour$it","auraPulse$it","railGem$it")}
    private val frost=List(8){post.item("railFrost$it","auraTouch")}
    private val lifted=List(8){post.item("railWing$it","quaver$it")}
    private val haze=List(8){post.item("railTrail$it","auraPulse$it","railWing$it")}
    private val contacts=DoubleArray(8){-40.0}
    private val speed=DoubleArray(8){1.0}
    private val sprung=DoubleArray(8){-40.0}
    private val notes=intArrayOf(3,4,2,5,1,6,0,7)
    private val mode=arrayOf(
        intArrayOf(60,64,67,72,76,79,84,88),intArrayOf(57,60,65,69,72,77,81,84),
        intArrayOf(57,62,66,69,72,74,78,81),intArrayOf(59,62,67,71,74,79,83,86),
        intArrayOf(59,62,64,68,71,76,80,83),intArrayOf(57,60,64,69,72,76,81,84),
        intArrayOf(57,60,65,69,72,77,81,84),intArrayOf(60,64,67,72,76,79,84,88))
    private val welcome=IntArray(8){-1}
    var last=-1;private set
    val age get()=if(last<0)40.0 else post.time-contacts[last]
    fun reset(){
        last=-1;contacts.fill(-40.0);sprung.fill(-40.0);speed.fill(1.0);welcome.fill(-1)
    }
    fun wake(i:Int,j:Int){
        if(welcome[i]<0){
            sprung[i]=post.time;welcome[i]=notes[j]
        }
    }
    fun home(i:Int)=stones[i].p
    fun slot(i:Int)=welcome[i]
    fun since(i:Int)=post.time-contacts[i]
    fun energy(i:Int)=max(Resonance.read(Resonance.railkey[i],since(i)*speed[i]),post.choir.power(i)*.749)
    fun canPlay(i:Int)=i in 0..7&&welcome[i]>=0&&post.time-sprung[i]>.734
    fun key(id:String)=if(id.length==8&&id.startsWith("railGem"))id.last().digitToIntOrNull()?:-1 else -1
    fun pluck(i:Int):Boolean {
        if(post.mail.active || !canPlay(i)||since(i)<.231)return false
        val j=if(post.inConcert||post.lastNote<1.71)post.measure.coerceIn(0,7) else 0
        val m=when{
            j==6&&post.lastNote>Town.TICK -> 3
            post.inConcert&&post.finale==Finale.AURORA&&j==4 -> 5
            post.inConcert&&post.finale==Finale.AURORA&&j==5 -> 1
            else -> j
        }
        val pitch=mode[m][welcome[i]]
        speed[i]=2.0.pow((pitch-72)/12.0)
        post.sound("railkey$i",home(i),if(post.inConcert||post.lastNote<1.435).447 else .827,speed[i])
        post.signature.plucked(i)
        post.choir.strike(i,pitch)
        last=i;contacts[i]=post.time
        return true
    }
    /** Sweep between the two samples so a quick glissando still plays each
     * ornament once. Do not infer an entry after tracking loss or a jump. */
    fun brush(from:V,to:V,blocked:Int):Int {
        val d=to-from
        val span=d.length()
        if(!from.sane()||!to.sane()||span>.185)return -1
        // At 30 Hz the fingertip can cross two keys between frames. Walk
        // the segment in fingertip-sized steps, in real traversal order.
        var held=blocked
        val steps=max(1,ceil(span/.021).toInt())
        for(j in 0..steps){
            val point=from.mix(to,j.toDouble()/steps)
            var hit=-1
            var best=.034
            var inside=false
            for(i in 0..7){
                if(!stones[i].shown)continue
                val now=(home(i)-point).length()
                if(now<best){best=now;hit=i}
                if(i==held&&now<.048)inside=true
            }
            if(!inside)held=-1
            if(hit>=0&&hit!=held&&span>.002){
                pluck(hit);held=hit
            }
        }
        return held
    }
    // Interpolate the angle and the inverse depth separately. An outgoing
    // note can be followed all the way from arm's reach to its own chimney.
    private fun path(i:Int,p:V,side:Double,f:Double):V{
        val dest=(Town.mouths[i]+V(.0,.106,.032)-post.ride.origin)*Town.WORLD
        val h=-p.z;val far=-dest.z
        val u=smooth(f)
        val z=1.0/((1.0-u)/h+u/far)
        val a=sin(PI*f)
        val x=p.x/h*(1-u)+dest.x/far*u+a*side*(.089+.071*cos(5.46*f+.84*i))
        val y=p.y/h*(1-u)+dest.y/far*u+a*(.222+.035*(i%3))
        return V(x*z,y*z,-z)
    }
    private fun articulate(i:Int,time:Double,hit:Double,age:Double){
        val k=pulse(age,.39)
        val tone=min(1.0,.69*hit+.61*k)
        val wobble=sin(age*22.0)*k
        val g=gestures[i]
        when(i){
            0->g.pose(Z,spin(z=.066*sin(time*2.4)+.57*wobble),1.0+.28*tone)
            1->g.pose(V(.0,.005*tone,.0),spin(x=.125*sin(time*3.56)+.632*wobble),1.0+.108*tone)
            2->g.pose(V(-.00674,.01526,-.00044),spin(y=.53*sin(1.28*time)+PI*smooth(age/.39)))
            3->g.pose(V(.013*sin(4.0*time)+.009*wobble,.006*tone,.001),identity,.88+.45*hit)
            4->g.pose(Z,spin(z=-.31*time-PI*2.0*smooth(age/.586)))
            5->g.pose(V(.0043*wobble+.0017*sin(2.11*time),-.0042*wobble,.0),spin(z=.12*wobble+.043*sin(2.11*time)))
            6->g.pose(Z,spin(z=-time*.726+PI*2.0*smooth(age/.776)))
            7->g.pose(V(.0,-.01423,.0),spin(z=.193*sin(3.13*time)+.737*wobble),1+.117*tone)
        }
    }
    internal fun paint(voices:DoubleArray){
        val t=post.time
        val pulling=post.phase==Phase.PULL||post.phase==Phase.ASSIST
        for(i in 0..7){
            val k=welcome[i]
            for(j in 0..3)thread[i*4+j].shown=false
            if(k<0){
                stones[i].shown=false;seats[i].shown=false;frost[i].shown=false;lifted[i].shown=false;continue
            }
            val s=if(k<4)-1.0 else 1.0
            val j=if(k<4)3-k else k-4
            val age=since(i)
            val hit=energy(i)
            val amplitude=max(hit,.81*voices[i])
            val elapsed=t-sprung[i]
            val arrive=(elapsed-.107)/.657
            val dock=pulse(elapsed-.671,.327)
            val rise=pop((elapsed-.081)/.266)
            val cradle=pop((elapsed-.491)/.381)
            val kick=pulse(age,.277)
            val w=.0021*sin(2.715*t+k*.832)
            val wave=sin(22.0*age)*kick
            val scale=Post.BOARD*(.936+.102*amplitude+.109*kick)*(if(pulling).804 else 1.0)
            val p=V(s*(.149+.0617*j),-.234+.008*j-.0017*j*j+w,-.518-.009*j)*Post.BOARD
            val roll=when(i){
                0 -> .091*sin(2.78*t)+.195*wave
                1 -> .162*sin(1.87*t)+.228*kick
                2 -> .161*sin(2.7*t)+.388*wave
                3 -> -.195+.086*sin(2.147*t)+.298*kick
                4 -> .297+.084*sin(2.65*t)-.284*kick
                5 -> -.048+.068*sin(1.96*t)+.154*wave
                6 -> .054*sin(3.241*t)+.173*kick
                else-> .089*sin(2.237*t)+.226*wave
            }
            val face=atan2(-p.x,-p.z)
            val lift=.00593*kick+.004*amplitude-.0031*dock
            val key=p+V(if(i==3).003*wave else .0,lift,.001-.0041*pulse(age,.153))
            // Receive this exact keepsake from its own roof, in perspective.
            // It stays below the score and settles into an open gilded socket.
            val f0=(1-arrive).unit()
            val landing=if(f0>0)path(i,key,s,f0) else key
            val swirl=sin(PI*f0)
            val dist=(-landing.z)/(-key.z)
            val angle=atan2(-landing.x,-landing.z)
            val zoom=scale*rise*dist*(1-.529*smooth(f0))
            stones[i].pose(landing,spin(x=-.337+.044*sin(t+i)+.344*swirl,
                y=.881*angle+.066*cos(t*1.81+i)+s*.868*swirl,z=roll+.421*swirl*s),zoom)
            seats[i].pose(p+V(.0,-.0014,.0),spin(x=-.327,y=face),cradle*scale*(1+.093*dock))
            articulate(i,t,amplitude,age)
            shine[i].pose(V(.0,.0,-.013),identity,.405+.418*amplitude+.192*kick+.368*swirl)
            val frostAge=min(age,elapsed-.694)
            frost[i].pose(p,spin(y=face,z=frostAge*1.072),(.179+.821*smooth(frostAge/.439))*(1-smooth((frostAge-.332)/.228)),frostAge in .0.. .56)
            if(arrive<1.113&&arrive>.0){
                for(b in 0..3){
                    val v=1.0-arrive+.048*(b+1)
                    if(v<=.0||v>=1.0)continue
                    val point=path(i,key,s,v)
                    val ratio=(-point.z)*(1.758-.281*b)*pulse(v,1.0)*rise
                    thread[i*4+b].pose(point,spin(y=angle),ratio)
                }
            }
            val u=(age/.841).unit()
            if(u>=1.0||u<=.0){lifted[i].shown=false;continue}
            val where=path(i,p,s,u)
            val turn=atan2(-where.x,-where.z)
            val mag=(-where.z)*(.737+.372*hit)*pop(u/.146)*(1-smooth((u-.784)/.216))
            lifted[i].pose(where,spin(x=-.127,y=turn+.49*cos(u*4.913),z=.36*s*sin(8.2*u)),mag)
            haze[i].pose(V(.0,.011,.003),identity,.91)
            for(b in 0..3){
                val f=u-.051*(b+1)
                if(f<=.0)continue
                val point=path(i,p,s,f)
                val weight=(-point.z)*(1.828-.302*b)*pop(f/.107)*(1-smooth((u-.716)/.284))
                thread[i*4+b].pose(point,spin(y=turn),weight)
            }
        }
    }
}
