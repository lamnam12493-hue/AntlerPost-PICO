package art.yuletide.antlerpost.play

import kotlin.math.*

/** Small beats in the delivery deer's performance. Visual motion follows
 * physical contact. None of these offsets feed the shot or hit solver. */
internal class DeerAct(private val p:Post){
    private fun part(id:String,shape:String=id)=p.item(id,shape,"deer")
    private val eyes=List(2){part("iris$it","doeEye")}
    private val lashes=List(2){part("eyelid$it","lash")}
    private val flush=List(2){part("blush$it","flush")}
    private val glitter=List(2){part("catchLight$it","starlit")}
    private val brows=listOf(part("browL"),part("browR"))
    private val smile=part("smile")
    private val pout=part("gasp","roundMouth")
    private val lip=part("holdingBreath","purse")
    private var seated=-2.0
    private var stopAt=-3.0
    private var recoil=Z
    private var side=1
    private var glance=.0
    private val crest=part("crest","forelock")
    val smiling get()=smile.shown
    val load get()=p.time-seated
    val give get()=p.time-stopAt
    fun reload(initial:Boolean=false){
        seated=if(initial)p.time-.055 else p.time
        stopAt=-3.0;recoil=Z;glance=.0;side=if(p.sent%2==0)1 else -1
    }
    fun relax(at:V){stopAt=p.time;recoil=at;seated=-2.0}
    fun track(palm:V,force:Double,dt:Double){
        // Avoid flipping the peek from one side to the other at the centre.
        if(palm.x<-.023)side=1
        if(palm.x>.023)side=-1
        val d=smooth((force-.026)/.113)
        val obscured=1-smooth((abs(palm.x)-.006)/.063)
        val peek=side*d*(.02+.062*obscured)
        glance+=(peek-glance)*(1-exp(-21*dt))
    }
    val seatDip get()=pulse(load-.115,.209)-.344*pulse(load-.324,.236)
    val atRest get()=V(.0,.049*(1-smooth(load/.196))-.009*seatDip,.0)+
        recoil*(1-smooth(give/.229))
    val seatScale get()=if(load<.352)pop((load+.027)/.319) else 1.0
    val bend get()=when(p.phase){
        Phase.PULL,Phase.ASSIST->glance
        Phase.FLY->glance*(1-smooth(p.age/.254))
        Phase.READY->glance*(1-smooth(give/.229))
        else->.0
    }
    val receiving get()=when(p.phase){
        Phase.THANKS->p.age-1.704
        Phase.GIFT->p.age+.236
        else->-3.0
    }
    val contact get()=pulse(receiving,.248)-.24*pulse(receiving-.248,.264)
    val curious get()=when(p.phase){
        Phase.THANKS->smooth((p.age-.589)/.624)
        Phase.GIFT->1-.416*smooth((p.age-.141)/.791)
        Phase.OPEN->.59+.41*pulse(p.age,.844)
        Phase.TREE->.57*(1-smooth(p.age/.832))
        else->.0
    }
    fun pose(turn:Double,pull:Double,send:Double,look:Double,wonder:Double,jump:Double,tickle:Double,blow:Double){
        val t=p.time
        val held=p.phase==Phase.PULL||p.phase==Phase.ASSIST
        val up=if(p.phase==Phase.READY).63*(1-smooth((load-.107)/.496)) else .0
        val brace=if(held).197+.803*pull else if(p.phase==Phase.FLY)1-smooth(send/.133) else .0
        val inhale=smooth((brace-.104)/.827)
        val heave=pulse(send-.053,.369)
        val hit=pulse(send-.001,.155)
        val shut=max(hit,max(.845*seatDip,.96*contact))
        val release=if(p.phase==Phase.FLY)smooth((send-.108)/.118) else .0
        val open=when(p.phase){
            Phase.OPEN->pulse(p.age,.914)
            Phase.THANKS->smooth((p.age-.27)/.786)
            else->.0
        }
        val blip=max(0.0,1-abs(t%4.172-3.36)/.102)
        val blink=if(held||p.phase==Phase.FLY||open>.12).0 else blip
        val delight=if(p.inConcert).26*jump else max(jump,tickle*.53)
        val laughs=if(p.inConcert).0 else max(jump,pulse(receiving-.265,.55))
        val sparkle=max(max(open,delight),if(p.phase==Phase.GIFT).859+.116*sin(t*4) else .0)
        val warm=(.25*up+.91*inhale+.69*heave+.981*delight+.761*tickle+.404*curious).unit()
        val turnEye=(turn*.488+look*1.089*release).coerceIn(-1.0,1.0)
        val vertical=.0052*wonder*release+.0047*curious+.0034*up+.00134*brace-.0018*delight
        for(i in 0..1){
            val s=i*2.0-1
            val pupil=turnEye*.0058-s*(.0013*brace+.0017*curious+.0014*up)
            val dy=vertical+.0012*heave+.0011*turnEye*s
            val at=V(.0348*s+pupil,.01036+dy,.05471-.433*s*pupil-.208*dy)
            val axis=spin(-.071-.059*curious,.354*s+pupil*6.0,s*.039-.105*turnEye)
            val aim=(.514+turnEye*.356*s)
            val closing=max(max(blink,shut),max(laughs,if(i==1)tickle else .0))
            val squeezing=closing>.572||i==1&&tickle>.38
            val height=(1.0-aim*.592*inhale+.131*release+.193*curious+.187*up-.102*warm)*(1-.855*closing.unit())
            val width=1.017+.083*warm+.039*heave+.041*curious
            eyes[i].pose3(at,axis,V(width,height.coerceIn(.121,1.24),1.086),!squeezing)
            lashes[i].pose3(at+axis*V(.0,.0007,.0051),axis*spin(z=-.123*s*hit),V(width,1.412+.324*delight,1.0),squeezing)
            // The warm cross is reserved for the parcel arriving, never for
            // mere targeting. It disappears beneath the closed eyelid.
            glitter[i].pose(at+axis*V(.00138,.0003,.01151),axis*spin(z=.328*sin(4.84*t)+.77*open),.971*sparkle,!squeezing&&sparkle>.187)
            flush[i].pose3(V(.0561*s,-.0123+.0022*warm,.0481),spin(.043,.57*s,.083*s),
                V(.849+.31*warm,.584+.446*warm,.527+.55*warm),warm>.153)
            val eyebrow=.0043*up+.0058*wonder+.0061*curious+.0051*tickle-.0036*inhale+.0023*delight-.002*shut
            brows[i].pose(V(.0291*s,.0343+eyebrow+.0028*s*turnEye,.0518-.371*eyebrow),
                spin(z=s*(.187*inhale-.216*curious-.148*delight-.214*wonder)-.139*turnEye),1.017+.077*warm)
        }
        val o=max(max(.96*open,heave),.73*up)
        val tucked=brace>.326 && send !in .0.. .165
        val mouth=V(.0,-.0391,.0734)
        crest.shown=tucked||o>.281
        pout.pose(mouth+V(.0,.0006,.0017),spin(x=.212),.554+.543*o,o>.281&&!tucked)
        lip.pose(mouth+V(.0,.0028,.001),spin(x=.113,z=-.075*turnEye),1.17+.191*brace,tucked)
        smile.pose3(mouth,identity,V(1.024+.285*delight,.528+.873*delight+.396*wonder+.19*blow,1.0),!tucked&&o<=.281)
    }
}
