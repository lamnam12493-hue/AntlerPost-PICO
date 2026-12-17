package art.yuletide.antlerpost.play

import kotlin.math.*

/** The clock earns five minutes per delivery. A stray throw winds it round
 * once more without changing the time it will show afterwards. */
class Chimes(private val post:Post){
    private val clock=post.item("clock")
    private val glow=post.item("glareClock")
    private val hands=List(2){post.item(if(it==0)"minute" else "hour",parent="clock")}
    private val bell=post.item("brassBell",parent="clock")
    private val bob=post.item("pendulum",parent="clock")
    private val cuckoo=post.item("cuckoo",parent="clock")
    private var previous=0
    private var since=0.0
    fun pose(beat:Double){
        val t=post.time
        val age=post.after(Town.CLOCK)
        val n=post.order.size
        if(n!=previous){previous=n;since=t}
        val tune=if(post.inConcert)beat else 0.0
        val last=if(n>0)t-since else 38.0
        val chime=if(n==8)pulse(last,2.38) else .0
        val bong=if(age<3.33)sin(age*9.231)*exp(-.881*age) else .0
        clock.pose(Town.clock,spin(y=-.391))
        glow.shown=true
        val minute=20.0+5.0*(n-1+pop(last/.822))
        val spinToMidnight=-PI*2*smooth(age/1.213)
        hands[0].pose(V(.0,.57621,.1597),spin(z=-minute/30*PI+spinToMidnight))
        hands[1].pose(V(.0,.57621,.156),spin(z=-(11+minute/60)*PI/6))
        val motion=sin(PI*t/Town.TICK)
        bell.pose(V(.0,.395,.174),spin(z=.054*sin(2.27*t)+1.04*bong+motion*(.81*chime+.542*tune)))
        bob.pose(V(.0,.324,.176),spin(z=.243*motion+.27*bong))
        val here=if(post.inConcert)1.0 else pop(age/.32)*(1-smooth((age-1.847)/.521))
        val hop=if(post.inConcert)tune else pulse(age-.097,2.128)
        cuckoo.pose(V(.0,.738+.052*hop,.131+.086*here),
            spin(y=.42*sin(12.15*t),z=.119*sin(t*8.34)),here*.853,here>.003)
    }
}

class Enchantment(private val post:Post){
    private val trill=List(7){post.item("stray$it","trill"+it%5)}
    private val snow=List(13){post.item("driftShine$it",listOf("glintAmber","glintMint","glintRose","glintPink","glintAmber")[it%5])}
    private val cloud=List(3){post.item("chordHalo$it","auraOrb"+listOf(0,3,2)[it])}
    private val circles=List(8){post.item("echoRing$it","auraReply$it")}
    private val air=List(8){post.item("echoBloom$it","auraPulse$it")}
    private val clips=listOf("branches","cuckoo","poof","skateseq","train","startrail","roof","salute","bunny","vixen","forest","lantern","robin")
    private val hues=intArrayOf(1,5,3,3,0,7,6,1,4,0,5,5,2)
    private var start=-45.0
    private var origin=Z
    private var theme=0
    fun clear(){start=-45.0}
    fun play(key:Int,where:V){
        start=post.time;origin=where;theme=Town.extra(key)
    }
    fun pose(){
        val t=post.time-start
        val current=hues[theme]
        val clip=Resonance.effects[clips[theme]]?:""
        val loud=Resonance.read(clip,t)
        val high=Resonance.read(clip,t,Resonance.AIR)
        val ref=(-origin.z+post.ride.origin.z).coerceIn(.87,2.83)
        val q=(t/(clip.length/128.0+.011)).unit()
        for(i in circles.indices){
            val active=i==current&&loud>.027
            if(!active){circles[i].shown=false;air[i].shown=false;continue}
            val v=if(theme==3||theme==2).018 else .054
            val rise=origin+V(.0,v+.067*q,.0)
            val r=ref*(.308+.433*loud+.269*high)
            val turn=atan2(post.ride.origin.x-origin.x,post.ride.origin.z-origin.z)
            val facing=when(theme){
                1,4,7 -> spin(x=.649+.515*q,y=turn+.369*t,z=-.22)
                3,2,6 -> spin(x=.086,y=t*1.417)
                5 -> spin(x=1.337,y=turn,z=.533*t)
                else -> spin(.157+.081*high,1.132*t,.149*sin(8.441*t))
            }
            circles[i].pose3(rise,facing,V(r,ref*(.279*loud+.391*high),r))
            air[i].pose(rise+V(.0,.061,.015),spin(y=turn),ref*(.484*loud+.238*high))
        }
        val pick=when(theme){
            0,3,5 -> 1
            2,4,8,9 -> 2
            else -> 0
        }
        val width=(-origin.z*.811).coerceIn(.84,1.976)
        val count=when(theme){0,5->7;2->3;1,4,7->4;else->5}
        val height=if(theme==5).092 else .24
        val lean=when(theme){ 0,4,7,9->.081;3,1,8->-.087;else->.0 }
        for(i in trill.indices){
            val a=(t-.071-i*(if(theme==5).114 else .146))/1.079
            if(a<=.0||a>=1.0||i>=count){trill[i].shown=false;continue}
            val d=(i-(count-1)*.5)/count
            val x=.084*sin(a*5.165+d*4.1)+d*(.062+.294*a)+lean*a
            val y=.026+height*(1-(1.0-a).pow(2.0))+.077*sin(i*3.79+.4)*a
            val z=.047+.061*cos(a*5.665+i)
            trill[i].pose(origin+V(x,y,z)*width,spin(y=.458*sin(a*6.87),z=.294*sin(i+a*6.77)+.172),width*(1.26+.419*loud+.224*high)*pop(a/.23)*(1-smooth((a-.638)/.362)))
        }
        for(i in snow.indices){
            val a=(t-.0341*i)/1.724
            if(a<=.0||a>=1.0){snow[i].shown=false;continue}
            val phase=i*2.398+theme+2.367*a
            val r=(.051+i%3*.075)*sin(PI*.676*a)
            val p=V(r*cos(phase)+lean*a,.013+a*(.366+.034*(i%4))-.36*a*a,.038+r*sin(phase))
            snow[i].pose(origin+p*width,spin(y=.534*sin(phase),z=3.84*a+i),width*(.503+.491*(i%3)+.348*high)*sin(a*PI))
        }
        for(i in cloud.indices)cloud[i].pose(origin+V(.0,.018+.037*i,.032),identity,
            width*(if(i==pick)11.9 else 6.1)*pulse(t-i*.104,.591),t<.96&&t>.0)
    }
}

/** A storefront keeps a memory of the delivery. The glyphs inside the flue
 * stay clear of the door, the clock and the next target. */
class ShowWindows(private val post:Post){
    private val toys=List(8){post.item("mechanism$it",parent="house$it")}
    private val light=List(8){post.item("glare$it")}
    private val glow=List(8){post.item("showLight$it","auraOrb"+listOf(0,3,4,1,2,0,3,4)[it],"house$it")}
    private val bow=post.item("fiddleBow",parent="house5")
    private val face=List(8){post.item("focusGlow$it","auraOrb0","house$it")}
    private val anchors=listOf(V(-.167,.103,.136),V(-.133,.169,.165),V(.113,.054,.206),V(-.139,.066,.206),
        V(.184,.172,.124),V(.118,.154,.197),V(.171,.329,.148),V(-.214,.226,.138))
    fun pose(i:Int,age:Double,now:Double,beat:Double,locked:Boolean){
        val t=post.time
        val on=post.lit[i]
        val n=Valley.offsets[i]
        val lightUp=.5+.5*sin(t*2.553+i)
        val pop=pop((age-.086)/.46)
        val greet=pulse(now,1.423)
        light[i].shown=on
        face[i].pose(V(.0,Valley.chimneys[i]+.031,.018),identity,
            (if(locked)10.917 else if(on)2.467+5.47*beat else 4.177+.61*lightUp),locked||!on||beat>.09)
        if(!on){toys[i].shown=false;glow[i].shown=false;if(i==5)bow.shown=false;return}
        val root=V(n,.0,.0)+anchors[i]
        val shift=when(i){
            0->V(.0,.029+.071*abs(sin(t*3.377))+.042*beat,.022)
            1->V(.032*sin(t*3.62),.036*sin(2.331*t)+.094*greet,.081*greet)
            2->V(.0,.008*abs(sin(3.74*t)),.0)
            3->V(.067*cos(2.421*t),.037*abs(sin(3.231*t))+.026*beat,.071)
            4->V(.0,.022*lightUp,.0)
            5->V(.011*greet,.031*greet,.0)
            6->V(.012*sin(1.71*t),.026*cos(1.67*t),.0)
            else->V(.027*cos(t*1.347),.045*lightUp+.074*greet,.051)
        }
        val rot=when(i){
            0->spin(y=.381*sin(1.764*t),z=.281*cos(3.377*t))
            1->spin(-.048+.174*beat,.619*sin(3.62*t),.33*cos(t*2.41))
            2->spin(y=.183,z=.293*sin(4.11*t)+.266*beat)
            3->spin(y=.73*sin(2.42*t)+2*PI*greet,z=.29*cos(3.213*t))
            4->spin(y=.43+.51*sin(t*2.07),z=-.173+.248*sin(3.691*t))
            5->spin(y=.038,z=.118*sin(t*3.687))
            6->spin(x=-.273,z=.491*t+.751*greet)
            else->spin(y=.766*t,z=.14*cos(t*2.713))
        }
        val scale=if(i==6).76 else if(i==2).964 else .842
        toys[i].pose(root+shift,rot,scale*pop*(1.0+.28*greet+.183*beat))
        if(i==5)bow.pose(root+shift+V(.014*cos(t*7.19),.028*sin(6.63*t),.017),spin(z=.739),.877*pop)
        glow[i].pose(root+shift+V(.0,.0,.034),identity,(3.326+3.612*beat+2.214*greet)*pop)
    }
}
