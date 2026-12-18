package art.yuletide.antlerpost.play

import kotlin.math.*

/** The little deer is a partner on the sled. All movement here is cosmetic.
 * A gaze carries through the landing, while the next input always takes priority. */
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
    private val crest=part("crest","forelock")
    private val flecks=List(5){part("noseFlake$it","starlit")}
    private val callSide=IntArray(6){BellSong.side(BellSong.invitation(it,null).key(0))}
    private var seated=-2.0
    private var stopAt=-3.0
    private var recoil=Z
    private var side=1
    private var glance=.0
    private var tickledAt=-10.0
    private var tickles=0
    private var noticeAt=-10.0
    private var lookingAt=-1
    private var focus=.0
    private var greeting=-1
    private var reaction=.0
    private var response=.0
    private var ready=.0
    private var toss=.0
    private var lean=.0
    private var looking=.0
    private var aiming=.0
    private var curiousTilt=.0
    private var recoilAge=-2.0
    private var anticipation=.0
    private var listen=.0
    private var shy=.0
    private var treeTurn=.0
    private var treeHeight=.0
    private var opening=.0
    private var lastMove=-10.0

    val smiling get()=smile.shown
    private val load get()=p.time-seated
    private val give get()=p.time-stopAt
    private val boopAge get()=p.time-tickledAt
    private val holding get()=p.phase==Phase.PULL||p.phase==Phase.ASSIST
    private val flying get()=p.phase==Phase.FLY
    private val landed get()=p.phase==Phase.LAND
    private val resting get()=p.phase==Phase.READY
    private val snow get()=landed&&p.target==Town.SNOW
    private val revisiting get()=landed&&p.repeated&&p.target in 0 until Town.COUNT
    private val postman get()=landed&&p.target==Town.MAIL
    private val blinkSide get()=if(tickles==2)0 else 1
    private val itchy get()=if(snow)p.age else if(resting&&tickles==3)boopAge else -2.0
    private val sniff get()=pulse(itchy,.236)
    private val sneeze get()=pulse(itchy-.194,.247)
    private val after get()=pulse(itchy-.421,.276)
    val tickle get()=if(resting&&tickles!=3)pulse(boopAge,.401) else .0

    fun reload(initial:Boolean=false){
        seated=if(initial)p.time-.055 else p.time
        stopAt=-3.0;recoil=Z;glance=.0;side=if(p.sent%2==0)1 else -1
        tickledAt=-10.0;tickles=0;lookingAt=-1;noticeAt=-10.0;focus=.0
        treeTurn=.0;treeHeight=.0;opening=.0;lastMove=-10.0
    }
    fun tickleNose():Boolean {
        if(boopAge<.214)return false
        tickles=if(boopAge>1.3||tickles==3)1 else tickles+1
        tickledAt=p.time
        return true
    }
    fun littlePuff(dt:Double)=resting&&tickles==3&&boopAge>=.251&&boopAge-dt<.251
    fun relax(at:V){stopAt=p.time;recoil=at;seated=-2.0;lookingAt=-1}
    fun grasp(){
        tickles=0;tickledAt=-10.0;lookingAt=-1;noticeAt=-10.0;stopAt=-3.0
    }
    fun track(palm:V,force:Double,dt:Double){
        // Stay on the same side while the hand wobbles across the centre.
        if(palm.x<-.019)side=1
        if(palm.x>.019)side=-1
        val d=smooth((force-.012)/.106)
        val cover=(.096-abs(palm.x)*1.11).coerceIn(.019,.096)
        val peek=side*d*cover
        glance+=(peek-glance)*(1-exp(-22*dt))
        if(lookingAt!=p.target){lookingAt=p.target;noticeAt=p.time}
        val lead=if(lookingAt<0).0 else smooth((p.age-.081)/.129)
        focus+=(lead-focus)*(1-exp(-24*dt))
    }
    val seatDip get()=pulse(load-.115,.209)-.344*pulse(load-.324,.236)
    val easing get()=if(resting)1-smooth(give/.229) else .0
    val relaxation get()=if(resting)-recoil.y*.438*easing else .0
    val atRest get()=V(.0,.049*(1-smooth(load/.196))-.009*seatDip,.0)+
        recoil*easing
    val seatScale get()=if(load<.352)pop((load+.027)/.319) else 1.0
    val bend get()=when(p.phase){
        Phase.PULL,Phase.ASSIST->glance
        Phase.FLY->glance*(1-smooth(p.age/.254))
        Phase.READY->glance*easing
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
    // When the bells are played in front, the closer ear answers first.
    private fun ring(i:Int):Double{
        if(!resting&&!p.inConcert)return .0
        val a=if(p.mail.active&&p.mail.front)p.mail.sideAge(i) else p.ride.ringTime(i)
        return pulse(a,.279)-.256*pulse(a-.279,.174)
    }

    fun followGift(dt:Double,lid:V,tree:V?){
        if(p.phase!=Phase.GIFT&&p.phase!=Phase.OPEN&&p.phase!=Phase.TREE)return
        val lidHeld=p.phase==Phase.GIFT&&p.held.isNotEmpty()
        val moving=p.phase==Phase.TREE&&p.held.isNotEmpty()
        if(moving)lastMove=p.time
        val swing=if(p.phase==Phase.TREE) 1-smooth((p.age-.99)/1.06) else .0
        val interested=max(swing,1-smooth((p.time-lastMove-.26)/.697))
        val at=tree?:p.returnBase
        val x=if(lidHeld)lid.x*8 else (at.x*1.84).coerceIn(-1.0,1.0)*interested
        val y=if(moving)(at.y+.22).coerceIn(-.28,.45) else .0
        val lift=if(lidHeld).27+.73*smooth(lid.length()/.041) else .0
        opening+=(lift-opening)*(1-exp(-19*dt))
        treeTurn+=(x-treeTurn)*(1-exp(-13*dt))
        treeHeight+=(y-treeHeight)*(1-exp(-14*dt))
    }

    fun watch(turn:Double,ray:Double,trip:Double,kick:Double){
        val t=p.age
        greeting=if(landed)Town.animalIndex(p.target) else -1
        val friend=greeting>=0||postman
        // Other residents acknowledge the landing before the deer turns back.
        val lingering=if(friend).35 else .224
        val stay=if(landed)1-smooth((t-.048)/lingering) else .0
        val lead=when {
            flying->smooth((kick-.058)/.152)
            landed->stay
            else->.0
        }
        val beat=if(landed)pulse(t-.038,.547) else .0
        reaction=when {
            snow->.42*after
            friend->.66*beat
            revisiting->.5*pulse(t,.26)+.42*pulse(t-.27,.307)
            landed&&p.target !in 0 until Town.COUNT->.49*beat
            else->beat
        }
        response=if(friend)pulse(t-.106,.501) else .0
        lean=when {
            greeting>=0->if(callSide[greeting]==0)-1.0 else 1.0
            postman->-1.0
            else->.0
        }
        ready=if(resting && !p.mail.active).84*(1-smooth((load-.123)/.42)) else .0
        shy=if(resting)smooth(recoil.length()/.055)*pulse(give,.435) else .0
        recoilAge=kick
        toss=if(flying)pulse(kick-.063,.406) else .0
        aiming=if(holding)focus else .0
        anticipation=if(holding&&lookingAt>=0)pulse(p.time-noticeAt,.287) else .0
        listen=ring(1)-ring(0)
        val pend=if(holding)turn.coerceIn(-1.0,1.0) else .0
        // Look across the box first. The eyes lead the head, then both follow
        // the actual landing point, including a moving resident.
        looking=when{
            holding->-.56*pend*(1-aiming)+aiming*(.72*ray+.38*pend)
            flying||landed->ray*lead
            p.phase==Phase.TREE||p.phase==Phase.GIFT||p.phase==Phase.OPEN->.853*treeTurn
            else->.0
        }
        curiousTilt=if(flying).3+.7*trip else .3*stay
        headTurn=.462*looking*(if(holding).53 else 1.0)+.137*listen+.167*lean*response
        headTilt=.144*side*shy-.132*aiming*pend-.227*lean*response+.156*sneeze-.098*after-
            .099*listen+.108*side*ready+.163*opening-.102*treeTurn
        chin=.261*sneeze-.182*sniff-.051*after+.127*shy+.093*reaction-.069*aiming-
            .054*anticipation-.068*abs(listen)-.109*curiousTilt-.127*opening-.421*treeHeight
        rise=.008*anticipation+.006*sniff-.011*sneeze+.005*after+.006*abs(listen)+.006*response+.008*opening
    }
    var headTurn=.0;private set
    var headTilt=.0;private set
    var chin=.0;private set
    var rise=.0;private set
    val bounce get()=reaction
    val hat get()=.57*sniff+.781*pulse(itchy-.247,.32)+.417*response+.34*abs(listen)
    val muzzle get()=.118*sniff+.29*sneeze+.062*after
    fun ear(i:Int):Double{
        val s=i*2.0-1
        val same=(.5+.5*s*looking).unit()
        val aim=aiming*(.127+.409*same)+anticipation*(.12+.17*same)
        val wiggle=if(holding)aiming*pulse((p.age+if(i==0).0 else .245)%2.716-1.788,.215) else .0
        val kick=pulse(recoilAge-(if(i==0).0 else .049),.205)-
            .713*pulse(recoilAge-.236-(if(i==0).0 else .057),.322)
        val greet=if(s==lean)response else -.42*response
        return .497*kick+aim+.357*ring(i)+.249*wiggle+.427*greet+.273*sniff-.488*sneeze+.224*after-
            .348*shy+.219*opening+.18*s*ready+.225*(if(i==blinkSide)tickle else -.47*tickle)
    }
    fun wave(i:Int):Double{
        val s=i*2.0-1
        if(s==lean)return response*(.88+.12*cos((p.age-.33)*26))
        val flick=if(i==blinkSide && tickles==2)tickle else .0
        return .36*ring(i)+.883*flick+.367*opening+.31*sniff+.23*sneeze
    }


    fun pose(pull:Double,jump:Double,blow:Double){
        val t=p.time
        val send=recoilAge
        val brace=if(holding).135+.865*pull else if(flying)1-smooth(send/.123) else .0
        val inhale=smooth((brace-.091)/.808)
        val stretch=if(holding)inhale*smooth((p.age-.58)/.51)*(.5+.5*cos(5.13*p.age)) else .0
        val seat=if(resting)seatDip else .0
        val air=if(flying)smooth((send-.107)/.139) else .0
        val reveal=when(p.phase){
            Phase.OPEN->pulse(p.age,.895)
            Phase.THANKS->smooth((p.age-.318)/.761)
            else->.0
        }
        val blink=if(resting&&ready<.02&&tickle<.04&&shy<.01&&itchy !in .0.. .794)
            max(.0,1-abs(t%4.172-3.36)/.102) else .0
        val delight=if(p.inConcert).26*jump else max(jump,.51*tickle)
        val cheers=when{
            p.inConcert -> .0
            greeting>=0||postman||snow||revisiting->.0
            else->max(jump,pulse(receiving-.265,.548))
        }
        val dazzle=max(max(reveal,delight),if(p.phase==Phase.GIFT).852+.118*sin(t*4) else .0)
        val warm=(.25*ready+.747*inhale+.23*stretch+.74*toss+.981*delight+.731*tickle+
            .522*curious+.227*shy+.461*sniff+.81*sneeze+.37*response+.41*abs(listen)).unit()
        val turnEye=(1.41*looking+.94*listen+.182*side*shy).coerceIn(-1.0,1.0)
        val high=.0051*curiousTilt+.005*curious+.0046*ready+.0034*aiming-.0026*delight+
            .0027*sniff+.0023*shy+.0023*opening+.0012*toss-.0025*abs(listen)
        val hitting=if(flying)pulse(send,.177) else .0
        val expect=if(flying)smooth((send-.133)/.381) else if(landed)1-smooth(p.age/.163) else .0
        for(i in 0..1){
            val s=i*2.0-1
            val near=(.5+.5*turnEye*s).unit()
            val pupil=turnEye*.0067-s*(.0008*brace+.00193*curious+.0021*ready+.00124*sniff)
            val dy=high+.00123*turnEye*s+.00164*anticipation*near
            val at=V(.0348*s+pupil,.01036+dy,.05485-.441*s*pupil-.207*dy)
            val axis=spin(-.071-.059*curious,.354*s+pupil*6.0,s*.039-.123*turnEye)
            val blinkBack=if(flying)pulse(send-.013,.152+.076*(1-near)) else .0
            val wink=when{
                i==blinkSide&&tickle>.0->tickle
                s!=lean&&response>.0->response
                else->.0
            }
            val shut=max(max(blinkBack,.914*seat),max(.968*contact,max(sneeze,cheers)))
            val face=max(wink,max(blink,shut))
            val squeezing=face>.573||wink>.418
            val focusEye=(.618-.581*near)*inhale
            val height=(1.0-focusEye+.093*stretch+.121*air+.113*expect+.191*curious+
                .184*ready+.184*shy+.141*sniff+.118*response+.094*anticipation-.079*warm)*(1-.873*face.unit())
            val width=1.017+.072*warm+.06*toss+.054*curious+.041*expect
            eyes[i].pose3(at,axis,V(width,height.coerceIn(.132,1.278),1.086),!squeezing)
            val squeeze=hitting+sneeze
            lashes[i].pose3(at+axis*V(.0,.0007,.0051),axis*spin(z=s*(.243*squeeze-.122*wink)),
                V(width+.121*wink,1.431+.329*delight+.208*squeeze,1.0),squeezing)
            // Keep the star reflection for the answer. No false positive at lock.
            glitter[i].pose(at+axis*V(.00138,.0003,.01151),axis*spin(z=.328*sin(4.84*t)+.77*reveal),
                1.053*dazzle,!squeezing&&dazzle>.187)
            flush[i].pose3(V(.0561*s,-.0123+.0026*warm,.0481),spin(.043,.57*s,.083*s),
                V(.853+.315*warm,.593+.461*warm,.54+.56*warm),warm>.153)
            val eyebrow=.0041*ready+.0044*curiousTilt+.0059*curious+.0049*tickle-.0029*inhale+
                .0027*delight-.0027*shut+.0038*anticipation*near+.0029*shy*s*side+.0041*expect
            brows[i].pose(V(.0291*s,.0343+eyebrow+.0031*s*turnEye,.0518-.371*eyebrow),
                spin(z=s*(.256*inhale-.142*curious+.102*delight-.092*expect)-.174*turnEye),1.024+.11*warm)
        }
        // A closed, off-centre lip while bracing, a small "oh" in the air;
        // the upturned smile is held back until contact is certain.
        val heldLip=holding&&brace>.298 || flying&&send<.036
        val wait=if(flying||landed).496*expect else .0
        val o=max(max(max(.96*reveal,toss),.839*opening),max(max(.697*ready,.728*shy),max(wait,max(.63*sniff,sneeze))))
        val round=!heldLip&&o>.258
        val mouth=V(.0,-.0396,.0735)
        crest.shown=heldLip||round
        pout.pose3(mouth+V(.0017*turnEye,.0006,.0017),spin(x=.212),
            V(.422+.768*o,.506+.603*o,.984),round)
        lip.pose3(mouth+V(.0031*turnEye,.0011,.0018),spin(x=.113,z=PI-.21*turnEye),
            V(.952+.235*brace,.84+.359*stretch,1.071),heldLip)
        smile.pose3(mouth,identity,V(1.024+.371*delight+.23*response,
            .573+1.017*delight+.396*response+.185*blow+.274*after,1.0),!heldLip&&!round)
        for(i in flecks.indices){
            val u=((itchy-.246-i*.019)/.368).unit()
            if(u<=.0||u>=1){flecks[i].shown=false;continue}
            val a=i-2.0
            val h=(if(i%2==0).023 else .051)
            val drift=V(a*(.023+.064*u),-.035+h*4*u*(1-u)-.056*u,.121+.059*u-.007*abs(a))
            flecks[i].pose(drift,spin(.12,.0,a*.86+u*2.9),(1.17+.317*abs(a))*sin(PI*u))
        }
    }
}
